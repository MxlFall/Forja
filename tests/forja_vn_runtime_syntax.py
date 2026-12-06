"""Check the Python init block before the expensive dual-Ren'Py build."""
from pathlib import Path
import textwrap
source=Path("runtime/forja_controls.rpy").read_text(encoding="utf-8")
block=source.split("init 999 python:\n",1)[1].split("\nscreen forja_edge_bridge():",1)[0]
compile(textwrap.dedent(block),"forja_controls.rpy","exec")
for anchor in ("_forja_extract_texts", "_forja_slot_revision", "_forja_slot_thumb", "config.say_menu_text_filter", "pygame.TEXTINPUT"):
    assert anchor in block,anchor
print("VN runtime Python init block syntax and integration anchors passed.")
