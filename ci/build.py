"""Build NIC from the checkout and pinned, verified compile dependencies."""
import concurrent.futures
import hashlib
import io
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import urllib.request
import zipfile

os.chdir(Path(__file__).resolve().parents[1])
cache = Path(".build/deps")
cache.mkdir(exist_ok=True, parents=True)
deps = json.loads(Path("ci/deps.json").read_text())


def fetch(name):
    url, digest = deps[name]
    path = cache / name
    if not path.exists():
        with urllib.request.urlopen(url, timeout=90) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != digest:
            raise ValueError("Download checksum mismatch: " + name)
        path.write_bytes(data)
    if hashlib.sha256(path.read_bytes()).hexdigest() != digest:
        raise ValueError("Invalid cached dependency: " + name)
    return path


def tree(root):
    return {f.relative_to(root).as_posix(): f.read_bytes()
            for f in root.rglob("*") if f.is_file()}


def pack(files):
    stream = io.BytesIO()
    with zipfile.ZipFile(stream, "w") as jar:
        for name, data in sorted(files.items()):
            jar.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(stream) as jar:
        if jar.testzip():
            raise ValueError("Broken archive")
    return stream.getvalue()


def verify(files):
    meta = json.loads(files["fabric.mod.json"])
    classes = [c for group in meta["entrypoints"].values() for c in group]
    for config in meta.get("mixins", []):
        mix = json.loads(files[config])
        for group in ("mixins", "client"):
            classes.extend(mix["package"] + "." + c for c in mix.get(group, []))
    for c in classes:
        if c.replace(".", "/") + ".class" not in files:
            raise ValueError("Missing class " + c)


with concurrent.futures.ThreadPoolExecutor(5) as pool:
    jars = list(pool.map(fetch, deps))
jars.remove(cache / "base.jar")
with zipfile.ZipFile(cache / "base.jar") as base:
    kast = base.read("META-INF/jars/kastsize.jar")
    with zipfile.ZipFile(io.BytesIO(base.read("META-INF/jars/targethealth.jar"))) as old:
        # Keep upstream classes, two binary-only mixins and assets. Never copy stale NIC overrides.
        target = {}
        for name in old.namelist():
            if old.getinfo(name).is_dir():
                continue
            if name.endswith(".class"):
                rel = name.removeprefix("dev/targethealth/client/")
                if not rel.startswith(("config/", "core/", "gui/", "compat/", "TargetHealth",
                                       "hud/HealthFormat", "hud/TargetHealthHud",
                                       "mixin/LivingEntityMixin", "mixin/MobGlowMixin", "mixin/MobTintMixin")):
                    continue
            target[name] = old.read(name)
target.update(tree(Path("targethealth/resources")))
outer = {"META-INF/jars/kastsize.jar": kast}
for name in ("fabric.mod.json", "snowrain.mixins.json"):
    outer[name] = (Path("snow") / name).read_bytes()
outer.update({"assets/" + n: b for n, b in tree(Path("snow/assets")).items()})

with tempfile.TemporaryDirectory(dir=".build") as tmp:
    temp = Path(tmp)
    for jar in list(jars):
        if jar.name != "api.jar" and not jar.name.startswith("fabric-loader"):
            continue
        with zipfile.ZipFile(jar) as archive:
            for n in archive.namelist():
                if n.startswith("META-INF/jars/") and n.endswith(".jar"):
                    lib = temp / Path(n).name
                    lib.write_bytes(archive.read(n))
                    jars.append(lib)
    for filename, data in (("kast.jar", kast), ("target.jar", pack(target))):
        lib = temp / filename
        lib.write_bytes(data)
        jars.append(lib)
    classes = temp / "classes"
    sources = [f for root in ("src", "targethealth/src", "ci/compile-only")
               for f in Path(root).rglob("*.java")]
    subprocess.run(["javac", "--release", "25", "-encoding", "UTF-8", "-proc:none",
                    "-cp", os.pathsep.join(map(str, jars)), "-d", str(classes),
                    *map(str, sorted(sources))], check=True)
    extras = {"snowrain/ui/" + s.stem for s in Path("targethealth/src/snowrain/ui").glob("*.java")}
    for name, data in tree(classes).items():
        if name.startswith("com/ravenutils/"):
            continue
        if name.startswith("dev/targethealth/") or name.split("$")[0].removesuffix(".class") in extras:
            target[name] = data
        else:
            outer[name] = data

verify(target)
outer["META-INF/jars/targethealth.jar"] = pack(target)
verify(outer)
version = json.loads(outer["fabric.mod.json"])["version"].removesuffix("+mc26.3")
if not re.fullmatch(r"[0-9]+[.][0-9]+[.][0-9]+", version):
    raise ValueError("Expected a numeric release version")
out = Path("dist")
out.mkdir(exist_ok=True)
jar = out / f"NECRONISCOOL-{version}.jar"
addon_meta = json.loads(Path("ci/cosmetics.json").read_bytes())
addon_meta["version"] = json.loads(outer["fabric.mod.json"])["version"]
addon_meta["depends"]["snowrainplus"] = version
addon = {"fabric.mod.json": json.dumps(addon_meta).encode()}
cosmetic_classes = {"snowrain/ui/" + cls for cls in (
    "LocalCape", "Wearables", "CosmeticAddon", "CosmeticScreen", "OutfitSync",
    "KuudraArt", "MoreArt", "BundleArt", "CollectionsArt", "BackSet",
    "HeadwearSet", "ForestPets", "Mascots")}
for name in list(outer):
    if (name.startswith("assets/snowrainplus/loading/") or
            name == "assets/snowrainplus/wearable.png" or
            name.split("$")[0].removesuffix(".class") in cosmetic_classes):
        addon[name] = outer.pop(name)
verify(outer)
verify(addon)
addon_jar = out / f"NIC-Cosmetics-{version}.jar"
addon_jar.write_bytes(pack(addon))
print(addon_jar, hashlib.sha256(addon_jar.read_bytes()).hexdigest())
jar.write_bytes(pack(outer))
print(jar, hashlib.sha256(jar.read_bytes()).hexdigest())
if "GITHUB_OUTPUT" in os.environ:
    with open(os.environ["GITHUB_OUTPUT"], "a") as output:
        print(f"version={version}", file=output)
        print(f"jar={jar}", file=output)
