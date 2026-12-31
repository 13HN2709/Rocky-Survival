#!/usr/bin/env bash
# Build-only ONNX Runtime license acquisition; no MobileNet model is fetched or bundled.
set -euo pipefail
dest="app/src/main/assets/plantnet_teacher"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
ort="https://raw.githubusercontent.com/microsoft/onnxruntime/v1.32.0"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$ort/LICENSE" -o "$tmp/ort-LICENSE"
curl --fail --location --retry 3 --connect-timeout 30 --max-time 60 "$ort/ThirdPartyNotices.txt" -o "$tmp/ort-ThirdPartyNotices.txt"
(
 cd "$tmp"
 sha256sum --check <<'HASHES'
2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c  ort-LICENSE
d8696258afcf9df7827a5e01d6b6d55ee9b461b4e82020f5f48242deb9cc2270  ort-ThirdPartyNotices.txt
HASHES
)
mkdir -p "$dest"
install -m 0644 "$tmp"/{ort-LICENSE,ort-ThirdPartyNotices.txt} "$dest/"
