"""Synthetic viewer, X authority and save recovery checks. No live Steam access."""
import hashlib
import os
from pathlib import Path
import runpy
import tempfile

viewer = runpy.run_path("local/dmc5/watch.py")
one = viewer["one"]
outer = '  0x11 "DMC5 | WinBox": ("Xephyr" "Xephyr")  1280x720+0+0'
game = '  0x42 "Devil May Cry 5": ("devilmaycry5.exe" "devilmaycry5.exe")  960x540+0+0'
assert one(game, viewer["GAME"]) == "0x42"
assert one(outer, viewer["OUTER"]) == "0x11"
assert one(game.replace("960x540", "1280x720"), viewer["GAME"]) == "0x42"
assert one(game.replace("960x540", "1x1"), viewer["GAME"]) is None
assert one(game.replace("devilmaycry5", "other"), viewer["GAME"]) is None
assert one(outer + "\n" + outer, viewer["OUTER"]) is None
assert one(outer.replace("DMC5", "DMC4SE"), viewer["OUTER"]) is None

saves = runpy.run_path("local/dmc5/prepare_saves.py")
prepare, names = saves["prepare"], saves["NAMES"]
with tempfile.TemporaryDirectory(dir=os.environ["TMPDIR"]) as td:
    root = Path(td).absolute()
    auth = root / "auth"
    auth.write_bytes(b"synthetic")
    auth.chmod(0o600)
    assert viewer["private"](auth)
    alias = root / "alias"
    alias.symlink_to(auth)
    assert not viewer["private"](alias)
    auth.chmod(0o644)
    assert not viewer["private"](auth)

    current, backup, output = root / "601150", root / "backup", root / "new/601150"
    target = current / "remote/win64_save"
    target.mkdir(parents=True)
    backup.mkdir()
    output.parent.mkdir()
    contents = '"601150"\n{\n'
    for name in names:
        local = name.encode()
        (target / name).write_bytes(local)
        (backup / name).write_bytes(b"restored-" + local)
        contents += (f'"win64_save/{name}"\n{{\n"root" "0"\n"size" "{len(local)}"\n'
                     f'"sha" "{hashlib.sha1(local).hexdigest()}"\n"localtime" "2"\n'
                     '"time" "2"\n"remotetime" "0"\n"syncstate" "3"\n}\n')
    contents += '}\n'
    index = current / "remotecache.vdf"
    index.write_text(contents)

    def rejected():
        try:
            prepare(current, backup, output)
        except (ValueError, OSError):
            return
        raise AssertionError("Unsafe save input accepted")

    index.write_text(contents.replace('"remotetime" "0"', '"remotetime" "7"'))
    rejected()
    index.write_text(contents.replace('"sha" "', '"sha" "0'))
    rejected()
    index.write_text(contents)
    first = backup / names[0]
    saved = first.read_bytes()
    first.unlink()
    rejected()
    first.symlink_to(auth)
    rejected()
    first.unlink()
    first.write_bytes(saved)
    assert not output.exists()
    prepare(current, backup, output)
    rejected()
    assert index.read_text() == contents
    result = (output / "remotecache.vdf").read_text()
    for name in names:
        data = (backup / name).read_bytes()
        assert (target / name).read_bytes() == name.encode()
        assert (output / "remote/win64_save" / name).read_bytes() == data
        assert hashlib.sha1(data).hexdigest() in result
    assert result.count('"syncstate" "3"') == 3
print("DMC5 window selection, private authority and staged save restore OK")
