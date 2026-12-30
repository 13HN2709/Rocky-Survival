"""Verify actual bundled model, labels, metadata and licenses; no app execution."""
import hashlib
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
    for abi in ("arm64-v8a", "x86_64"):
        assert any(p.startswith("lib/" + abi + "/") and "onnxruntime" in p for p in apk.namelist()), abi
print("Offline assets and supported native ABI libraries verified.")
