# Forja runtime controls. Installed in Ren'Py's private common directory.
init 999 python:
    import os as _forja_os
    if _forja_os.environ.get("FORJA_GAME_DIR"):
        if "forja_runtime_controls" not in config.overlay_screens:
            config.overlay_screens.append("forja_runtime_controls")
        import json as _forja_json
        _forja_cfg = _forja_json.loads(_forja_os.environ.get("FORJA_CONFIG", "{}"))
        _forja_fps = _forja_cfg.get("fps", 0)
        _forja_cache = _forja_cfg.get("cache", 0)
        _forja_predict = _forja_cfg.get("predict", -1)
        renpy.game.preferences.gl_framerate = _forja_fps if _forja_fps in (15, 20, 30, 60) else None
        if _forja_cache in (64, 128, 160, 256):
            config.image_cache_size = None
            config.image_cache_size_mb = _forja_cache
        if _forja_predict in (0, 2, 8, 16, 32):
            config.predict_statements = _forja_predict
            if _forja_predict <= 2:
                config.predict_screens = False

screen forja_runtime_controls():
    zorder 90
    default expanded = False
    default gamepad = _forja_cfg.get("gamepad", False)
    $ unit = max(20, int(config.screen_height * 0.038))
    $ pad = max(6, int(unit * 0.4))

    if not expanded:
        textbutton "F":
            align (0.985, 0.035)
            padding (pad, pad)
            background Solid("#242424CC")
            hover_background Solid("#51452FE8")
            text_color "#D7B66D"
            text_size unit
            action SetScreenVariable("expanded", True)
    else:
        frame:
            align (0.985, 0.035)
            background Solid("#202020EF")
            padding (pad, pad)
            vbox:
                spacing pad
                hbox:
                    spacing unit
                    text "FORJA" color "#D7B66D" size unit
                    textbutton "−":
                        text_size unit
                        text_color "#D7B66D"
                        action SetScreenVariable("expanded", False)
                textbutton ("Ocultar gamepad" if gamepad else "Mostrar gamepad"):
                    text_size unit
                    text_color "#D7B66D"
                    action [SetScreenVariable("gamepad", not gamepad), SetScreenVariable("expanded", False)]
                text "Salvar / carregar" size unit color "#F0E8D8"
                for slot in range(1, 6):
                    hbox:
                        spacing pad
                        text (" %02d " % slot) color "#F0E8D8" size unit yalign 0.5
                        textbutton "Salvar":
                            text_size unit
                            text_color "#D7B66D"
                            text_insensitive_color "#777777"
                            background Solid("#3A3429")
                            action FileSave("forja-%d" % slot, slot=True, confirm=True)
                        textbutton "Carregar":
                            text_size unit
                            text_color "#D7B66D"
                            text_insensitive_color "#777777"
                            background Solid("#3A3429")
                            action FileLoad("forja-%d" % slot, slot=True, confirm=True)
                textbutton "Sair do jogo":
                    text_size unit
                    text_color "#F0E8D8"
                    background Solid("#594038")
                    action Quit(confirm=True)

    if gamepad:
        frame:
            align (0.025, 0.79)
            background Solid("#20202099")
            padding (pad, pad)
            grid 3 3:
                spacing pad
                null
                textbutton "↑":
                    text_size unit
                    action QueueEvent(["focus_up", "bar_up", "viewport_uparrow"])
                null
                textbutton "←":
                    text_size unit
                    action QueueEvent(["focus_left", "bar_left", "viewport_leftarrow"])
                textbutton "OK":
                    text_size unit
                    action QueueEvent(["dismiss", "button_select"])
                textbutton "→":
                    text_size unit
                    action QueueEvent(["focus_right", "bar_right", "viewport_rightarrow"])
                null
                textbutton "↓":
                    text_size unit
                    action QueueEvent(["focus_down", "bar_down", "viewport_downarrow"])
                null
        frame:
            align (0.975, 0.79)
            background Solid("#20202099")
            padding (pad, pad)
            vbox:
                spacing pad
                textbutton "Avançar":
                    text_size unit
                    action QueueEvent("dismiss")
                textbutton "Voltar":
                    text_size unit
                    action QueueEvent("rollback")
                textbutton "Menu":
                    text_size unit
                    action QueueEvent("game_menu")
                textbutton "Ocultar":
                    text_size unit
                    action SetScreenVariable("gamepad", False)
