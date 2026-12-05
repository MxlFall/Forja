#!/usr/bin/env python3
"""Locate real Android controls by accessibility descriptions, not fixed screen pixels."""
import pathlib
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

label=sys.argv[1]
dest=pathlib.Path(sys.argv[2])
subprocess.run(["adb","shell","uiautomator","dump","/sdcard/forja-ui.xml"],check=True)
content=subprocess.check_output(["adb","shell","cat","/sdcard/forja-ui.xml"])
dest.write_bytes(content)
tree=ET.fromstring(content)
matches=[n for n in tree.iter("node") if n.get("content-desc")==label or n.get("text")==label]
if len(matches)!=1:raise RuntimeError("Expected one visible control: "+label)
coords=[int(n) for n in re.findall(r"\d+",matches[0].get("bounds",""))]
if len(coords)!=4:raise RuntimeError("Invalid UI bounds")
x=(coords[0]+coords[2])//2
y=(coords[1]+coords[3])//2
# Hold long enough for RGSS's frame-based input polling.
subprocess.run(["adb","shell","input","swipe",str(x),str(y),str(x),str(y),"300"],check=True)
