"""Verify actual bundled model, labels, metadata and licenses; no app execution."""
import hashlib
import json
from pathlib import Path
import sys
import zipfile

expected = {
    "model.onnx": "301324bef838157b8d5b56a98ce90e1210125c3ff2a20a9ce93844e8989987a2",
    "labels.json": "1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41",
    "metadata.json": "4b136fc01dddb012cd577dcd864888cf4c1c40aa58028bc531f5dfd1b05e35e7",
    "LICENSE": "c71d239df91726fc519c6eb72d318ec65820627232b2f796219e87dcf35d0ab4",
    "ort-LICENSE": "2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c",
    "ort-ThirdPartyNotices.txt": "d8696258afcf9df7827a5e01d6b6d55ee9b461b4e82020f5f48242deb9cc2270",
}
with zipfile.ZipFile(sys.argv[1]) as apk:
    for name, digest in expected.items():
        h = hashlib.sha256()
        with apk.open("assets/plantnet/" + name) as f:
            while c := f.read(1024 * 1024):
                h.update(c)
        assert h.hexdigest() == digest, name
        print(name, h.hexdigest())
    teacher_prefix = "assets/plantnet_teacher/"
    local = Path("app/src/main/assets/plantnet_teacher")
    metadata_bytes = apk.read(teacher_prefix + "metadata.json")
    assert metadata_bytes == (local / "metadata.json").read_bytes()
    m = json.loads(metadata_bytes)
    assert m["source_revision"] == "b737c40be018b286389b36ce8e270d0a9432a1d9"
    assert m["source_weight_sha256"] == "133e5c437abe0cf62b2aaf2673a2a05410ef7ed1d71e2258f7894ecb0bf786c5"
    assert m["precision"] == "float32" and m["opset"] == 17
    assert m["input"]["shape"] == [1,3,518,518] and m["output"]["shape"] == [1,7806]
    assert m["preprocessing"]["resize_short_edge"] == 518 and m["preprocessing"]["center_crop"] == [518,518]
    assert len(m["qualification"]["max_abs_diffs"]) == 2
    assert all(0 <= n < 0.02 for n in m["qualification"]["max_abs_diffs"])
    assert apk.getinfo(teacher_prefix + "teacher.onnx").file_size == m["onnx_size"] > 0
    for name in ("teacher.onnx", "metadata.json", "LICENSE", "SOURCE-NOTICE.txt"):
        with (local / name).open("rb") as f:
            expected_digest = hashlib.file_digest(f, "sha256").hexdigest()
        with apk.open(teacher_prefix + name) as f:
            actual_digest = hashlib.file_digest(f, "sha256").hexdigest()
        assert actual_digest == expected_digest, name
        if name == "teacher.onnx":
            assert actual_digest == m["onnx_sha256"]
        if name == "LICENSE":
            assert actual_digest == expected["LICENSE"]
        print("Teacher asset verified:", name, actual_digest)
    for abi in ("arm64-v8a", "x86_64"):
        assert any(p.startswith("lib/" + abi + "/") and "onnxruntime" in p for p in apk.namelist()), abi
print("Offline assets and supported native ABI libraries verified.")
