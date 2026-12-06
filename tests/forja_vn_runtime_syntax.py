"""Check the Python init block before the expensive dual-Ren'Py build."""
from pathlib import Path
import textwrap
source=Path("runtime/forja_controls.rpy").read_text(encoding="utf-8")
block=source.split("init 999 python:\n",1)[1].split("\nscreen forja_edge_bridge():",1)[0]
compile(textwrap.dedent(block),"forja_controls.rpy","exec")
for anchor in ("_forja_extract_texts", "_forja_slot_revision", "_forja_slot_thumb", "config.say_menu_text_filter", "pygame.TEXTINPUT"):
    assert anchor in block,anchor
print("VN runtime Python init block syntax and integration anchors passed.")

import ast
tree=ast.parse(textwrap.dedent(block))
keys={}
for node in ast.walk(tree):
    if isinstance(node,ast.Call) and isinstance(node.func,ast.Attribute) and node.func.attr=="Event" and node.args and isinstance(node.args[0],ast.Attribute):
        keys[node.args[0].attr]={k.arg:k.value for k in node.keywords}
for name in ("KEYDOWN","KEYUP"):
    assert {"key","unicode","mod","repeat","scancode"} <= keys[name].keys(),name
    assert isinstance(keys[name]["repeat"],ast.Constant) and keys[name]["repeat"].value is False
print("Synthetic key event field regression checks passed.")
