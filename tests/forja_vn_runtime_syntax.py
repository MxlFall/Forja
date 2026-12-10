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

# Exercise the actual translation block against a synthetic patch, not user data.
import tempfile, os, json, types, sys, hashlib
fragment=source.split("        # Text-only patches",1)[1].split("        # Slot labels are independent metadata",1)[0]
fragment=textwrap.dedent("        # Text-only patches"+fragment)
with tempfile.TemporaryDirectory() as tmp:
    folder=Path(tmp)
    (folder/"enabled").write_text("pt-BR")
    (folder/"patch.json").write_text(json.dumps({"Hello [name]":"Olá [name]","Custom menu":"Menu próprio"}),encoding="utf-8")
    renpy=types.ModuleType("renpy")
    renpy.version_only="test"
    renpy.game=types.SimpleNamespace(post_init=[])
    renpy.translation=types.SimpleNamespace(translate_string=lambda text,*args,**kw:"native:"+text)
    renpy.translate_string=renpy.translation.translate_string
    config=types.SimpleNamespace(say_menu_text_filter=None,replace_text=None)
    class RevertableDict(dict): pass
    # Emulate the actual RenPy store, which shadows the Python built-in dict.
    assert not isinstance(json.loads("{}"),RevertableDict)
    env={"renpy":renpy,"config":config,"_forja_os":os,"_forja_json":json,"dict":RevertableDict}
    native_type_line=next(line.strip() for line in source.splitlines() if line.strip().startswith("_forja_json_dict_type ="))
    exec(native_type_line,env)
    previous=dict(os.environ)
    try:
        os.environ.update(FORJA_TRANSLATION_DIR=tmp,FORJA_LOG_DIR=tmp)
        os.environ.pop("FORJA_EXTRACT_ONLY",None)
        exec(compile(fragment,"translation-block","exec"),env)
        config.say_menu_text_filter=lambda text:text+"!"
        for callback in renpy.game.post_init:callback()
        assert config.say_menu_text_filter("Hello [name]")=="Olá [name]!"
        assert config.say_menu_text_filter("Other")=="Other!"
        assert config.replace_text("Custom menu")=="Menu próprio"
        assert config.replace_text("Start")=="Iniciar"
        assert renpy.translation.translate_string("Custom menu")=="Menu próprio"
        assert renpy.translation.translate_string("Custom menu",language="other")=="native:Custom menu"
        env["_forja_report_translation"](True)
        status=json.loads((folder/"translation-status.json").read_text())
        assert status["loaded"]==2 and status["say_hits"]==1 and status["say_misses"]==1 and status["error"]==""
        # Same native-dict regression affects persisted slot labels.
        slots=source.split("        def _forja_slot_labels():",1)[1].split("        def _forja_slot_thumb",1)[0]
        os.environ["FORJA_SAVE_DIR"]=tmp
        exec(compile(textwrap.dedent("        def _forja_slot_labels():"+slots),"slot-labels","exec"),env)
        (folder/"forja-slot-labels.json").write_text(json.dumps({"forja-1":"Antes"}),encoding="utf-8")
        assert env["_forja_slot_labels"]()=={"forja-1":"Antes"}
        env["_forja_set_slot_label"]("forja-2","Depois")
        assert env["_forja_slot_labels"]()=={"forja-1":"Antes","forja-2":"Depois"}
        ast_module=types.ModuleType("renpy.ast")
        ast_module.Say=type("Say",(),{})
        ast_module.Menu=type("Menu",(),{})
        say=ast_module.Say();say.filename="game/script.rpy";say.what="Hello [name]"
        menu=ast_module.Menu();menu.filename="game/script.rpy";menu.items=[("Custom menu",None,None)]
        ignore=ast_module.Say();ignore.filename="game/tl/other/script.rpy";ignore.what="Ignored"
        translator=types.SimpleNamespace(additional_strings={"game/screens.rpy":[(1,"Inventory")],"common/menu.rpy":[(1,"Ignored")]})
        renpy.game.script=types.SimpleNamespace(namemap={1:say,2:menu,3:ignore},translator=translator)
        renpy.ast=ast_module
        sys.modules["renpy"]=renpy;sys.modules["renpy.ast"]=ast_module
        assert env["_forja_build_catalog"]()==3
        rows=json.loads((folder/"catalog.json").read_text())["entries"]
        assert {row["source"] for row in rows}=={"Hello [name]","Custom menu","Inventory"}
        assert all(row["id"]==hashlib.sha256(row["source"].encode()).hexdigest() for row in rows)
        renpy.game.QuitException=type("QuitException",(Exception,),{})
        try:env["_forja_extract_only"]()
        except renpy.game.QuitException:pass
        else:raise AssertionError("Extraction-only must stop before gameplay")
        assert json.loads((folder/"extract-result.json").read_text())=={"ok":True,"count":3}
        # Invalid top-level JSON still fails closed and reports a precise reason.
        (folder/"patch.json").write_text("[]",encoding="utf-8")
        env["_forja_install_translation"]()
        status=json.loads((folder/"translation-status.json").read_text())
        assert status["loaded"]==0 and status["error"]=="invalid_patch"
    finally:
        os.environ.clear();os.environ.update(previous)
        sys.modules.pop("renpy.ast",None);sys.modules.pop("renpy",None)
print("VN translation application, late init filter, UI strings, diagnostic and extraction-only checks passed.")

# Ensure native and in-game Ren'Py settings expose the same supported preset values.
import re
java=Path("app/src/main/java/com/mxlfall/forja/RenPyConfig.java").read_text(encoding="utf-8")
java_table=java.split("int[][] PERFORMANCE = {",1)[1].split("};",1)[0]
java_values=[tuple(map(int,row.split(","))) for row in re.findall(r"\{([0-9, -]+)\}",java_table)]
py_node=next(n for n in ast.walk(tree) if isinstance(n,ast.Assign) and any(isinstance(a,ast.Name) and a.id=="_forja_performance" for a in n.targets))
py_presets=ast.literal_eval(py_node.value)
assert [name for name,values in py_presets]==["Lite","Baixo","Médio","Padrão","Avançado"]
assert [values for name,values in py_presets]==java_values
assert java_values==[(15,64,0),(20,64,2),(30,128,8),(0,0,-1),(60,256,32)]
for fps,cache,predict in java_values:
    assert fps in (0,15,20,30,60) and cache in (0,64,128,160,256) and predict in (-1,0,2,8,16,32)
print("RenPy performance presets are consistent across Java and runtime.")

# The quick slot must have its own save identifier, not reuse any numbered save.
name_node=next(n for n in ast.walk(tree) if isinstance(n,ast.FunctionDef) and n.name=="_forja_slot_name")
name_source=ast.Module(body=[name_node],type_ignores=[])
namespace={}
exec(compile(name_source,"slot-name","exec"),namespace)
assert [namespace["_forja_slot_name"](i) for i in range(1,8)]==["forja-1","forja-2","forja-3","forja-4","forja-5","forja-6","forja-quick"]
print("RenPy normal and independent quick slot identifiers verified.")

# Real sidecar helper: PNG uses the native save stem and is replaced atomically.
helpers=[n for n in ast.walk(tree) if isinstance(n,ast.FunctionDef) and n.name in ("_forja_slot_png","_forja_write_slot_png","_forja_remove_slot_png")]
with tempfile.TemporaryDirectory() as tmp:
    stem=Path(tmp)/"forja-quick-LT1"
    env={"_forja_os":os,"_forja_slot_path":lambda name:str(stem)+".save"}
    exec(compile(ast.Module(body=helpers,type_ignores=[]),"slot-png","exec"),env)
    path=env["_forja_slot_png"]("forja-quick")
    assert path==str(stem)+".png"
    env["_forja_write_slot_png"](path,b"test-png")
    assert Path(path).read_bytes()==b"test-png"
    env["_forja_write_slot_png"](path,b"new-png")
    assert Path(path).read_bytes()==b"new-png"
    env["_forja_remove_slot_png"]("forja-quick")
    assert not Path(path).exists()
print("RenPy persistent thumbnail stem, replacement and removal verified.")
