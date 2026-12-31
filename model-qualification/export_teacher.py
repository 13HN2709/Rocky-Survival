"""Host qualification only: pinned safetensors -> static FP32 ONNX, compare actual logits.
This is not a plant-identification accuracy benchmark and creates no Android APK.
"""
import csv
import hashlib
import json
import pathlib
import shutil
import sys
import gc

import numpy as np
import onnx
import onnxruntime as ort
import timm
import torch
from safetensors.torch import load_file

SIZE = 518
CLASSES = 7806
WEIGHT_SHA = "133e5c437abe0cf62b2aaf2673a2a05410ef7ed1d71e2258f7894ecb0bf786c5"
REVISION = "b737c40be018b286389b36ce8e270d0a9432a1d9"
MODEL = "PlantNet/vit_base_patch14_reg4_dinov2_lvd142m.pc24_all"


def file_sha(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def checked_config(src):
    conf = json.loads((src / "config.json").read_text())
    assert conf["architecture"] == "vit_base_patch14_reg4_dinov2"
    assert conf["num_classes"] == CLASSES and conf["global_pool"] == "token"
    prep = conf["pretrained_cfg"]
    assert prep["input_size"] == [3, SIZE, SIZE]
    assert prep["interpolation"] == "bicubic" and prep["crop_pct"] == 1.0 and prep["crop_mode"] == "center"
    assert prep["mean"] == [0.485, 0.456, 0.406] and prep["std"] == [0.229, 0.224, 0.225]
    labels = json.loads((src / "labels.json").read_text())
    with (src / "species_id_to_name.txt").open(encoding="utf-8", newline="") as f:
        names = {row["species_id"]: row["species"] for row in csv.DictReader(f, delimiter=";")}
    ids = (src / "class_mapping.txt").read_text().splitlines()
    assert len(labels) == len(ids) == CLASSES and len(set(ids)) == CLASSES
    assert ids == [row["species_id"] for row in labels], "Class index mismatch"
    assert all(names[row["species_id"]] == row["species"] for row in labels), "Scientific name mismatch"
    print("Teacher/student ordered IDs and scientific names match:", CLASSES, flush=True)
    return prep


def input_tensors(prep):
    # Deterministic synthetic images, not samples for species identification.
    rng = np.random.default_rng(42)
    a = rng.integers(0, 256, (1, 3, SIZE, SIZE), dtype=np.uint8).astype(np.float32) / np.float32(255)
    x = np.linspace(0, 1, SIZE, dtype=np.float32)
    y = np.linspace(1, 0, SIZE, dtype=np.float32)
    b = np.stack([np.broadcast_to(x, (SIZE, SIZE)), np.broadcast_to(y[:, None], (SIZE, SIZE)), np.outer(y, x)], axis=0)[None]
    mean = np.array(prep["mean"], np.float32)[None, :, None, None]
    std = np.array(prep["std"], np.float32)[None, :, None, None]
    return [np.ascontiguousarray((image - mean) / std, dtype=np.float32) for image in (a, b)]


def main():
    src, dest = map(pathlib.Path, sys.argv[1:3])
    dest.mkdir(parents=True, exist_ok=True)
    prep = checked_config(src)
    assert file_sha(src / "model.safetensors") == WEIGHT_SHA
    torch.set_num_threads(4)
    torch.set_num_interop_threads(1)
    # Disable fused attention for transparent opset-17 conversion.
    timm.layers.set_fused_attn(False)
    model = timm.create_model("vit_base_patch14_reg4_dinov2.lvd142m", pretrained=False,
                              img_size=SIZE, num_classes=CLASSES, global_pool="token", exportable=True)
    model.load_state_dict(load_file(str(src / "model.safetensors"), device="cpu"), strict=True)
    model.eval()
    inputs = input_tensors(prep)
    with torch.inference_mode():
        reference = [model(torch.from_numpy(x)).detach().cpu().numpy() for x in inputs]
    assert all(r.shape == (1, CLASSES) and np.isfinite(r).all() for r in reference)
    assert not np.array_equal(reference[0], reference[1])
    path = dest / "teacher.onnx"
    # No optimizer/training/checkpoint pickles, no dynamic batch or external graph data.
    with torch.no_grad():
        torch.onnx.export(model, torch.from_numpy(inputs[0]), str(path),
                          input_names=["pixel_values"], output_names=["logits"],
                          opset_version=17, do_constant_folding=True, dynamo=False, external_data=False)
    del model
    gc.collect()
    onnx.checker.check_model(str(path))
    options = ort.SessionOptions()
    options.intra_op_num_threads = 4
    options.inter_op_num_threads = 1
    session = ort.InferenceSession(str(path), sess_options=options, providers=["CPUExecutionProvider"])
    assert session.get_inputs()[0].name == "pixel_values" and session.get_inputs()[0].shape == [1, 3, SIZE, SIZE]
    assert session.get_outputs()[0].name == "logits" and session.get_outputs()[0].shape == [1, CLASSES]
    max_diffs = []
    for i, image in enumerate(inputs):
        actual = session.run(["logits"], {"pixel_values": image})[0]
        expected = reference[i]
        assert actual.shape == expected.shape == (1, CLASSES) and np.isfinite(actual).all()
        delta = float(np.max(np.abs(actual - expected)))
        np.testing.assert_allclose(actual, expected, rtol=2e-3, atol=2e-3)
        pa = np.argsort(actual[0])[-5:][::-1].tolist()
        pe = np.argsort(expected[0])[-5:][::-1].tolist()
        assert pa[0] == pe[0] and len(set(pa) & set(pe)) >= 4
        max_diffs.append(delta)
        print(f"Teacher FP32 parity input {i+1}: {CLASSES} finite scores, max absolute error {delta:.8g}, top-1 equal, top-5 overlap {len(set(pa)&set(pe))}/5", flush=True)
    del session
    shutil.copyfile(src / "labels.json", dest / "labels.json")
    shutil.copyfile(src / "LICENSE", dest / "LICENSE")
    metadata = dict(
        source_model=MODEL, source_revision=REVISION, source_weight_sha256=WEIGHT_SHA,
        onnx_sha256=file_sha(path), onnx_size=path.stat().st_size, precision="float32", opset=17,
        input={"name": "pixel_values", "shape": [1, 3, SIZE, SIZE]},
        output={"name": "logits", "shape": [1, CLASSES]},
        preprocessing={"resize_short_edge": SIZE, "center_crop": [SIZE, SIZE], "interpolation": "bicubic",
                       "mean": prep["mean"], "std": prep["std"], "color_space": "RGB", "pixel_scale": "[0,1]"},
        qualification={"scope": "two synthetic inputs, export parity only", "max_abs_diffs": max_diffs,
                       "absolute_tolerance": 0.002, "relative_tolerance": 0.002},
        tools={"torch": torch.__version__, "timm": timm.__version__, "onnx": onnx.__version__, "onnxruntime": ort.__version__},
        license="Apache-2.0"
    )
    (dest / "metadata.json").write_text(json.dumps(metadata, indent=2) + "\n", encoding="utf-8")
    (dest / "SOURCE-NOTICE.txt").write_text(
        "Derived ONNX conversion of Pl@ntNet PlantCLEF2024 ViT-B teacher; weights unmodified, "
        "format conversion, static batch and explicit export qualification.\n"
        "Source: https://huggingface.co/" + MODEL + "\nRevision: " + REVISION + "\n"
        "Citation: Goeau et al. (2024), DOI 10.5281/zenodo.10848263. Apache-2.0.\n"
        "The original label order matches the Pl@ntNet MobileNetV4-Hybrid-M Apache-2.0 release. "
        "No supplied photograph was uploaded or used. Not a real-species accuracy benchmark or ingestion recommendation.\n", encoding="utf-8")
    print("Teacher ONNX qualification succeeded; no plant-accuracy or Android performance claim.", flush=True)


if __name__ == "__main__":
    main()
