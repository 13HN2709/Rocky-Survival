"""Rebuild the curated TSV from the pinned CC-BY 4.0 archives and label file.
Arguments: German Red List zip, Bavaria taxon zip, model labels.json, output TSV.
No remote access here; sources/versions/hashes in app/src/main/assets/atlas/SOURCES.txt.
"""
import csv
import zipfile
import io
import collections
import json
import re
import hashlib
from pathlib import Path
import sys

depath, bvpath, labelpath, output = map(Path, sys.argv[1:])
def check(path, expected):
    with path.open("rb") as f:
        assert hashlib.file_digest(f, "sha256").hexdigest() == expected, path

check(depath, "b345fdf50e68d40aea2a13f362b1e1e81b3de789abf6467dfdde4cda35d8c8b8")
check(bvpath, "c5bdc71469f46881b343ac74d826ee95d5fd1e3a1e5ddc7d57873f4106cdd2b7")
check(labelpath, "1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41")

def rows(z, file, delimiter):
    return list(csv.DictReader(io.StringIO(z.read(file).decode("utf-8-sig")), delimiter=delimiter))

with zipfile.ZipFile(depath) as z:
    tx = rows(z, "taxon.txt", "\t")
    d = {r["id"]:r["threatStatus"] for r in rows(z,"distribution.txt","\t")}
with zipfile.ZipFile(bvpath) as z:
    btx = rows(z,"taxon.csv",",")
    bn = collections.defaultdict(list)
    for n in rows(z,"common-names.csv",","):
        if n["language"]=="de" and n["vernacularName"].strip():
            bn[n["taxonID"]].append(n["vernacularName"].strip())
labels = json.loads(labelpath.read_text(encoding="utf-8"))
def norm(s): return " ".join(s.split())
b = collections.defaultdict(set)
g = collections.defaultdict(set)
for r in btx:
    if r["taxonomicStatus"]=="accepted" and r["taxonRank"]=="species" and bn[r["taxonID"]]:
        b[norm(r["scientificName"])].update(bn[r["taxonID"]])
for r in tx:
    if r["language"]=="de" and r["vernacularName"].strip():
        g[norm(r["scientificName"])].add((r["vernacularName"].strip(),d.get(r["id"],"")))
res = {}
for sci,vals in g.items():
    if len(vals)==1:
        name,red=next(iter(vals))
        res[sci]=[name,"DE2018",red]
for sci,names in b.items():
    if sci not in res and len(names)==1:
        res[sci]=[next(iter(names)),"BAV",""]
pat = re.compile(r"^([A-Z][A-Za-z-]+ [a-z][a-z-]+)(?:$| (?:[A-Z(].*))")
canon = collections.defaultdict(set)
for sci,(n,src,red) in res.items():
    m=pat.fullmatch(sci)
    if m: canon[m[1]].add((n,src))
for row in labels:
    sci=norm(row["species"])
    m=pat.fullmatch(sci)
    if sci not in res and m:
        vals=canon.get(m[1],set())
        de={n for n,src in vals if src=="DE2018"}
        bv={n for n,src in vals if src=="BAV"}
        if len(de|bv)==1:
            res[sci]=[next(iter(de|bv)),"DE2018" if de else "BAV",""]
with output.open("w",encoding="utf-8",newline="") as f:
    for s,(n,src,red) in sorted(res.items()):
        if any(ch in (s+n+src+red) for ch in "\t\r\n") or len(s)>250 or len(n)>250:
            continue
        f.write(f"{s}\t{n}\t{src}\t{red}\n")
check(output,"56e9a8443b11f69fe6222ce82b1766ab84ee886bb1c7684f3bba913dec5e9c84")
print("Local German names:",len(res),"ordered model labels covered:",sum(norm(r["species"]) in res for r in labels))
