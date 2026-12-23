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
# Existing installations can still have a fixed value in the sourced env.sh.
for name in ("local/winbox/launch", "winbox-pad/run"):
    source = Path(name).read_text()
    assert source.count("BOX64_MAXCPU=") == 1, name
    assert source.index('env.sh"\n') < source.index("BOX64_MAXCPU=0") < source.rindex("exec "), name
assert "BOX64_MAXCPU=0 " in Path("docs/examples/s25-runtime.sh").read_text()
launcher=Path("local/steam-arm64").read_text()
assert "exit 78" in launcher and "/proc/self/ns/user" in launcher and "/proc/self/ns/pid" in launcher
assert launcher.index("blocked()") < launcher.index('"$b/steam" -cef')
manifest=ElementTree.parse("winbox-pad/android/AndroidManifest.xml")
ns="{http://schemas.android.com/apk/res/android}"
assert [p.get(ns+"name") for p in manifest.findall("uses-permission")]==["android.permission.INTERNET","android.permission.VIBRATE"]
assert manifest.find("application").get(ns+"allowBackup")=="false"
assert manifest.find("application/service").get(ns+"permission")=="android.permission.BIND_QUICK_SETTINGS_TILE"
assert "Secret.BYTES" not in Path("winbox-pad/android/src/Pad.java").read_text()
files=subprocess.check_output(["git","ls-files","--","winbox-pad","local","tests"]).decode().splitlines()
for name in files:
    assert not name.endswith((".apk",".jks",".p12",".pass",".key",".pem",".exe",".so",".dll","/token","/token-v2","Secret.java")),name
print("Archive, launch, manifest and repository checks OK")
import os
import tempfile
prepare=runpy.run_path("local/prepare-prefix.py")["prepare"]
with tempfile.TemporaryDirectory(dir=os.environ["TMPDIR"]) as td:
    source=Path(td)/"source"
    (source/"drive_c/windows").mkdir(parents=True)
    (source/"drive_c/users").mkdir()
    (source/"system.reg").touch()
    (source/"drive_c/users/external").symlink_to("/")
    root=Path(td)/"output"
    cli=prepare(source,root,"cli")
    assert not (cli/"drive_c/users/external").is_symlink()
    assert [p.name for p in (cli/"dosdevices").iterdir()]==["c:"]
    assert (prepare(source,root,"games")/"dosdevices/z:").is_symlink()
    try:
        prepare(source,root,"cli")
    except ValueError:
        pass
    else:
        raise AssertionError("Overwrote existing prefix")
print("Wine prefix separation OK")

# Exercise the APK release guard without Android tools or a signing identity.
import zipfile

check_resources = runpy.run_path("winbox-pad/android/check_resources.py")["check_resources"]
with tempfile.TemporaryDirectory(dir=os.environ["TMPDIR"]) as td:
    fixture = Path(td)/"test.apk"
    for compression, padding, valid in (
        (zipfile.ZIP_STORED, 0, True),
        (zipfile.ZIP_STORED, 2, False),
        (zipfile.ZIP_DEFLATED, 0, False),
    ):
        with zipfile.ZipFile(fixture, "w") as archive:
            entry = zipfile.ZipInfo("resources.arsc")
            # A local header plus this 14-byte name is 44 bytes before extras.
            entry.extra = b"\xfe\xca" + padding.to_bytes(2, "little") + bytes(padding)
            archive.writestr(entry, b"example", compress_type=compression)
        try:
            offset = check_resources(fixture)
        except ValueError:
            assert not valid
        else:
            assert valid and offset == 48
print("Aligned, unaligned and compressed Android resource fixtures OK")

# A Quick Settings binding can end while the user is still playing.
panel = manifest.find("application/activity[@"+ns+"name='.PadPanel']")
assert panel is not None
assert panel.get(ns+"exported") == "false" and panel.get(ns+"taskAffinity") == ""
assert panel.get(ns+"excludeFromRecents") == "true"
tile = Path("winbox-pad/android/src/PadTile.java").read_text()
assert "PadPanel.class" in tile and "PendingIntent.FLAG_IMMUTABLE" in tile
assert "showDialog(" not in tile and "new Pad(" not in tile
activity = Path("winbox-pad/android/src/PadPanel.java").read_text()
assert "onPause()" in activity and "pad.stop()" in activity
assert "onResume()" in activity and "pad.start()" in activity
print("Controller panel lifetime and visibility checks OK")

rumble=Path("winbox-pad/android/src/Rumble.java").read_text()
assert "InputDevice.getDevice(id)" in rumble and "Pad.isPad" in rumble
assert "getSystemService" not in rumble and "createOneShot(145," in rumble
sender=Path("winbox-pad/android/src/Pad.java").read_text()
assert 'getBoolean("rumble",false)' in sender and 'feedbackDevice=-1;rumble.disconnect()' in sender
assert 'void disconnect(){stop();out=null;device=-1;}' in rumble
assert 'selected.accepts(device.getId(),device.getDescriptor())' in sender
assert 'dev=e.getDeviceId()' not in sender and 'dev=d.getId()' not in sender
assert 'Controllers.resolve(ctx,Controllers.connected(),dev)' in sender
assert 'wire.validRumble(' in sender
print("Controller-only rumble and opt-in checks OK")

setup=Path("winbox-pad/android/src/Setup.java").read_text()
assert 'new Intent(this,PadPanel.class)' in setup and 'R.string.start_pad' in setup
assert 'Pairing.normalize(code.getText())' in setup and 'code.setSaveEnabled(false)' in setup
assert 'FLAG_SECURE' in setup and 'IMPORTANT_FOR_AUTOFILL_NO' in setup
assert 'getPrimaryClip' not in setup and 'android.R.id.pasteAsPlainText' in setup
assert 'next.showCode(saved)' in setup and 'form.setVisibility(pairing?View.VISIBLE:View.GONE)' in setup
assert 'code.clearFocus();code.setText("");code.setError(null)' in setup
assert 'state.putString("tab",current.tab().name())' in setup
preview=Path("winbox-pad/android/src/PadPreview.java").read_text()
assert 'pad.connect(null,()->preview.update(pad))' in setup
assert 'postDelayed' not in preview and 'onTouchEvent' not in preview
assert 'if(!isShown())return;' in preview and 'if(changed)postInvalidateOnAnimation()' in preview
print("Direct controller launch, stored pairing and explicit paste checks OK")

# Keep the adaptive launcher independent of the single-color Android tile.
application=manifest.find("application")
assert application.get(ns+"icon")=="@mipmap/launcher"
assert application.find("service").get(ns+"icon")=="@drawable/pad"
res=Path("winbox-pad/android/res")
layers=ElementTree.parse(res/"mipmap-anydpi-v26/launcher.xml")
for layer in ("foreground","background"):
    icon=layers.find(layer).get(ns+"drawable")
    assert icon.startswith("@drawable/")
    assert ElementTree.parse(res/(icon[1:]+".xml")).getroot().tag=="vector"
assert 'getBoolean("ps",false)' in Path("winbox-pad/android/src/PadOverlay.java").read_text()
print("Adaptive launcher, Quick Settings icon and symbol option OK")

# Compare both languages and the resource references used by all Android entry points.
import re
def catalog(folder):
    items=ElementTree.parse(res/folder/"strings.xml").findall("string")
    strings={v.get("name"):v.text for v in items}
    assert len(strings)==len(items) and all(t and t.strip() for t in strings.values())
    return strings

en,nl=catalog("values"),catalog("values-nl")
src=Path("winbox-pad/android/src")
used={key for f in src.glob("*.java") for key in re.findall(r"R\.string\.(\w+)", f.read_text())}
assert set(en)==set(nl)==used, (set(en)^set(nl), set(en)^used)
assert en["start_pad"]=="Start controller" and nl["start_pad"]=="Controller starten"
assert en["choose_controller"]=="Choose controller" and nl["choose_controller"]=="Controller kiezen"
assert 'Controllers.choose(this,' in setup
assert en["osd_off"]=="OSD off" and nl["osd_off"]=="OSD uit"
assert en["connected"]=="Connected" and nl["connected"]=="Verbonden"
assert 'extends PadActivity' in setup and 'extends PadActivity' in activity
base=(src/"PadActivity.java").read_text()
assert 'getString(LANGUAGE,"en")' in base and 'putString(LANGUAGE,next).apply()' in base
assert 'applyOverrideConfiguration(config)' in base and 'Locale.setDefault' not in base
assert 'selectLanguage(tag)' in setup and 'getString(R.string.games)' in setup
for lang in (en,nl):
    assert 'Galaxy S25' in lang["device"] and 'DeX' in lang["device"] and 'Termux:X11' in lang["runtime"]
    assert lang["dmc5"]=="Devil May Cry 5" and "F11" in lang["dmc5_note"]
    assert lang["dmc"]=="Devil May Cry 4 Special Edition" and lang["elite"]=="Elite Dangerous"
print("English defaults, Dutch catalog, panel language and Galaxy S25 game list OK")
