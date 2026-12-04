# Forja runtime controls. Installed in Ren'Py's private common directory.
init 999 python:
    import os as _forja_os
    if _forja_os.environ.get("FORJA_GAME_DIR"):
        if "forja_runtime_controls" not in config.overlay_screens:
            config.overlay_screens.append("forja_runtime_controls")
        if _forja_os.environ.get("FORJA_PROFILE") == "light":
            config.image_cache_size = None
            config.image_cache_size_mb = min(config.image_cache_size_mb or 160, 160)
            renpy.game.preferences.gl_framerate = 30
            renpy.game.preferences.gl_powersave = True
        elif _forja_os.environ.get("FORJA_PROFILE") == "balanced":
            renpy.game.preferences.gl_framerate = None

screen forja_runtime_controls():
    zorder 90
    default expanded = False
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
                            action FileSave(slot, page="forja", confirm=True)
                        textbutton "Carregar":
                            text_size unit
                            text_color "#D7B66D"
                            text_insensitive_color "#777777"
                            background Solid("#3A3429")
                            action FileLoad(slot, page="forja", confirm=True)
                textbutton "Sair do jogo":
                    text_size unit
                    text_color "#F0E8D8"
                    background Solid("#594038")
                    action Quit(confirm=True)
