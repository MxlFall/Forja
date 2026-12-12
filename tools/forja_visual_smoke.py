#!/usr/bin/env python3
"""Exercise the real integrated APK in a fresh emulator. No personal files,
production signing keys, commercial games, test-only release activities or screenshots
of simulated UI. Only the synthetic Ren'Py game and native launcher are exercised."""
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.mxlfall.forja"
OUT = pathlib.Path("forja-visual-report")
OUT.mkdir(exist_ok=True)
REPORT = []
def adb(*args, timeout=45):
    return subprocess.check_output(["adb", *args], timeout=timeout)
def shell(*args):
    return adb("shell", *args).decode("utf-8", "replace").strip()
def note(s):
    print(s, flush=True)
    REPORT.append(s)
    (OUT / "report.txt").write_text("\n".join(REPORT) + "\n", encoding="utf-8")
def snapshot(name):
    data = adb("exec-out", "screencap", "-p")
    if not data.startswith(b"\x89PNG\r\n\x1a\n"):
        raise RuntimeError("Invalid screenshot: " + name)
    (OUT / (name + ".png")).write_bytes(data)
def hierarchy():
    shell("uiautomator", "dump", "/sdcard/forja-ci-window.xml")
    raw = adb("exec-out", "cat", "/sdcard/forja-ci-window.xml")
    return ET.fromstring(raw), raw
def nodes_for(root, label):
    wanted = label.strip().casefold()
    return [n for n in root.iter("node") if wanted in ((n.get("text") or "").strip().casefold(), (n.get("content-desc") or "").strip().casefold())]
def wait(label, seconds=45):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        try:
            root, raw = hierarchy()
            if nodes_for(root, label):
                return root, raw
        except (ET.ParseError, subprocess.SubprocessError):
            pass
        time.sleep(1)
    raise RuntimeError("Expected visible label missing: " + label)
def screen(name, *labels):
    end = time.monotonic() + 45
    missing = list(labels)
    while time.monotonic() < end:
        try:
            root, raw = hierarchy()
            missing = [label for label in labels if not nodes_for(root, label)]
            if not missing:
                break
        except (ET.ParseError, subprocess.SubprocessError):
            pass
        time.sleep(1)
    else:
        raise RuntimeError(name + ": missing " + ", ".join(missing))
    snapshot(name)
    (OUT / (name + ".xml")).write_bytes(raw)
    note(name + " — visible: " + ", ".join(labels))
def tap(label):
    root, _ = wait(label)
    nodes = nodes_for(root, label)
    nodes.sort(key=lambda n: n.get("clickable") != "true")
    for n in nodes:
        bounds = list(map(int, re.findall(r"\d+", n.get("bounds", ""))))
        if len(bounds) != 4:
            continue
        x1,y1,x2,y2 = bounds
        if x2 > x1 and y2 > y1:
            shell("input", "tap", str((x1+x2)//2), str((y1+y2)//2))
            time.sleep(.5)
            return
    raise RuntimeError("No usable bounds: " + label)
def launch():
    shell("am", "force-stop", PKG)
    shell("am", "start", "-W", "-n", PKG + "/.MainActivity")
def orient(rotation):
    shell("settings", "put", "system", "accelerometer_rotation", "0")
    shell("settings", "put", "system", "user_rotation", str(rotation))
    time.sleep(2)
def back():
    shell("input", "keyevent", "4")
    time.sleep(.5)
def main():
    adb("install", "-r", sys.argv[1], timeout=180)
    shell("pm", "grant", PKG, "android.permission.READ_EXTERNAL_STORAGE")
    shell("pm", "grant", PKG, "android.permission.WRITE_EXTERNAL_STORAGE")
    shell("wm", "size", "720x1600")
    shell("wm", "density", "320")
    orient(0)
    shell("logcat", "-c")
    launch()
    screen("01-home-portrait", "FORJA", "Início", "Consoles", "Configurações", "Perfis", "Arquivos")
    tap("Opções")
    screen("02-options", "Visualização", "Ordenar", "Filtrar plataformas")
    tap("Visualização")
    screen("03-visualization", "Lista", "Grade", "Aplicar")
    tap("Cancelar")
    tap("Configurações")
    screen("04-general-settings", "Gerais", "Console", "Jogo", "Galeria de jogos")
    tap("Console")
    screen("05-console-picker", "Escolher console ou plataforma", "Nintendo")
    tap("Cancelar")
    back()
    tap("Arquivos")
    screen("06-files", "Visualização", ".Forja")
    back()
    # Compare real UI at the Moto E7's approximate 360dp width in both orientations.
    orient(1)
    launch()
    screen("07-home-landscape", "FORJA", "Início", "Configurações")
    tap("Configurações")
    screen("08-settings-landscape", "Gerais", "Console", "Jogo")
    back()
    # A synthetic, self-authored three-file Ren'Py fixture is imported through the
    # real library scanner; no debug injection into app data.
    base = "/sdcard/Documents/.Forja/PC/Visual Novel/Forja-CI-VN/game"
    shell("mkdir", "-p", "'" + base + "'")
    fixture = OUT / "fixture-source"
    fixture.mkdir(exist_ok=True)
    contents = {
        "script.rpy": 'label start:\n    scene black\n    "Forja visual test"\n    "Second line"\n    return\n',
        "options.rpy": 'define config.name = "Forja-CI-VN"\ndefine config.version = "1.0"\n',
        "screens.rpy": '# Synthetic fixture; use the engine default screens.\n',
    }
    for name, body in contents.items():
        p = fixture / name
        p.write_text(body, encoding="utf-8")
        adb("push", str(p), base + "/" + name)
    tap("Opções")
    tap("Atualizar biblioteca")
    tap("Buscar na pasta .Forja")
    # Scan completion can be reported in a modal; dismiss only known OK/Fechar.
    end = time.monotonic() + 60
    while time.monotonic() < end:
        root, _ = hierarchy()
        if nodes_for(root, "OK"):
            tap("OK")
        elif nodes_for(root, "Fechar"):
            tap("Fechar")
        elif nodes_for(root, "Todos"):
            break
        time.sleep(1)
    tap("Todos")
    screen("09-library-fixture", "Forja-CI-VN · 1.0", "Visual Novel")
    note("Library scan and synthetic VN entry verified. Runtime menu/slots require separate in-game visual and interaction verification; this report does not assert them.")
    note("PASS: launcher visual smoke; no production APK published.")
try:
    main()
except Exception as e:
    note("FAIL: " + repr(e))
    try:
        snapshot("failure")
        _, raw = hierarchy()
        (OUT / "failure.xml").write_bytes(raw)
    except Exception:
        pass
    raise
finally:
    try:
        (OUT / "android-log.txt").write_bytes(adb("logcat", "-d", "-t", "1000"))
        shell("am", "force-stop", PKG)
    except Exception:
        pass
