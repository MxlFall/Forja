"""Pure Python tests for RAR5 packaging guards (synthetic headers only)."""
import pathlib
import struct
import sys
import tempfile
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "tools"))
import forja_rar5_payload as rar

def rejected(fn):
    try:
        fn()
    except RuntimeError:
        return
    raise AssertionError("Expected rejection")

with tempfile.TemporaryDirectory() as td:
    root = pathlib.Path(td)
    payload = root / "payload"
    app = root / "project/app/src/main"
    for abi, (cls, machine) in rar.ABIS.items():
        path = payload / abi / rar.LIB
        path.parent.mkdir(parents=True)
        data = bytearray(64)
        data[:6] = b"\x7fELF" + bytes([cls, 1])
        struct.pack_into("<HH", data, 16, 3, machine)
        path.write_bytes(data)
    (payload / rar.NOTICE).write_text("synthetic test notice")
    rar.validate(payload)
    rar.install(root / "project", app, payload)
    rejected(lambda: rar.install(root / "project", app, payload))
    apk = root / "test.apk"
    with zipfile.ZipFile(apk, "w") as z:
        for abi in rar.ABIS:
            z.write(app / "jniLibs" / abi / rar.LIB, "lib/" + abi + "/" + rar.LIB)
        z.write(app / "assets/forja-licenses" / rar.NOTICE, "assets/forja-licenses/" + rar.NOTICE)
    rar.verify(apk, payload)
    with zipfile.ZipFile(apk, "w") as z:
        z.write(payload / "arm64-v8a" / rar.LIB, "lib/arm64-v8a/" + rar.LIB)
    rejected(lambda: rar.verify(apk, payload))
    (payload / "armeabi-v7a" / rar.LIB).write_bytes((payload / "arm64-v8a" / rar.LIB).read_bytes())
    rejected(lambda: rar.validate(payload))
print("RAR5 packaging guards passed")
