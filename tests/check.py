"""Portable, offline checks. Does not launch Steam or read runtime data."""
import ast
from pathlib import Path
import runpy
import subprocess
from xml.etree import ElementTree

for path in (*Path("local").glob("*.py"),Path("winbox-pad/pair.py")):
    ast.parse(path.read_text())
boot=runpy.run_path("reference-steamclienttermux/scripts/bootstrap-steam-arm64-client.py")
boot["load_lock"](Path("local/arm64.json"))
for name in ("../escape","/absolute",r"..\win","a//b","C:/temp/file"):
    try:
        boot["normalized_member"](name)
    except boot["BootstrapError"]:
        continue
    raise AssertionError(name)
for name in ("local/steam-arm64","local/steam-x11","local/steamcmd-winbox","local/winbox/launch","local/bootstrap","local/build"):
    source=Path(name).read_text()
    for flag in ("-no-cef-sandbox","--no-sandbox","-noverifyfiles","trusted=yes","killall ","pkill "):
        assert flag not in source, (name,flag)
launcher=Path("local/steam-arm64").read_text()
assert "exit 78" in launcher and "/proc/self/ns/user" in launcher and "/proc/self/ns/pid" in launcher
assert launcher.index("blocked()") < launcher.index('"$b/steam" -cef')
manifest=ElementTree.parse("winbox-pad/android/AndroidManifest.xml")
ns="{http://schemas.android.com/apk/res/android}"
assert [p.get(ns+"name") for p in manifest.findall("uses-permission")]==["android.permission.INTERNET"]
assert manifest.find("application").get(ns+"allowBackup")=="false"
assert manifest.find("application/service").get(ns+"permission")=="android.permission.BIND_QUICK_SETTINGS_TILE"
assert "Secret.BYTES" not in Path("winbox-pad/android/src/Pad.java").read_text()
files=subprocess.check_output(["git","ls-files","--","winbox-pad","local","tests"]).decode().splitlines()
for name in files:
    assert not name.endswith((".apk",".jks",".p12",".pass",".key",".pem",".exe",".so",".dll","/token","/token-v2","Secret.java")),name
print("Archive, launch, manifest and repository checks OK")
