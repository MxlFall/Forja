#!/usr/bin/env python3
"""Inspect the isolated GPL candidate; publish reports, not binaries."""
import hashlib
import json
import os
import pathlib
import re
import subprocess
import sys

root = pathlib.Path(sys.argv[1]).resolve()
abi = sys.argv[2]
expected = "88d16d3fbce67e74a0d219e2ab9e81588184b1a2"
commit = subprocess.check_output(["git","-C",str(root),"rev-parse","HEAD"],text=True).strip()
assert commit == expected, "Unexpected source revision"
readelf = pathlib.Path(os.environ["ANDROID_NDK_HOME"])/"toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf"
libs = root/"app/libs"/abi
report = {"source": "https://github.com/BookerRues9/mkxp-z-android-reworked",
          "commit":commit,"abi":abi,"license":"GPL-3.0; review all transitive licenses before distribution",
          "status":"inspection pending","libraries":{}}
try:
    files = sorted(libs.glob("*.so"))
    if not files:
        raise RuntimeError("ndk-build produced no libraries for "+abi)
    names = {f.name for f in files}
    required = {"libmkxp-z.so","libruby.so","libSDL2.so"}
    if not required.issubset(names):
        raise RuntimeError("Missing engine libraries: "+str(required-names))
    system = set("libc.so libm.so libdl.so liblog.so libz.so libandroid.so libEGL.so libGLESv1_CM.so libGLESv2.so libOpenSLES.so libjnigraphics.so libatomic.so libstdc++.so libmediandk.so libaaudio.so".split())
    missing = []
    for f in files:
        dynamic = subprocess.check_output([str(readelf),"-d",str(f)],text=True)
        symbols = subprocess.check_output([str(readelf),"-Ws",str(f)],text=True)
        headers = subprocess.check_output([str(readelf),"-h",str(f)],text=True)
        dependencies = re.findall(r"Shared library: \[([^]]+)\]",dynamic)
        missing.extend(f.name+" -> "+x for x in dependencies if x not in names and x not in system)
        report["libraries"][f.name] = {
            "bytes":f.stat().st_size,
            "sha256":hashlib.sha256(f.read_bytes()).hexdigest(),
            "machine": next((l.strip() for l in headers.splitlines() if "Machine:" in l),""),
            "needed":dependencies,
            "soname":re.findall(r"Library soname: \[([^]]+)\]",dynamic),
            "jni": sorted(set(re.findall(r"\bJava_[A-Za-z0-9_]+\b",symbols))),
            "sdl_main":bool(re.search(r"\bSDL_main\b",symbols)),
        }
    report["unresolved"] = missing
    report["java_classes"] = sorted(str(x.relative_to(root)) for x in (root/"app/src/main/java").rglob("*.java"))
    report["dependency_versions"] = json.loads((root/"deps.json").read_text())
    if missing:
        raise RuntimeError("Unresolved native dependencies: "+str(missing))
    report["status"] = "native candidate compiled and inspected; not integrated or executed"
finally:
    pathlib.Path("rpgm-audit-"+abi+".json").write_text(json.dumps(report,indent=2),encoding="utf-8")
    print(json.dumps(report,indent=2))
