#!/usr/bin/env python3
"""Independent Ren'Py 7 candidate audit; does not modify or publish Forja APKs."""
import hashlib, json, os, pathlib, subprocess, tarfile, zipfile
VERSION="7.8.7"
root=pathlib.Path(os.environ["RUNNER_TEMP"])/"forja-renpy7"
root.mkdir(exist_ok=True)
base="https://www.renpy.org/dl/"+VERSION+"/"
report={"version":VERSION,"source_tag":"7.8.7.25031702","status":"audit only; runtime not integrated"}
for name in ("sdk.tar.bz2","rapt.zip"):
    filename="renpy-"+VERSION+"-"+name
    dest=root/filename
    subprocess.run(["curl","--fail","--location","--retry","3","--output",str(dest),base+filename],check=True)
    h=hashlib.sha256()
    with dest.open("rb") as stream:
        for chunk in iter(lambda:stream.read(1024*1024),b""):h.update(chunk)
    report[name]={"size":dest.stat().st_size,"sha256":h.hexdigest()}
    if name.startswith("sdk"):
        with tarfile.open(dest,"r:bz2") as archive:
            names=archive.getnames()
            report[name]["entrypoints"]=[x for x in names if x.endswith(("/renpy.sh","/renpy.py","/renpy/common/_errorhandling.rpym"))]
    else:
        with zipfile.ZipFile(dest) as archive:
            names=archive.namelist()
            report[name]["java_activities"]=[x for x in names if x.endswith(("PythonSDLActivity.java","SDLActivity.java","PythonActivity.java"))]
            report[name]["native_libraries"]=[x for x in names if x.endswith(".so")]
            report[name]["native_archives"]=[x for x in names if x.endswith((".aar",".zip",".tar.gz",".tar.bz2"))]
            report[name]["build_files"]=[x for x in names if x.endswith(("build.gradle","settings.gradle","buildlib/rapt/build.py"))]
report["integration_requirements"]=["Separate Python 2 and Python 3 native libraries and processes","Prevent common resource and private runtime directory collisions","Validate armv7 and arm64, manifest and JNI bindings","Run actual game tests before enabling engine selection"]
print(json.dumps(report,ensure_ascii=False,indent=2))
pathlib.Path("renpy7-audit.json").write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding="utf-8")
