#!/usr/bin/env python3
import json
import pathlib
import sys
import unittest
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "tools"))
from rpgm_source_audit import LOCK, submodule_inventory

class SubmoduleTests(unittest.TestCase):
    def setUp(self):
        self.lock = json.loads(LOCK.read_text())
        self.optional = self.lock["optional_uninitialized_submodules"]["SDL2_image"]
        self.required = self.lock["required_submodules"]["SDL2_ttf"]
    def status(self, links, state):
        return "".join(f"{state}{sha} {path}\n" for path,sha in links.items())
    def test_optional_not_checked_out(self):
        got = submodule_inventory("SDL2_image", self.status(self.optional, "-"), self.lock)
        self.assertEqual(len(got), 8)
        self.assertTrue(all(x["state"] == "optional_not_checked_out" for x in got.values()))
    def test_required_initialized(self):
        got = submodule_inventory("SDL2_ttf", self.status(self.required, " "), self.lock)
        self.assertEqual(len(got), 3)
        self.assertTrue(all(x["state"] == "initialized" for x in got.values()))
    def test_required_uninitialized(self):
        with self.assertRaises(ValueError):
            submodule_inventory("SDL2_ttf", self.status(self.required, "-"), self.lock)
    def test_required_missing(self):
        with self.assertRaises(ValueError):
            submodule_inventory("SDL2_ttf", "", self.lock)
    def test_unknown_uninitialized(self):
        with self.assertRaises(ValueError):
            submodule_inventory("SDL2_image", "-" + "0"*40 + " external/unknown\n", self.lock)
    def test_changed_optional(self):
        path = next(iter(self.optional))
        with self.assertRaises(ValueError):
            submodule_inventory("SDL2_image", "-" + "0"*40 + " " + path + "\n", self.lock)
    def test_conflict_and_mismatch(self):
        for state in ("+", "U"):
            with self.assertRaises(ValueError):
                submodule_inventory("SDL2_image", self.status(self.optional, state), self.lock)
    def test_git_describe(self):
        rows = "".join(f" {sha} {path} (tag-v1)\n" for path,sha in self.required.items())
        self.assertEqual(len(submodule_inventory("SDL2_ttf", rows, self.lock)), 3)
    def test_unknown_initialized(self):
        with self.assertRaises(ValueError):
            submodule_inventory("other", " " + "1"*40 + " child\n", self.lock)
    def test_openssl_optional(self):
        links = self.lock["optional_uninitialized_submodules"]["openssl"]
        got = submodule_inventory("openssl", self.status(links, "-"), self.lock)
        self.assertEqual(len(got), 11)
        self.assertTrue(all(x["state"] == "optional_not_checked_out" for x in got.values()))
    def test_optional_missing(self):
        with self.assertRaises(ValueError):
            submodule_inventory("openssl", "", self.lock)
    def test_nested_required_missing(self):
        links = {k:v for k,v in self.required.items() if "/subprojects/" not in k}
        with self.assertRaises(ValueError):
            submodule_inventory("SDL2_ttf", self.status(links, " "), self.lock)
    def test_required_changed(self):
        links = dict(self.required)
        links[next(iter(links))] = "0"*40
        with self.assertRaises(ValueError):
            submodule_inventory("SDL2_ttf", self.status(links, " "), self.lock)

if __name__ == "__main__":
    unittest.main(verbosity=2)
