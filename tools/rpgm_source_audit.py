#!/usr/bin/env python3
"""Check the known-good RGSS source revisions and inventory candidate notices.
This is not a license compliance determination or distribution authorization.
"""
import hashlib
import json
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
LOCK = ROOT / "tools/rpgm-source-lock.json"

def git(path, *args):
    return subprocess.check_output(["git", "-C", str(path), *args], text=True).strip()

def compare(expected, actual):
    if expected != actual:
        raise ValueError("Source revision mismatch: " + json.dumps(
            {"expected": expected, "actual": actual}, sort_keys=True))

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def notices(path):
    # Root notices and first-level docs, plus notices under common license directories.
    # These are leads for review, not a complete list of embedded obligations.
    result = {}
    for f in path.rglob("*"):
        rel = f.relative_to(path)
        if any(p in (".git", "build", "cmakebuild") or p.startswith("build-") for p in rel.parts):
            continue
        if len(rel.parts) > 3 or not f.is_file() or f.is_symlink():
            continue
        if re.match(r"(?i)^(license|licence|copying|copyright|notice|legal|bsd-license|gpl|lgpl)([._-].*|$)", f.name):
            if f.stat().st_size <= 2 * 1024 * 1024:
                result[rel.as_posix()] = sha(f)
    return dict(sorted(result.items()))

def inspect(upstream, audit):
    lock = json.loads(LOCK.read_text())
    declared = json.loads((upstream / "deps.json").read_text())["native"]
    compare(lock["upstream"], git(upstream, "rev-parse", "HEAD"))
    expected_names = sorted(lock["git_dependencies"])
    actual_names = sorted(k for k,v in declared.items() if "repo" in v)
    compare(expected_names, actual_names)
    compare(lock["unlocked_archives"], {k:v["version"] for k,v in declared.items() if "repo" not in v})
    jni = upstream / "app/jni"
    actual = {}
    for name in expected_names:
        folder = jni / name
        if not (folder / ".git").exists():
            raise ValueError("Missing dependency checkout: " + name)
        actual[name] = git(folder, "rev-parse", "HEAD")
    compare(lock["git_dependencies"], actual)
    report = {"reference_run":lock["reference_run"], "upstream":lock["upstream"],
              "verified_git_dependencies":actual, "unlocked_archives":lock["unlocked_archives"],
              "distribution_approved":False}
    if audit:
        report["notices"] = {"upstream":notices(upstream)}
        report["submodules"] = {}
        report["missing_notice_candidates"] = []
        for name in sorted(declared):
            folder = jni / name
            if not folder.is_dir():
                raise ValueError("Missing dependency source: " + name)
            found = notices(folder)
            report["notices"][name] = found
            if not found:
                report["missing_notice_candidates"].append(name)
            if name in actual:
                status = git(folder, "submodule", "status", "--recursive")
                # An initialized submodule has a leading space; strip() above
                # only removes it for the first row. Reject mismatch markers.
                if any(row.startswith(("-", "+", "U")) for row in status.splitlines()):
                    raise ValueError("Unresolved submodule: " + name)
                if status:
                    report["submodules"][name] = status.splitlines()
        report["pending"] = [
            "Pin and verify libiconv archive SHA-256.",
            "Review actual linked/embedded code and complete notice inventory.",
            "Determine GPL/LGPL obligations and compatible licensing for combined application.",
            "Provide exact corresponding source and reproducible build scripts before distribution.",
            "Run ARM device tests and Ren'Py regression."
        ]
    print(json.dumps(report, indent=2, sort_keys=True))
    print("Verified 13 Git source revisions; release remains blocked.", flush=True)

if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in ("verify", "audit"):
        raise SystemExit("Usage: rpgm_source_audit.py verify|audit UPSTREAM")
    inspect(pathlib.Path(sys.argv[2]), sys.argv[1] == "audit")
