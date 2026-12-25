"""Build the NeoForge 1.21.1 and 1.20.1 jars by direct javac + jar packaging.

Usage: python build_neoforge.py 1.21.1|1.20.1
"""
from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BUILD = Path(os.environ.get("AMS_BUILD", r"E:\mc\adjustablemobspawning_build"))
JDK_HOME = Path(os.environ.get("JDK_HOME", r"E:\mc\_jdk\jdk-21.0.13.1+2"))
MC_LIBRARIES = Path(os.environ.get("MC_LIBRARIES", r"E:\mc\.minecraft\libraries"))
MC_NAMED_121 = Path(os.environ.get("MC_NAMED_JAR", r"E:\mc\_mc_named.jar"))
MC_NAMED_120 = Path(os.environ.get("MC_NAMED_JAR_120", r"E:\mc\_mc1201_named.jar"))
NF_121_VERSION_JSON = Path(r"E:\mc\.minecraft\versions\1.21.1-NeoForge_21.1.268\1.21.1-NeoForge_21.1.268.json")
NF_120_UNIVERSAL = Path(r"E:\mc\_neoforge47_universal.jar")
NF_120_LIBS = Path(r"E:\mc\_nf47_libs")
VERSION = "1.1.0"
MOD_ID = "adjustablemobspawning"
DLL = Path(os.environ.get("AMS_DLL", r"E:\mc\adjustablemobspawning_target\release\adjustable_mob_spawning_core.dll"))
NATIVE_IN_JAR = "native/windows-x86_64/adjustable_mob_spawning_core.dll"


def run(cmd):
    print(">>", " ".join(str(x) for x in cmd[:8]), "..." if len(cmd) > 8 else "")
    result = subprocess.run(cmd)
    if result.returncode != 0:
        raise SystemExit(f"command failed: {result.returncode}")


def java_classpath(target: str) -> str:
    # Use the exact 1.21.1 NeoForge runtime library set. Using every jar under
    # .minecraft/libraries would also pick up Java-25-compiled libraries from
    # newer Minecraft installs, which javac 21 cannot read.
    jars = []
    try:
        version = json.loads(NF_121_VERSION_JSON.read_text(encoding="utf-8"))
        for library in version.get("libraries", []):
            artifact = library.get("downloads", {}).get("artifact", {})
            rel = artifact.get("path")
            if rel:
                jars.append(str(MC_LIBRARIES / rel))
    except Exception as exc:
        print("warning: could not read NeoForge version json:", exc)
        jars = [str(p) for p in sorted(MC_LIBRARIES.rglob("*.jar"))]
    if target == "1.21.1":
        jars.append(str(MC_LIBRARIES / "net/neoforged/neoforge/21.1.268/neoforge-21.1.268-universal.jar"))
        jars.append(str(MC_LIBRARIES / "net/neoforged/neoforge/21.1.268/neoforge-21.1.268-client.jar"))
        jars.append(str(MC_NAMED_121))
        # The Fabric-Loom-rebuilt named Minecraft jar carries Fabric's
        # @Environment annotation; Fabric Loader supplies EnvType for javac.
        fabric_loader = sorted((MC_LIBRARIES / "net/fabricmc/fabric-loader").glob("*/*.jar"))
        if fabric_loader:
            jars.append(str(fabric_loader[-1]))
    else:
        jars.append(str(MC_NAMED_120))
        jars.append(str(NF_120_UNIVERSAL))
        jars.extend(str(p) for p in sorted(NF_120_LIBS.glob("*.jar")))
    # Keep order deterministic and drop duplicates.
    out, seen = [], set()
    for jar in jars:
        norm = os.path.normcase(jar)
        if norm not in seen and Path(jar).exists():
            seen.add(norm)
            out.append(jar)
    return ";".join(out)


def main():
    if len(sys.argv) != 2 or sys.argv[1] not in ("1.21.1", "1.20.1"):
        raise SystemExit("usage: build_neoforge.py 1.21.1|1.20.1")
    target = sys.argv[1]
    platform = ROOT / "platforms" / f"neoforge-{target}"
    work = BUILD / f"neoforge-{target}"
    src = work / "java-src"
    classes = work / "classes"
    if src.exists():
        shutil.rmtree(src)
    if classes.exists():
        shutil.rmtree(classes)
    shutil.copytree(ROOT / "common" / "src" / "main" / "java", src / "common")
    shutil.copytree(platform / "src" / "main" / "java", src / "platform")
    classes.mkdir(parents=True)

    sources = [str(p) for p in sorted(src.rglob("*.java"))]
    argfile = work / "javac-args.txt"
    release = "21" if target == "1.21.1" else "17"
    args = ["-encoding", "UTF-8", "-proc:none", "--release", release, "-cp", java_classpath(target),
            "-d", str(classes)] + sources
    argfile.write_text("\n".join(args) + "\n", encoding="ascii")
    run([str(JDK_HOME / "bin" / "javac.exe"), f"@{argfile}"])

    release_dir = ROOT / "release"
    release_dir.mkdir(exist_ok=True)
    artifact = release_dir / f"{MOD_ID}-neoforge-{target}-{VERSION}.jar"
    common_res = ROOT / "common" / "src" / "main" / "resources"
    platform_res = platform / "src" / "main" / "resources"
    manifest = ("Manifest-Version: 1.0\r\n"
                f"Implementation-Title: {MOD_ID}\r\n"
                "Implementation-Version: " + VERSION + "\r\n"
                "MixinConfigs: adjustablemobspawning.mixins.json\r\n\r\n")
    with zipfile.ZipFile(artifact, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        z.writestr("META-INF/MANIFEST.MF", manifest.encode("utf-8"))
        for p in sorted(classes.rglob("*")):
            if p.is_file():
                z.write(p, p.relative_to(classes).as_posix())
        for res in (platform_res, common_res):
            for p in sorted(res.rglob("*")):
                if not p.is_file():
                    continue
                rel = p.relative_to(res).as_posix()
                if rel.startswith("native/"):
                    continue
                z.write(p, rel)
        z.write(DLL, NATIVE_IN_JAR)

    with zipfile.ZipFile(artifact) as z:
        bad = z.testzip()
        if bad:
            raise SystemExit(f"corrupt jar entry: {bad}")
        names = z.namelist()
        required = {"META-INF/MANIFEST.MF", NATIVE_IN_JAR, "adjustablemobspawning.mixins.json"}
        required.add("META-INF/neoforge.mods.toml" if target == "1.21.1" else "META-INF/mods.toml")
        if not required.issubset(names):
            raise SystemExit("missing " + str(required - set(names)))
        for lang in ("en_us.json", "zh_cn.json"):
            json.loads(z.read(f"assets/{MOD_ID}/lang/{lang}").decode("utf-8"))
        print("jar:", artifact)
        print("entries:", len(names), "size:", artifact.stat().st_size)


if __name__ == "__main__":
    main()
