#!/usr/bin/env python3
"""Build the selected Fabric targets and assemble only verified release JARs."""
import argparse
import csv
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
WRAPPER = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")


def check_jar(path, target, version):
    mc = target["minecraft"]
    with zipfile.ZipFile(path) as archive:
        names = archive.namelist()
        metadata = json.loads(archive.read("fabric.mod.json"))
        dependencies = metadata["depends"]
        classes = [name for name in names if name.endswith(".class")]
        expected_major = int(target["java"]) + 44
        if archive.testzip() or len(names) != len(set(names)):
            raise ValueError(f"{path} is corrupt or contains duplicate files")
        if (metadata["id"] != "plasmo_peek" or metadata["name"] != "Plasmo Peek" or metadata["version"] != version
                or metadata["environment"] != "client" or dependencies["minecraft"] != mc
                or dependencies["fabricloader"] != ">=" + target["loader"]
                or dependencies["java"] != ">=" + target["java"]
                or dependencies["fabric-api"] != ">=" + target["fabricApi"].split("+")[0]
                or dependencies["plasmovoice"] != target["voiceRange"]):
            raise ValueError(f"{path} has unexpected metadata")
        for key in ("client", "modmenu"):
            for entry in metadata["entrypoints"][key]:
                if entry.replace(".", "/") + ".class" not in classes:
                    raise ValueError(f"{path} lacks {entry}")
        if any(name.endswith(".jar") or "Test" in name
               or name.startswith(("su/plo/", "net/minecraft/"))
               for name in names):
            raise ValueError(f"{path} contains test classes or bundled dependencies")
        for name in classes:
            data = archive.read(name)
            if int.from_bytes(data[6:8], "big") != expected_major:
                raise ValueError(f"{name} has the wrong Java version")
        ui = archive.read("dev/yohemal/plasmopeek/presentation/compat/GameUi.class")
        minecraft = b"net/minecraft/class_310" if mc.startswith("1.") else b"net/minecraft/client/Minecraft"
        if minecraft not in ui:
            raise ValueError(f"{mc} has an unexpected Minecraft namespace")
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    with (ROOT / "gradle/targets.csv").open(encoding="utf-8") as file:
        targets = {row["minecraft"]: row for row in csv.DictReader(file)}
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("versions", nargs="*", metavar="MC", help="Minecraft versions. Default: all targets")
    args = parser.parse_args()
    unknown = set(args.versions) - targets.keys()
    if unknown:
        parser.error(f"Unknown versions {sorted(unknown)}. Choose from {list(targets)}")
    selected = list(dict.fromkeys(args.versions)) or list(targets)
    properties = dict(line.split("=", 1) for line in (ROOT / "gradle.properties").read_text().splitlines()
                      if "=" in line and not line.startswith("#"))
    version = properties["modVersion"]
    # Each run gets a new directory. Failed builds cannot publish stale files from an earlier run.
    output = ROOT / "build" / "distributions"
    output.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output) as staging:
        folder = Path(staging)
        checksums = []
        for index, mc in enumerate(selected, 1):
            print(f"[{index}/{len(selected)}] Minecraft {mc}", flush=True)
            task = "remapJar" if mc.startswith("1.") else "jar"
            subprocess.run([str(WRAPPER), "check", task, "-Dfabric.loom.ci=true", "--max-workers=4",
                            "-PminecraftVersion=" + mc, "--console=plain"], cwd=ROOT, check=True)
            name = f"plasmo-peek-fabric-{mc}-{version}.jar"
            artifact = folder / name
            artifact.write_bytes((ROOT / "build" / "libs" / name).read_bytes())
            checksums.append(f"{check_jar(artifact, targets[mc], version)}  {name}\n")
        (folder / "SHA256SUMS").write_text("".join(checksums), encoding="utf-8")
        scope = "all" if not args.versions else "mc-" + "-".join(selected)
        destination = output / f"plasmo-peek-{version}-{scope}"
        if destination.exists():
            extra = {item.name for item in destination.iterdir()} - {item.name for item in folder.iterdir()}
            if extra:
                raise ValueError(f"Unexpected files in {destination}: {sorted(extra)}")
            for item in folder.iterdir():
                item.replace(destination / item.name)
        else:
            folder.rename(destination)
        print(f"Verified {len(checksums)} JARs in {destination}")


if __name__ == "__main__":
    main()
