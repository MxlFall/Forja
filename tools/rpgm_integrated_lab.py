#!/usr/bin/env python3
"""Stage and inject an x86_64-only RGSS test payload into the Ren'Py APK.
Never used by the permanent-signing workflow. No arbitrary game launch.
"""
import hashlib
import json
import os
import pathlib
import re
import shutil
import sys
import xml.etree.ElementTree as ET
import zipfile

ROOT=pathlib.Path(__file__).resolve().parents[1]

def stage(upstream, apk, output):
    upstream=pathlib.Path(upstream)
    output=pathlib.Path(output)
    output.mkdir(parents=True,exist_ok=False)
    java=upstream/"app/src/main/java"
    shutil.copytree(java/"com/forja/rgss/sdl",output/"java/com/forja/rgss/sdl")
    dest=output/"java/com/hatkid/mkxpz"
    dest.mkdir(parents=True)
    shutil.copy2(ROOT/"runtime/rpgm/ForjaIntegratedLabActivity.java",dest/"MainActivity.java")
    for name in ("ForjaSmokeActivity.java","ForjaRpgControls.java"):
        shutil.copy2(java/"com/hatkid/mkxpz"/name,dest/name)
    shutil.copytree(upstream/"app/src/main/assets/forja-smoke",output/"assets/forja-smoke")
    shutil.copy2(upstream/"LICENSE",output/"LICENSE.mkxp-z")
    with zipfile.ZipFile(apk) as z:
        names=[n for n in z.namelist() if re.fullmatch(r"lib/x86_64/lib[\w.-]+\.so",n)]
        if not {"lib/x86_64/libmkxp-z.so","lib/x86_64/libSDL2.so","lib/x86_64/libruby.so"}.issubset(names):
            raise RuntimeError("Missing native RGSS payload")
        for name in names:
            target=output/name
            target.parent.mkdir(parents=True,exist_ok=True)
            target.write_bytes(z.read(name))
    print("Staged isolated RGSS test payload, x86_64 only",flush=True)

def install(project, app):
    payload=pathlib.Path(os.environ["FORJA_RGSS_LAB_DIR"])
    # Fail rather than overwrite any engine library, Java class or asset.
    for src in (payload/"java").rglob("*.java"):
        dest=app/"java"/src.relative_to(payload/"java")
        if dest.exists():raise RuntimeError("Java collision: "+str(dest))
        dest.parent.mkdir(parents=True,exist_ok=True)
        shutil.copy2(src,dest)
    for src in (payload/"lib/x86_64").glob("*.so"):
        rel=pathlib.Path("x86_64")/src.name
        for root in project.rglob("jniLibs"):
            if (root/rel).exists():raise RuntimeError("Native library collision: "+str(rel))
        dest=app/"jniLibs"/rel
        dest.parent.mkdir(parents=True,exist_ok=True)
        shutil.copy2(src,dest)
    assets=app/"assets"
    if (assets/"forja-smoke").exists():raise RuntimeError("Asset collision")
    shutil.copytree(payload/"assets/forja-smoke",assets/"forja-smoke")
    shutil.copy2(payload/"LICENSE.mkxp-z",assets/"LICENSE.mkxp-z")
    manifest=app/"AndroidManifest.xml"
    tree=ET.parse(manifest)
    ns="{http://schemas.android.com/apk/res/android}"
    application=tree.getroot().find("application")
    ET.SubElement(application,"activity",{ns+"name":"com.hatkid.mkxpz.MainActivity",ns+"exported":"false",
        ns+"process":":rgss",ns+"screenOrientation":"sensorLandscape",ns+"launchMode":"singleTask",
        ns+"configChanges":"orientation|screenSize|keyboardHidden|keyboard|uiMode|screenLayout|smallestScreenSize",
        ns+"theme":"@android:style/Theme.DeviceDefault.NoActionBar.Fullscreen"})
    # Only this lab activity is exported, and it accepts fixture numbers only.
    ET.SubElement(application,"activity",{ns+"name":"com.hatkid.mkxpz.ForjaSmokeActivity",ns+"exported":"true"})
    tree.write(manifest,encoding="utf-8",xml_declaration=True)
    gradle=project/"app/build.gradle"
    with gradle.open("a",encoding="utf-8") as out:
        out.write("\nandroid { buildTypes { release { debuggable true } } }\n")

def verify(apk,payload):
    payload=pathlib.Path(payload)
    with zipfile.ZipFile(apk) as z:
        names=set(z.namelist())
        required={"lib/x86_64/librenpython.so","lib/x86_64/librenpython7.so","assets/forja-common.zip","assets/forja7/private.mp3","assets/forja-smoke/rgss1/Data/Scripts.rxdata"}
        if not required.issubset(names):raise RuntimeError("Missing VN or RGSS test assets: "+str(required-names))
        libs={}
        for src in (payload/"lib/x86_64").glob("*.so"):
            name="lib/x86_64/"+src.name
            if name not in names:raise RuntimeError("Missing RGSS library: "+name)
            # Android Gradle may strip symbols; require a nonempty ELF.
            content=z.read(name)
            if not content.startswith(b"\x7fELF"):raise RuntimeError("Not ELF: "+name)
            libs[name]=hashlib.sha256(content).hexdigest()
        report={"status":"combined APK packaged, not device-tested","rgss_abi":"x86_64","libraries":libs,"release":False}
        pathlib.Path("rpgm-combined-report.json").write_text(json.dumps(report,indent=2))
        print(json.dumps(report,indent=2))

if __name__=="__main__":
    if sys.argv[1]=="stage":stage(*sys.argv[2:])
    elif sys.argv[1]=="verify":verify(*sys.argv[2:])
    else:raise RuntimeError("Unknown command")
