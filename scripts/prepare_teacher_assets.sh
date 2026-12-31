#!/usr/bin/env bash
# Build-only teacher export, using the same independently qualified pipeline.
set -euo pipefail
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
bash model-qualification/prepare_teacher.sh "$tmp/source"
python3 -m venv "$tmp/env"
pip="$tmp/env/bin/pip"
"$pip" install --only-binary=:all: 'https://download-r2.pytorch.org/whl/cpu/torch-2.7.1%2Bcpu-cp312-cp312-manylinux_2_28_x86_64.whl#sha256=8f8b3cfc53010a4b4a3c7ecb88c212e9decc4f5eeb6af75c3c803937d2d60947' 'https://download-r2.pytorch.org/whl/cpu/torchvision-0.22.1%2Bcpu-cp312-cp312-manylinux_2_28_x86_64.whl#sha256=b5fa7044bd82c6358e8229351c98070cf3a7bf4a6e89ea46352ae6c65745ef94'
"$pip" install --only-binary=:all: timm==1.0.22 safetensors==0.6.2 onnx==1.20.1 onnxruntime==1.32.0 numpy==2.4.4
HF_HUB_OFFLINE=1 TRANSFORMERS_OFFLINE=1 OMP_NUM_THREADS=4 MKL_NUM_THREADS=4 \
"$tmp/env/bin/python" model-qualification/export_teacher.py "$tmp/source" "$tmp/export"
echo "1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41  $tmp/export/labels.json" | sha256sum --check
mkdir -p app/src/main/assets/plantnet_teacher
install -m 0644 "$tmp/export/"{teacher.onnx,labels.json,metadata.json,LICENSE,SOURCE-NOTICE.txt} app/src/main/assets/plantnet_teacher/
(cd app/src/main/assets/plantnet_teacher && sha256sum teacher.onnx metadata.json LICENSE SOURCE-NOTICE.txt)
