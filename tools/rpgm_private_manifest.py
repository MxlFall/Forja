#!/usr/bin/env python3
"""Check the compiled binary manifest's RGSS entry, not source XML alone."""
import pathlib
import re
import sys
text=pathlib.Path(sys.argv[1]).read_text()
blocks=re.split(r"(?m)^\s*E: activity(?:\s|\().*$",text)
rgss=[b for b in blocks[1:] if re.search(r'android:name[^\n]*"com\.hatkid\.mkxpz\.MainActivity"',b)]
if len(rgss)!=1:
    raise SystemExit("Missing or duplicate RGSS activity")
# aapt renders boolean false as 0x0, true as 0xffffffff.
if not re.search(r'android:exported[^\n]*\(type 0x12\)0x0(?:\s|$)',rgss[0]):
    raise SystemExit("RGSS activity is not explicitly private")
if not re.search(r'android:process[^\n]*":rgss"',rgss[0]):
    raise SystemExit("RGSS process isolation missing")
if re.search(r'android:debuggable[^\n]*\(type 0x12\)0xffffffff',text):
    raise SystemExit("Debuggable candidate")
if re.search(r'Forja(?:Direct)?SmokeActivity',text):
    raise SystemExit("Fixture activity present")
print("Private RGSS activity, isolated process and no debug/test entries verified.")
