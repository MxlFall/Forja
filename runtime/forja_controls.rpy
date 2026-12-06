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
        if _forja_fps in (15, 20, 30, 60):
            renpy.game.preferences.gl_framerate = _forja_fps
        if _forja_cache in (64, 128, 160, 256):
            config.image_cache_size = None
            config.image_cache_size_mb = _forja_cache
        if _forja_predict in (0, 2, 8, 16, 32):
            config.predict_statements = _forja_predict
            if _forja_predict <= 2:
                config.predict_screens = False

        # Log only the first interaction, not each dialogue or frame.
        # Keep this state outside the saved game; no gameplay or save changes.
        def _forja_first_interaction(_done=[False]):
            if _done[0]:
                return
            _done[0] = True
            try:
                import time
                folder = _forja_os.environ.get("FORJA_LOG_DIR")
                if not folder:
                    return
                started = float(_forja_os.environ.get("FORJA_LAUNCH_EPOCH", "") or 0)
                elapsed = max(0, int((time.time() - started) * 1000)) if started else -1
                rss = "indisponivel"
                try:
                    with open("/proc/self/status", "r") as status:
                        for line in status:
                            if line.startswith("VmRSS:"):
                                rss = line.split(":", 1)[1].strip()
                                break
                except (IOError, OSError):
                    pass
                with open(_forja_os.path.join(folder, "startup.txt"), "a") as report:
                    report.write("FORJA_READY: motor=%s; primeira_interacao_ms=%s; RSS=%s\n" % (renpy.version_only, elapsed, rss))
                renpy.display.presplash.forja_progress("First interaction")
            except Exception:
                pass
        config.interact_callbacks.append(_forja_first_interaction)

        _forja_images = {}
        _forja_root = _forja_os.environ.get("FORJA_BUTTON_DIR", "")
        _forja_files = {
            "up":"cursores_1/cima.png", "down":"cursores_1/baixo.png",
            "left":"cursores_1/esquerda.png", "right":"cursores_1/direita.png",
            "ok":"03_acao/ok.png", "capture":"02_funcoes/captura_de_tela.png",
            "advance":"02_funcoes/avancar.png", "back":"02_funcoes/voltar.png",
            "menu":"02_funcoes/menu.png", "hide":"02_funcoes/ocultar.png",
            "show":"02_funcoes/mostrar.png", "forja":"11_forja/forja.png"
        }
        if _forja_root and not _forja_os.environ.get("FORJA_UI_DIR"):
            for _forja_key, _forja_rel in _forja_files.items():
                try:
                    with open(_forja_os.path.join(_forja_root, _forja_rel), "rb") as _forja_in:
                        _forja_images[_forja_key] = im.Data(_forja_in.read(), "forja-" + _forja_key + ".png")
                except (IOError, OSError, ValueError):
                    pass

        def _forja_capture():
            import datetime
            import uuid
            folder = _forja_os.environ.get("FORJA_CAPTURE_DIR")
            if not folder:
                renpy.notify("Autorize o armazenamento para capturar a tela.")
                return
            try:
                name = datetime.datetime.now().strftime("%Y%m%d-%H%M%S") + "-" + uuid.uuid4().hex[:8] + ".png"
                path = _forja_os.path.join(folder, name)
                if renpy.screenshot(path) and _forja_os.path.isfile(path) and _forja_os.path.getsize(path) > 0:
                    renpy.notify("Captura salva em .Forja/Capturas de Tela")
                else:
                    renpy.notify("Não foi possível salvar a captura.")
            except Exception:
                renpy.notify("Falha ao salvar a captura.")

        def _forja_read_config(scope):
            env = "FORJA_GENERAL_PATH" if scope == "general" else "FORJA_GAME_CONFIG_PATH"
            path = _forja_os.environ.get(env, "")
            fallback = _forja_json.loads(_forja_os.environ.get("FORJA_GENERAL_CONFIG", "{}"))
            try:
                with open(path, "r", encoding="utf-8") as stream:
                    fallback.update(_forja_json.load(stream))
            except (IOError, OSError, ValueError, TypeError):
                pass
            return fallback

        def _forja_save_config(scope, draft):
            env = "FORJA_GENERAL_PATH" if scope == "general" else "FORJA_GAME_CONFIG_PATH"
            path = _forja_os.environ.get(env, "")
            if not path:
                renpy.notify("Configuração indisponível nesta sessão.")
                return
            try:
                temp = path + ".forja-tmp"
                with open(temp, "w", encoding="utf-8") as stream:
                    _forja_json.dump(dict(draft), stream, ensure_ascii=False)
                _forja_os.replace(temp, path)
                renpy.hide_screen("forja_runtime_settings")
                renpy.notify("Configuração salva. Aplicada na próxima execução.")
            except (IOError, OSError, ValueError, TypeError):
                renpy.notify("Falha ao gravar a configuração.")


        # Android overlay occupies the physical window, not the game's virtual canvas.
        _forja_bridge = _forja_os.environ.get("FORJA_UI_DIR", "")
        if _forja_bridge:
            config.always_shown_screens.append("forja_edge_bridge")
            config.overlay_screens.remove("forja_runtime_controls")

        # Text-only offline patches, loaded once per game. No network or
        # executable translation files. The original dialogue remains intact.
        import io as _forja_text_io
        import hashlib as _forja_hash
        _forja_translation_dir = _forja_os.environ.get("FORJA_TRANSLATION_DIR", "")
        _forja_translation_map = {}
        _forja_translation_enabled = bool(_forja_translation_dir and _forja_os.path.isfile(_forja_os.path.join(_forja_translation_dir, "enabled")))
        if _forja_translation_enabled:
            try:
                _forja_patch = _forja_os.path.join(_forja_translation_dir, "patch.json")
                if _forja_os.path.getsize(_forja_patch) <= 32 * 1024 * 1024:
                    with _forja_text_io.open(_forja_patch, "r", encoding="utf-8") as _forja_stream:
                        _forja_translation_map = _forja_json.load(_forja_stream)
                    if not isinstance(_forja_translation_map, dict):
                        _forja_translation_map = {}
            except Exception:
                _forja_translation_map = {}
        _forja_common_pt = {
            u"Start":u"Iniciar", u"New Game":u"Novo jogo", u"Continue":u"Continuar",
            u"Load":u"Carregar", u"Save":u"Salvar", u"Preferences":u"Configurações",
            u"Settings":u"Configurações", u"History":u"Histórico", u"Skip":u"Pular",
            u"Auto":u"Automático", u"Back":u"Voltar", u"Return":u"Retornar",
            u"Quit":u"Sair", u"Main Menu":u"Menu principal", u"About":u"Sobre",
            u"Help":u"Ajuda", u"Yes":u"Sim", u"No":u"Não", u"Cancel":u"Cancelar",
            u"Are you sure?":u"Tem certeza?", u"Empty Slot":u"Slot vazio",
            u"Music Volume":u"Volume da música", u"Sound Volume":u"Volume dos efeitos",
            u"Voice Volume":u"Volume das vozes", u"Text Speed":u"Velocidade do texto"
        }
        _forja_previous_say = config.say_menu_text_filter
        _forja_previous_replace = config.replace_text
        def _forja_translate_say(text):
            result = _forja_translation_map.get(text, text)
            if _forja_previous_say is not None:
                return _forja_previous_say(result)
            return result
        def _forja_translate_common(text):
            if _forja_previous_replace is not None:
                text = _forja_previous_replace(text)
            return _forja_common_pt.get(text, text)
        if _forja_translation_enabled:
            config.say_menu_text_filter = _forja_translate_say
            config.replace_text = _forja_translate_common

        def _forja_extract_texts():
            if not _forja_translation_dir:
                renpy.notify("Tradução indisponível nesta sessão.")
                return
            try:
                # The loaded Ren'Py AST already contains the actual parsed
                # dialogue/menu strings, including compatible compiled scripts.
                # No external decompiler, pickle parser, or source execution.
                import renpy.ast as ast
                entries = {}
                size = 0
                nodes = renpy.game.script.namemap.values()
                for node in nodes:
                    filename = (getattr(node, "filename", "") or "").replace("\\", "/")
                    if "/renpy/common/" in filename or filename.startswith("common/") or "/tl/" in ("/" + filename) or filename.startswith("renpy/common/"):
                        continue
                    if isinstance(node, ast.Say):
                        texts = [node.what]
                    elif isinstance(node, ast.Menu):
                        texts = [item[0] for item in node.items if item and item[0]]
                    else:
                        continue
                    for text in texts:
                        if not text or not text.strip() or len(text) > 65536:
                            continue
                        raw = text.encode("utf-8")
                        ident = _forja_hash.sha256(raw).hexdigest()
                        if ident in entries:
                            continue
                        size += len(raw) + 100
                        if len(entries) >= 100000 or size > 24 * 1024 * 1024:
                            renpy.notify("Catálogo grande demais; extração interrompida sem substituir o anterior.")
                            return
                        entries[ident] = text
                if not entries:
                    renpy.notify("Nenhum texto compatível encontrado.")
                    return
                result = {"entries":[{"id":k,"source":entries[k]} for k in sorted(entries)]}
                path = _forja_os.path.join(_forja_translation_dir, "catalog.json")
                data = _forja_json.dumps(result, ensure_ascii=True)
                if len(data) > 32 * 1024 * 1024:
                    renpy.notify("Catálogo grande demais; extração interrompida.")
                    return
                with _forja_text_io.open(path+".tmp", "w", encoding="utf-8") as stream:
                    if isinstance(data, bytes):
                        data = data.decode("utf-8")
                    stream.write(data)
                _forja_os.rename(path+".tmp", path)
                renpy.notify("%d textos extraídos. Exporte o ZIP na biblioteca." % len(entries))
            except Exception:
                renpy.notify("Falha ao extrair os textos desta VN.")

        # Slot labels are independent metadata in the current engine's saves.
        # Thumbnails come from the actual save ZIP, not the Android overlay.
        import base64 as _forja_b64
        import zipfile as _forja_zip
        def _forja_slot_path(name):
            return _forja_os.path.join(_forja_os.environ.get("FORJA_SLOT_DIR") or _forja_os.environ["FORJA_SAVE_DIR"], name + renpy.savegame_suffix)
        def _forja_slot_revision(name):
            try:
                info = _forja_os.stat(_forja_slot_path(name))
                return "%s-%s" % (repr(info.st_mtime), info.st_size)
            except (IOError, OSError):
                stamp = renpy.slot_mtime(name)
                return "-" if stamp is None else repr(stamp)
        def _forja_slot_occupied(name):
            return _forja_slot_revision(name) != "-"
        _forja_refresh_slots = [0]
        _forja_interface_hidden = [False]
        def _forja_slot_labels():
            try:
                path = _forja_os.path.join(_forja_os.environ["FORJA_SAVE_DIR"], "forja-slot-labels.json")
                if _forja_os.path.getsize(path) <= 16384:
                    with _forja_text_io.open(path, "r", encoding="utf-8") as stream:
                        result = _forja_json.load(stream)
                    return result if isinstance(result, dict) else {}
            except Exception:
                pass
            return {}
        def _forja_set_slot_label(name, label):
            labels = _forja_slot_labels()
            if label:
                labels[name] = label[:48]
            else:
                labels.pop(name, None)
            path = _forja_os.path.join(_forja_os.environ["FORJA_SAVE_DIR"], "forja-slot-labels.json")
            data = _forja_json.dumps(labels, ensure_ascii=True)
            with _forja_text_io.open(path+".tmp", "w", encoding="utf-8") as stream:
                stream.write(data.decode("utf-8") if isinstance(data, bytes) else data)
            _forja_os.rename(path+".tmp", path)
        def _forja_slot_thumb(name, number):
            target = _forja_os.path.join(_forja_bridge, "slot-%d.png" % number)
            try:
                if _forja_os.path.isfile(target):
                    _forja_os.unlink(target)
                source = _forja_slot_path(name)
                with _forja_zip.ZipFile(source, "r") as archive:
                    info = archive.getinfo("screenshot.png")
                    if info.file_size > 1024 * 1024:
                        return False
                    with archive.open(info) as image:
                        data = image.read(1024 * 1024 + 1)
                if len(data) > 1024 * 1024 or not data.startswith(b"\x89PNG\r\n\x1a\n"):
                    return False
                with open(target+".tmp", "wb") as stream:
                    stream.write(data)
                _forja_os.rename(target+".tmp", target)
                return True
            except Exception:
                return False
        def _forja_slot_time(name):
            try:
                import datetime
                return datetime.datetime.fromtimestamp(_forja_os.stat(_forja_slot_path(name)).st_mtime).strftime("%d/%m/%Y %H:%M")
            except (IOError, OSError):
                return FileTime(name, format="%d/%m/%Y %H:%M", empty="", slot=True)
        def _forja_write_state(thumbnails=False):
            if not _forja_bridge:
                return
            try:
                slots = []
                labels = _forja_slot_labels()
                for slot in range(1, 6):
                    name = "forja-%d" % slot
                    occupied = _forja_slot_occupied(name)
                    label = labels.get(name, u"") if occupied else u""
                    thumb = occupied and thumbnails and _forja_slot_thumb(name, slot)
                    slots.append({"occupied":occupied, "name":label[:48], "revision":_forja_slot_revision(name),
                        "thumb":bool(thumb), "time":_forja_slot_time(name) if occupied else ""})
                path = _forja_os.path.join(_forja_bridge, "state.json")
                gamepath = _forja_os.environ.get("FORJA_GAME_CONFIG_PATH", "")
                data = {"width":config.screen_width, "height":config.screen_height, "version":renpy.version_only,
                        "gameConfig":bool(gamepath), "hasConfig":_forja_os.path.isfile(gamepath), "slots":slots, "interfaceHidden":_forja_interface_hidden[0]}
                with open(path+".tmp", "w") as stream:
                    _forja_json.dump(data, stream, ensure_ascii=True)
                _forja_os.rename(path+".tmp", path)
            except Exception:
                pass

        def _forja_poll_bridge(_initialized=[False]):
            if not _forja_bridge:
                return
            if not _initialized[0]:
                _forja_write_state()
                _initialized[0] = True
            try:
                names = sorted(n for n in _forja_os.listdir(_forja_bridge) if n.endswith(".cmd"))
                if not names:
                    if _forja_refresh_slots[0] > 0:
                        _forja_refresh_slots[0] -= 1
                        _forja_write_state(True)
                    return
                path = _forja_os.path.join(_forja_bridge, names[0])
                with open(path, "r") as stream:
                    command = stream.read(512).strip()
                _forja_os.unlink(path)
                events = {"up":["focus_up","bar_up","viewport_uparrow"], "down":["focus_down","bar_down","viewport_downarrow"],
                          "left":["focus_left","bar_left","viewport_leftarrow"], "right":["focus_right","bar_right","viewport_rightarrow"],
                          "ok":["dismiss","button_select"], "back":"rollback", "menu":"game_menu"}
                if command in events:
                    return QueueEvent(events[command])()
                if command == "advance":
                    return Skip()()
                if command == "hide_interface":
                    _forja_interface_hidden[0] = True
                    _forja_write_state(True)
                    try:
                        HideInterface()()
                    finally:
                        _forja_interface_hidden[0] = False
                        _forja_write_state(True)
                    return
                if command == "capture":
                    return _forja_capture()
                if command == "extract_texts":
                    return _forja_extract_texts()
                if command == "slots":
                    _forja_write_state(True)
                elif command == "config_general":
                    return Show("forja_runtime_settings", scope="general")()
                elif command == "config_game" and _forja_os.environ.get("FORJA_GAME_CONFIG_PATH"):
                    return Show("forja_runtime_settings", scope="game")()
                elif command == "quit":
                    return Quit(confirm=True)()
                elif command.startswith("text:"):
                    import pygame_sdl2 as pygame
                    text = _forja_b64.b64decode(command[5:]).decode("utf-8")
                    if len(text) != 1:
                        return
                    if text in (u"\b", u"\n"):
                        key = pygame.K_BACKSPACE if text == u"\b" else pygame.K_RETURN
                        pygame.event.post(pygame.event.Event(pygame.KEYDOWN, key=key, unicode=text, mod=0, repeat=False, scancode=0))
                        pygame.event.post(pygame.event.Event(pygame.KEYUP, key=key, unicode=text, mod=0, repeat=False, scancode=0))
                    else:
                        pygame.event.post(pygame.event.Event(pygame.TEXTINPUT, text=text))
                elif command.startswith(("save:", "load:", "delete:", "rename:")):
                    parts = command.split(":", 3)
                    if len(parts) < 3 or parts[1] not in ("1","2","3","4","5"):
                        return
                    action, number, revision = parts[:3]
                    name = "forja-" + number
                    if revision != _forja_slot_revision(name):
                        _forja_write_state(True)
                        renpy.notify("O slot mudou. Abra o menu e confirme novamente.")
                        return
                    occupied = _forja_slot_occupied(name)
                    if action == "save":
                        _forja_refresh_slots[0] = 4
                        FileSave(name, slot=True, confirm=False)()
                        _forja_write_state(True)
                        return
                    if not occupied:
                        return
                    if action == "load":
                        return FileLoad(name, slot=True, confirm=False)()
                    if action == "delete":
                        FileDelete(name, slot=True, confirm=False)()
                        if not _forja_slot_occupied(name):
                            _forja_set_slot_label(name, u"")
                        _forja_write_state(True)
                    elif action == "rename" and len(parts) == 4:
                        label = _forja_b64.b64decode(parts[3]).decode("utf-8")
                        if len(label) <= 48:
                            _forja_set_slot_label(name, label)
                            _forja_write_state(True)
            except Exception:
                try:
                    renpy.notify("Comando Forja indisponível.")
                except Exception:
                    pass

screen forja_edge_bridge():
    zorder 95
    timer 0.20 repeat True action Function(_forja_poll_bridge, _update_screens=False)

screen forja_image_button(key_name, label, cmd, bw, bh, font_size):
    if key_name in _forja_images:
        imagebutton:
            idle Transform(_forja_images[key_name], fit="contain", xysize=(bw, bh), alpha=0.83)
            hover Transform(_forja_images[key_name], fit="contain", xysize=(bw, bh))
            action cmd
            keyboard_focus False
            alt label
    else:
        textbutton label:
            xysize (bw, bh)
            text_size font_size
            text_color "#D7B66D"
            background Solid("#242424CC")
            hover_background Solid("#51452FE8")
            action cmd
            keyboard_focus False

screen forja_runtime_controls():
    zorder 90
    default expanded = False
    default gamepad = _forja_cfg.get("gamepad", False)
    default slots_mode = ""
    default capturing = False
    $ sw = config.screen_width
    $ sh = config.screen_height
    $ unit = max(15, int(sh * 0.032))
    $ bw = max(42, int(sh * 0.12))
    $ bh = max(20, int(bw * 0.4375))
    $ arrow = max(34, int(sh * 0.075))
    $ margin = max(4, int(sh * 0.012))

    if capturing:
        timer 0.35 action [Function(_forja_capture), SetScreenVariable("capturing", False)]
    else:
        hbox:
            align (0.5, 0.012)
            spacing margin
            use forja_image_button("capture", "Captura de tela", [SetScreenVariable("expanded", False), SetScreenVariable("slots_mode", ""), SetScreenVariable("capturing", True)], bw, bh, unit)
            use forja_image_button("forja", "Forja", [SetScreenVariable("slots_mode", ""), SetScreenVariable("expanded", not expanded)], bw, bh, unit)

        if gamepad and not expanded:
            hbox:
                align (0.025, 0.91)
                spacing int(arrow * 0.8)
                grid 3 3:
                    spacing 1
                    null width arrow height arrow
                    use forja_image_button("up", "↑", QueueEvent(["focus_up", "bar_up", "viewport_uparrow"]), arrow, arrow, unit)
                    null width arrow height arrow
                    use forja_image_button("left", "←", QueueEvent(["focus_left", "bar_left", "viewport_leftarrow"]), arrow, arrow, unit)
                    null width arrow height arrow
                    use forja_image_button("right", "→", QueueEvent(["focus_right", "bar_right", "viewport_rightarrow"]), arrow, arrow, unit)
                    null width arrow height arrow
                    use forja_image_button("down", "↓", QueueEvent(["focus_down", "bar_down", "viewport_downarrow"]), arrow, arrow, unit)
                    null width arrow height arrow
                vbox:
                    yalign 0.5
                    use forja_image_button("ok", "OK", QueueEvent(["dismiss", "button_select"]), int(arrow * 1.15), int(arrow * 1.15), unit)
            vbox:
                align (0.985, 0.87)
                spacing margin
                use forja_image_button("advance", "Avançar", Skip(), bw, bh, unit)
                use forja_image_button("back", "Voltar", QueueEvent("rollback"), bw, bh, unit)
                use forja_image_button("menu", "Menu", QueueEvent("game_menu"), bw, bh, unit)
                use forja_image_button("hide", "Ocultar", SetScreenVariable("gamepad", False), bw, bh, unit)

        if expanded:
            frame:
                align (1.0, 0.5)
                xsize int(sw * 0.34)
                ysize int(sh * 0.86)
                background Solid("#202020F2")
                padding (margin*2, margin*2)
                viewport:
                    mousewheel True
                    draggable True
                    vbox:
                        spacing margin
                        hbox:
                            spacing unit
                            text "FORJA" color "#D7B66D" size int(unit*1.2)
                            textbutton "Fechar" text_size unit action [SetScreenVariable("slots_mode", ""), SetScreenVariable("expanded", False)]
                        if slots_mode:
                            text ("Salvar slot" if slots_mode == "save" else "Carregar slot") color "#D7B66D" size unit
                            for slot in range(1, 6):
                                $ slot_name = "forja-%d" % slot
                                $ occupied = FileLoadable(slot_name, slot=True)
                                $ stamp = FileTime(slot_name, format="%d/%m/%Y %H:%M", empty="Vazio", slot=True)
                                vbox:
                                    spacing 2
                                    if slots_mode == "save":
                                        textbutton ("Slot %02d — %s" % (slot, "Ocupado" if occupied else "Vazio")) text_size unit action FileSave(slot_name, slot=True, confirm=True)
                                    else:
                                        textbutton ("Slot %02d — %s" % (slot, "Ocupado" if occupied else "Vazio")) text_size unit sensitive occupied action FileLoad(slot_name, slot=True, confirm=True)
                                    if occupied:
                                        text stamp size int(unit*0.8) color "#C6C0B5"
                            textbutton "Voltar" text_size unit action SetScreenVariable("slots_mode", "")
                        else:
                            textbutton ("Ocultar controles" if gamepad else "Mostrar controles") text_size unit action [SetScreenVariable("gamepad", not gamepad), SetScreenVariable("expanded", False)]
                            textbutton "Salvar slot" text_size unit action SetScreenVariable("slots_mode", "save")
                            textbutton "Carregar slot" text_size unit action SetScreenVariable("slots_mode", "load")
                            textbutton ("Abrir configuração do jogo" if _forja_os.path.isfile(_forja_os.environ.get("FORJA_GAME_CONFIG_PATH", "")) else "Criar configuração do jogo"):
                                text_size unit
                                sensitive bool(_forja_os.environ.get("FORJA_GAME_CONFIG_PATH"))
                                action [SetScreenVariable("expanded", False), Show("forja_runtime_settings", scope="game")]
                            textbutton "Configurações gerais":
                                text_size unit
                                action [SetScreenVariable("expanded", False), Show("forja_runtime_settings", scope="general")]
                            text ("Ren’Py " + renpy.version_only) color "#C6C0B5" size int(unit*0.8)
                            textbutton "Sair do jogo" text_size unit action Quit(confirm=True)

screen forja_runtime_settings(scope):
    modal True
    zorder 110
    default draft = _forja_read_config(scope)
    $ unit = max(17, int(config.screen_height * 0.035))
    $ margin = max(7, int(unit * 0.45))
    frame:
        align (0.5, 0.5)
        xsize int(config.screen_width * 0.88)
        ysize int(config.screen_height * 0.9)
        background Solid("#202020FA")
        padding (margin*2, margin*2)
        vbox:
            spacing margin
            text ("Configuração do jogo" if scope == "game" else "Configurações gerais • Visual Novel") color "#D7B66D" size int(unit*1.15)
            text "Alterações aplicadas ao abrir o jogo novamente." color "#E8E3D8" size unit
            viewport:
                ysize int(config.screen_height * 0.60)
                draggable True
                mousewheel True
                vbox:
                    spacing margin
                    for title, key, values in [("Limite de FPS", "fps", [0,15,20,30,60]), ("Cache de imagens (MiB)", "cache", [0,64,128,160,256]), ("Pré-carregamento", "predict", [-1,0,2,8,16,32])]:
                        text title size unit color "#D7B66D"
                        hbox:
                            spacing margin
                            for value in values:
                                textbutton ("Padrão" if (key == "predict" and value == -1) or (key != "predict" and value == 0) else str(value)):
                                    text_size unit
                                    selected draft.get(key) == value
                                    action SetDict(draft, key, value)
                    for title, key in [("Economizar memória", "lowMemory"), ("Reduzir transições", "reduceTransitions"), ("Mostrar controles ao iniciar", "gamepad")]:
                        textbutton (title + (": Sim" if draft.get(key, False) else ": Não")):
                            text_size unit
                            action ToggleDict(draft, key, true_value=True, false_value=False)
            hbox:
                spacing margin*2
                textbutton "Salvar" text_size unit action Function(_forja_save_config, scope, draft)
                textbutton "Cancelar" text_size unit action Hide("forja_runtime_settings")
