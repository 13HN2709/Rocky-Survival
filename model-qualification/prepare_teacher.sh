#!/usr/bin/env bash
# Read-only acquisition of pinned public release data/weights. No upstream scripts executed.
set -euo pipefail
dest="${1:?qualification input directory required}"
mkdir -p "$dest"
teacher="https://huggingface.co/PlantNet/vit_base_patch14_reg4_dinov2_lvd142m.pc24_all/resolve/b737c40be018b286389b36ce8e270d0a9432a1d9"
student="https://huggingface.co/PlantNet/mobilenetv4-hybrid-m-plantclef2024/resolve/68d5fb48ce03173dc18026a0465276e89b6b6961"
fetch(){ curl --fail --location --retry 3 --connect-timeout 30 --max-time 420 "$1" -o "$2"; }
for file in model.safetensors config.json class_mapping.txt species_id_to_name.txt README.md; do
  fetch "$teacher/$file" "$dest/$file"
done
fetch "$student/labels.json" "$dest/labels.json"
fetch "$student/LICENSE" "$dest/LICENSE"
(
  cd "$dest"
  sha256sum --check <<'HASHES'
133e5c437abe0cf62b2aaf2673a2a05410ef7ed1d71e2258f7894ecb0bf786c5  model.safetensors
77f7423dced0af989500c7d18836daf5784d615c532eda690bfbcc2d587370c0  config.json
85e16f8f9fd4cbbe8d0e3d268a9180a37defe4a320066e85af3521915a5cdfa7  class_mapping.txt
995b9bbfa02675069eea12e2b646f3629baf4fb54df7987836a93f71f61965cd  species_id_to_name.txt
51ce00da70a295fee78c2d3fd031349291cd92fa5917302cce9cceaa4e5280ce  README.md
1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41  labels.json
c71d239df91726fc519c6eb72d318ec65820627232b2f796219e87dcf35d0ab4  LICENSE
HASHES
  test "$(wc -c < model.safetensors)" -eq 370355592
)
