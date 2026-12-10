#!/usr/bin/env python3
"""Host test of actual private installer, before expensive native compilation."""
import os
import pathlib
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from unittest.mock import patch
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/"tools"))
import rpgm_integrated_lab as lab

NS="{http://schemas.android.com/apk/res/android}"

class PrivateInstallTest(unittest.TestCase):
    def test_private_mode(self):
        with tempfile.TemporaryDirectory() as d:
            root=pathlib.Path(d)
            project=root/"project"
            app=project/"app/src/main"
            (app/"assets").mkdir(parents=True)
            (project/"app/build.gradle").write_text("android {}")
            (app/"AndroidManifest.xml").write_text(
                '<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:debuggable="true"/></manifest>')
            payload=root/"payload"
            java=payload/"java/com/hatkid/mkxpz"
            java.mkdir(parents=True)
            (java/"MainActivity.java").write_text("laboratory bridge")
            sdl=payload/"java/com/forja/rgss/sdl/SDLActivity.java"
            sdl.parent.mkdir(parents=True)
            sdl.write_text("    public static boolean isScreenKeyboardShown()\n        InputMethodManager imm = (InputMethodManager) SDL.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);\n        return imm.isAcceptingText();\n            imm.showSoftInput(mTextEdit, 0);\n\n            mScreenKeyboardShown = true;\n                    mScreenKeyboardShown = false;\n\n                    mSurface.requestFocus();\n")
            (java/"ForjaSmokeActivity.java").write_text("test only")
            (payload/"assets/forja-rpg-buttons").mkdir(parents=True)
            (payload/"assets/forja-smoke").mkdir()
            (payload/"assets/forja-smoke/fixture").write_text("test only")
            (payload/"assets/forja-rpg-save-router.rb").write_text("# test")
            (payload/"LICENSE.mkxp-z").write_text("test notice")
            source=root/"sources"
            (source/"notices").mkdir(parents=True)
            (source/"notices/COPYING").write_text("test notice")
            with patch.dict(os.environ,{"FORJA_RGSS_PRIVATE_CANDIDATE":"1",
                       "FORJA_RGSS_LAB_DIR":str(payload),"FORJA_RGSS_SOURCE_DIR":str(source)}):
                lab.install(project,app)
            application=ET.parse(app/"AndroidManifest.xml").getroot().find("application")
            self.assertNotIn(NS+"debuggable",application.attrib)
            self.assertIn("release { debuggable false }",(project/"app/build.gradle").read_text())
            activities=application.findall("activity")
            self.assertEqual(len(activities),1)
            self.assertEqual(activities[0].get(NS+"name"),"com.hatkid.mkxpz.MainActivity")
            self.assertEqual(activities[0].get(NS+"exported"),"false")
            self.assertEqual(activities[0].get(NS+"process"),":rgss")
            self.assertFalse((app/"assets/forja-smoke").exists())
            self.assertFalse((app/"java/com/hatkid/mkxpz/ForjaSmokeActivity.java").exists())
            self.assertFalse((app/"java/com/hatkid/mkxpz/ForjaDirectSmokeActivity.java").exists())
            self.assertEqual((app/"java/com/hatkid/mkxpz/MainActivity.java").read_bytes(),
                             (lab.ROOT/"runtime/rpgm/ForjaPrivateActivity.java").read_bytes())
            patched=(app/"java/com/forja/rgss/sdl/SDLActivity.java").read_text()
            self.assertIn("forjaSendText",patched)
            self.assertIn("forjaTextInputChanged(true)",patched)
            self.assertIn("forjaTextInputChanged(false)",patched)
            self.assertIn("else imm.showSoftInput(mTextEdit, 0)",patched)
            with self.assertRaises(RuntimeError):lab.patch_rgss_keyboard(patched)
            self.assertTrue((app/"assets/forja-rgss-notices/COPYING").is_file())
            self.assertTrue((app/"assets/forja-rgss-source-lock.json").is_file())

if __name__=="__main__":
    unittest.main(verbosity=2)
