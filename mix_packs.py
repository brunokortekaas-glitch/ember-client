"""Combine resource packs.
python mix_packs.py base.zip out.zip pickaxe=packA.zip axe=packB.zip
"""
import re, sys, zipfile

base, out, *picks = sys.argv[1:]
files = {}
with zipfile.ZipFile(base) as z:
    for n in z.namelist():
        files[n] = z.read(n)
for pick in picks:
    word, pack = pick.split("=", 1)
    # "axe" must not also match "pickaxe"
    rx = re.compile(rf"assets/minecraft/(textures|models|items)/(.*/)?([a-z]+_)?{re.escape(word)}(_[a-z0-9_]+)?\.(png|json|png\.mcmeta)$")
    with zipfile.ZipFile(pack) as z:
        found = [n for n in z.namelist() if rx.match(n)]
        for n in found:
            files[n] = z.read(n)
    print(f"{word}: {len(found)} files from {pack}")
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for n, data in files.items():
        z.writestr(n, data)
