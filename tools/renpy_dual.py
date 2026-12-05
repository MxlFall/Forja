"""Experimental shared Java/JNI bridge. Never silently publish incompatible ABIs."""
import os
import pathlib
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from renpy_build import replace_once

def declarations(root):
    result = {}
    for path in root.rglob("*.java"):
        src = path.read_text(encoding="utf-8")
        pkg = re.search(r"(?m)^\s*package\s+([\w.]+);",src)
        if not pkg or not pkg.group(1).startswith(("org.libsdl.","org.renpy.android")):
            continue
        # Include Java return type, parameters and static/instance distinction.
        for match in re.finditer(r"(?m)^[ \t]*(?:(?:public|private|protected|static|final|synchronized)\s+)*native\s+([\w.\[\]<>]+)\s+(\w+)\s*\(([^)]*)\)\s*;",src):
            params=[]
            for raw in match.group(3).split(","):
                raw=raw.strip()
                if raw:
                    raw=re.sub(r"\bfinal\s+","",raw)
                    parts=raw.rsplit(None,1)
                    params.append(re.sub(r"\s+","",parts[0]+("[]" if len(parts)>1 and parts[1].endswith("[]") else "")))
            key=(pkg.group(1)+"."+path.stem,match.group(2))
            signature=(match.group(1),tuple(params),"static" in match.group(0).split("native",1)[0].split())
            result[key]=signature
    return result

def install(project, java, app):
    payload=pathlib.Path(os.environ["FORJA_LEGACY_DIR"])
    module=next(p for p in java.parents if p.name=="renpyandroid")
    current=declarations(module/"src/main/java")
    previous=declarations(payload/"java")
    if not current or not previous:
        raise RuntimeError("Unable to inspect both JNI declaration sets")
    mismatch={str(key):(value,previous.get(key)) for key,value in current.items() if previous.get(key)!=value}
    if mismatch:
        print("Incompatible shared Java/JNI declarations:",mismatch,flush=True)
        raise RuntimeError("Legacy JNI bridge requires adaptation; stable build not affected")
    # Native symbols must be available in both ARM ABIs.
    libroot=module/"src/main/jniLibs"
    for abi in ("arm64-v8a","armeabi-v7a","x86_64"):
        source=payload/"lib"/abi/"librenpython.so"
        target=libroot/abi/"librenpython.so"
        if not target.exists():
            continue
        if not source.is_file():
            raise RuntimeError("Legacy library missing for "+abi)
        def symbols(path):
            output=subprocess.check_output(["readelf","-Ws",str(path)],text=True)
            return set(re.findall(r"\bJava_[A-Za-z0-9_]+\b",output))
        old=symbols(source);new=symbols(target)
        if not new.issubset(old):
            raise RuntimeError("Missing legacy JNI symbols for "+abi+": "+str(sorted(new-old)))
        shutil.copy2(source,target.with_name("librenpython7.so"))
    # Keep the exact same native owner class names; separate processes load
    # only one library each. SDL chooses its main shared object from the last
    # library in getLibraries().
    sdl=list(module.rglob("SDLActivity.java"))
    if len(sdl)!=1:
        raise RuntimeError("Cannot inspect SDL activity")
    text=sdl[0].read_text()
    main=re.search(r"getMainSharedObject\s*\(\s*\)\s*\{(.{0,1600})",text,re.S)
    if not main or "getLibraries()" not in main.group(1):
        raise RuntimeError("SDL main library selection needs explicit adaptation")
    legacy=java.with_name("ForjaLegacyActivity.java")
    legacy.write_text('''package org.renpy.android;
public class ForjaLegacyActivity extends PythonSDLActivity {
    @Override protected String[] getLibraries() { return new String[]{"renpython7"}; }
}
''',encoding="utf-8")
    # Shared activity chooses independent data and common resources.
    replace_once(java,'unpackData("private", getFilesDir());','''File forjaPrivate = getFilesDir();
        if (this instanceof ForjaLegacyActivity) {
            forjaPrivate = new File(getFilesDir(),"forja-private-7.8.7-r2");
            if (!forjaPrivate.isDirectory() && !forjaPrivate.mkdirs()) throw new IllegalStateException("Cannot create legacy runtime");
            File marker = new File(forjaPrivate,".ready");
            if (!marker.isFile()) {
                AssetExtract ae = new AssetExtract(this);
                if (!ae.extractTar("forja7/private.mp3",forjaPrivate.getAbsolutePath())) throw new IllegalStateException("Cannot unpack RenPy 7");
                try { if (!marker.createNewFile() && !marker.isFile()) throw new java.io.IOException("Legacy marker"); }
                catch (java.io.IOException e) { throw new IllegalStateException(e); }
            }
            new File(forjaPrivate,"main.pyo").delete();
        } else {
            unpackData("private", forjaPrivate);
        }''')
    replace_once(java,'nativeSetEnv("ANDROID_PRIVATE", getFilesDir().getAbsolutePath());','nativeSetEnv("ANDROID_PRIVATE", forjaPrivate.getAbsolutePath());')
    replace_once(java,'getAssets().open("forja-controls.rpy")','getAssets().open(this instanceof ForjaLegacyActivity ? "forja7/controls.rpy" : "forja-controls.rpy")')
    replace_once(java,'new File(getFilesDir(), "forja-common-8.5.0-r1")','new File(getFilesDir(), this instanceof ForjaLegacyActivity ? "forja-common-7.8.7-r1" : "forja-common-8.5.0-r1")')
    replace_once(java,'getAssets().open("forja-common.zip")','getAssets().open(this instanceof ForjaLegacyActivity ? "forja7/common.zip" : "forja-common.zip")')
    # Legacy data resides in a subdirectory of the existing Saves / Slots,
    # preserving normal v8 paths. All log readers use a single helper.
    source=java.read_text()
    source=source.replace('new File(save.getParentFile(),"Slots")','(this instanceof ForjaLegacyActivity ? new File(save.getParentFile().getParentFile(),"Slots/RenPy7") : new File(save.getParentFile(),"Slots"))')
    # logs remain alongside the game home; legacy has a distinct directory.
    source=source.replace('new File(save.getParentFile(), "logs")','forjaLogs(save)')
    source=source.replace('new File(new File(forjaSavePath).getParentFile(),"logs")','forjaLogs(new File(forjaSavePath))')
    source=source.replace('new File(new File(new File(save).getParentFile(),"logs"),"progress.txt")','new File(forjaLogs(new File(save)),"progress.txt")')
    source=source.replace('new File(new File(forjaSave).getParentFile(),"logs")','forjaLogs(new File(forjaSave))')
    helper='''
    private File forjaLogs(File save) {
        if (this instanceof ForjaLegacyActivity) return new File(save.getParentFile().getParentFile(),"logs-renpy7");
        return new File(save.getParentFile(),"logs");
    }
'''
    index=source.rfind("}")
    java.write_text(source[:index]+helper+source[index:],encoding="utf-8")
    art=app/"assets/forja7"
    art.mkdir(parents=True,exist_ok=True)
    for name in ("private.mp3","common.zip","controls.rpy"):
        shutil.copy2(payload/name,art/name)
    manifest=app/"AndroidManifest.xml"
    tree=ET.parse(manifest)
    ns="{http://schemas.android.com/apk/res/android}"
    application=tree.getroot().find("application")
    engine=next(x for x in application.findall("activity") if x.get(ns+"name","").endswith("PythonSDLActivity"))
    attrs=dict(engine.attrib)
    attrs.update({ns+"name":"org.renpy.android.ForjaLegacyActivity",ns+"process":":renpy7",ns+"taskAffinity":"com.mxlfall.forja.runtime7",ns+"exported":"false"})
    ET.SubElement(application,"activity",attrs)
    tree.write(manifest,encoding="utf-8",xml_declaration=True)
    print("Experimental dual-runtime payload injected; device test still required.",flush=True)
