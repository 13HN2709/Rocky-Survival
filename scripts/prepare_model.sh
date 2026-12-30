#!/usr/bin/env bash
# Build-time acquisition only. No app networking and no upstream code execution.
set -euo pipefail
revision=68d5fb48ce03173dc18026a0465276e89b6b6961
base="https://huggingface.co/PlantNet/mobilenetv4-hybrid-m-plantclef2024/resolve/$revision"
dest="app/src/main/assets/plantnet"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
curl --fail --location --retry 3 --connect-timeout 30 --max-time 300 "$base/onnx/model.onnx" -o "$tmp/model.onnx"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$base/labels.json" -o "$tmp/labels.json"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$base/onnx/metadata.json" -o "$tmp/metadata.json"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$base/LICENSE" -o "$tmp/LICENSE"
ort="https://raw.githubusercontent.com/microsoft/onnxruntime/v1.32.0"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$ort/LICENSE" -o "$tmp/ort-LICENSE"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$ort/ThirdPartyNotices.txt" -o "$tmp/ort-ThirdPartyNotices.txt"
(
 cd "$tmp"
 sha256sum --check <<'HASHES'
301324bef838157b8d5b56a98ce90e1210125c3ff2a20a9ce93844e8989987a2  model.onnx
1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41  labels.json
4b136fc01dddb012cd577dcd864888cf4c1c40aa58028bc531f5dfd1b05e35e7  metadata.json
c71d239df91726fc519c6eb72d318ec65820627232b2f796219e87dcf35d0ab4  LICENSE
2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c  ort-LICENSE
d8696258afcf9df7827a5e01d6b6d55ee9b461b4e82020f5f48242deb9cc2270  ort-ThirdPartyNotices.txt
HASHES
 python3 - <<'PY'
import json
from pathlib import Path
assert Path("model.onnx").stat().st_size == 79237195
labels=json.loads(Path("labels.json").read_text())
assert len(labels)==7806 and len({l["species_id"] for l in labels})==7806
assert all(l["species"] and l["genus"] and l["family"] for l in labels)
assert len({l["species"] for l in labels})==7806
m=json.loads(Path("metadata.json").read_text())
assert m["input"]["name"]=="pixel_values" and m["input"]["shape"]==["batch",3,512,512]
assert m["output"]["name"]=="logits" and m["output"]["shape"]==["batch",7806]
assert m["opset"]==17
assert m["preprocessing"]["interpolation"]=="bicubic"
assert m["preprocessing"]["mean"]==[0.485,0.456,0.406] and m["preprocessing"]["std"]==[0.229,0.224,0.225]
print("Pinned PlantNet model, all 7806 ordered labels and metadata verified.")
PY
)
mkdir -p "$dest"
install -m 0644 "$tmp"/{model.onnx,labels.json,metadata.json,LICENSE,ort-LICENSE,ort-ThirdPartyNotices.txt} "$dest/"
