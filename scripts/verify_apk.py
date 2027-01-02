"""Verify actual bundled model, labels, metadata and licenses; no app execution."""
import hashlib
import json
from pathlib import Path
import sys
import zipfile

expected = {
    "labels.json": "1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41",
    "LICENSE": "c71d239df91726fc519c6eb72d318ec65820627232b2f796219e87dcf35d0ab4",
    "ort-LICENSE": "2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c",
    "ort-ThirdPartyNotices.txt": "d8696258afcf9df7827a5e01d6b6d55ee9b461b4e82020f5f48242deb9cc2270",
}
with zipfile.ZipFile(sys.argv[1]) as apk:
    assert not any(n.startswith("assets/plantnet/") for n in apk.namelist()), "Obsolete MobileNet assets bundled"
    for name, digest in expected.items():
        h = hashlib.sha256()
        with apk.open("assets/plantnet_teacher/" + name) as f:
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
    for name in ("welcome.jpg", "atlas/german_names.tsv", "atlas/profiles.json", "atlas/SOURCES.txt",
                 "atlas/bellis.jpg", "atlas/plantago.jpg", "atlas/urtica.jpg", "atlas/trifolium.jpg", "atlas/fagus.jpg", "atlas/digitalis.jpg"):
        local_asset = Path("app/src/main/assets") / name
        assert apk.read("assets/" + name) == local_asset.read_bytes(), name
        print("Offline atlas/hero asset verified:", name)
    names = apk.read("assets/atlas/german_names.tsv")
    assert hashlib.sha256(names).hexdigest() == "56e9a8443b11f69fe6222ce82b1766ab84ee886bb1c7684f3bba913dec5e9c84"
    rows = [line.split("\t") for line in names.decode("utf-8").splitlines()]
    assert len(rows) == 7314 and all(len(r) == 4 and r[0] and r[1] for r in rows)
    assert len({r[0] for r in rows}) == 7314
    index = {r[0] for r in rows}
    labels = json.loads(apk.read(teacher_prefix + "labels.json"))
    assert sum(" ".join(l["species"].split()) in index for l in labels) == 2878
    profiles = json.loads(apk.read("assets/atlas/profiles.json"))
    assert len(profiles) == 10 and all(p["scientific"] in index and p["sources"] and p["foodStatus"] in ("PARTS","PREPARATION","TOXIC","UNKNOWN") for p in profiles)
    aliases = {a.casefold(): p["scientific"] for p in profiles for a in p["everydayAliases"]}
    assert aliases["löwenzahn"] == "Taraxacum sect. Ruderalia Kirschner et al."
    assert aliases["brombeere"] == "Rubus sect. Rubus"
    assert aliases["kartoffel"] == "Solanum tuberosum L."
    assert sum(bool(p.get("group")) for p in profiles) == 2
    assert all(p["habitats"] and all(h in ("WIESE","WALD","GEHOELZ","KULTUR") for h in p["habitats"]) for p in profiles)
    illustrated = [p for p in profiles if p.get("image")]
    assert len(illustrated) == 6 and all("assets/atlas/" + p["image"] in apk.namelist() for p in illustrated)
    print("German reference names:", len(rows), "model labels:", 2878, "profiles:", len(profiles), "illustrated profiles:", len(illustrated))
    assert apk.read("assets/player/LICENSE") == Path("app/src/main/assets/player/LICENSE").read_bytes()
    for name in ("MAPSFORGE-GPL-3.0.txt", "MAPSFORGE-LGPL-3.0.txt", "ANDROIDSVG-APACHE-2.0.txt", "BROUTER-MIT.txt", "SOURCES.txt"):
        local_license = Path("app/src/main/assets/map_licenses") / name
        assert apk.read("assets/map_licenses/" + name) == local_license.read_bytes(), name
        print("Offline map license verified:", name)
    assert "assets/mapsforge/default.xml" in apk.namelist(), "Bundled map render theme missing"
    assert not any(n.lower().endswith((".map",".rd5")) for n in apk.namelist()), "Regional map or routing data must not be in the APK"
    print("Bundled Mapsforge theme present; no region or routing files in APK.")
    for abi in ("arm64-v8a", "x86_64"):
        assert any(p.startswith("lib/" + abi + "/") and "onnxruntime" in p for p in apk.namelist()), abi
print("Offline assets and supported native ABI libraries verified.")
