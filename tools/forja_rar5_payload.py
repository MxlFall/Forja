"""Validate and stage the RAR5 JNI payload; no signing or publication."""
import pathlib
import shutil
import struct
import zipfile

ABIS = {"arm64-v8a": (2, 183), "armeabi-v7a": (1, 40), "x86_64": (2, 62)}
LIB = "libforja_rar5.so"
NOTICE = "libarchive-COPYING.txt"

def check_elf(data, abi):
    cls, machine = ABIS[abi]
    if (len(data) < 64 or data[:4] != b"\x7fELF" or data[4] != cls
            or data[5] != 1 or struct.unpack_from("<HH", data, 16) != (3, machine)):
        raise RuntimeError("Invalid RAR5 shared library for " + abi)

def validate(payload):
    payload = pathlib.Path(payload)
    notice = payload / NOTICE
    if not notice.is_file() or not notice.read_bytes().strip():
        raise RuntimeError("libarchive license missing")
    actual = {p.relative_to(payload).as_posix() for p in payload.rglob("*.so")}
    expected = {abi + "/" + LIB for abi in ABIS}
    if actual != expected:
        raise RuntimeError("RAR5 ABI payload mismatch: " + str(actual ^ expected))
    for abi in ABIS:
        path = payload / abi / LIB
        if path.is_symlink() or not path.is_file():
            raise RuntimeError("Invalid RAR5 payload path")
        check_elf(path.read_bytes(), abi)

def install(project, app, payload):
    project, app, payload = map(pathlib.Path, (project, app, payload))
    validate(payload)
    for abi in ABIS:
        rel = pathlib.Path(abi) / LIB
        for root in project.rglob("jniLibs"):
            if (root / rel).exists():
                raise RuntimeError("Native library collision: " + str(rel))
    notice = app / "assets/forja-licenses" / NOTICE
    if notice.exists():
        raise RuntimeError("RAR5 license collision")
    for abi in ABIS:
        rel = pathlib.Path(abi) / LIB
        dest = app / "jniLibs" / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(payload / rel, dest)
    notice.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(payload / NOTICE, notice)

def verify(apk, payload):
    payload = pathlib.Path(payload)
    validate(payload)
    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        expected = {"lib/" + abi + "/" + LIB for abi in ABIS}
        actual = {name for name in names if name.startswith("lib/") and name.endswith("/" + LIB)}
        if actual != expected:
            raise RuntimeError("RAR5 libraries missing or unexpected in APK")
        for abi in ABIS:
            name = "lib/" + abi + "/" + LIB
            if names.count(name) != 1:
                raise RuntimeError("Duplicate RAR5 library")
            check_elf(z.read(name), abi)
        notice = "assets/forja-licenses/" + NOTICE
        if names.count(notice) != 1 or z.read(notice) != (payload / NOTICE).read_bytes():
            raise RuntimeError("RAR5 license missing or altered in APK")
