"""Simulate Frontier sign-in and the transition to a mapped Elite window."""
import os
from pathlib import Path
import runpy
import subprocess
import sys
from unittest.mock import Mock, patch

mod = runpy.run_path("local/dmc5/watch.py")
main, one = mod["main"], mod["one"]
host = '  0x11 "Elite Dangerous | Steam | WinBox": ("Xephyr" "Xephyr")  1280x720+2+25'
launcher = '  0x12 "Launcher": ("edlaunch.exe" "edlaunch.exe")  1280x720+0+0'
game = '  0x21 "Elite - Dangerous (CLIENT)": ("elitedangerous64.exe" "elitedangerous64.exe")  1280x720+0+0'
view = '  0x31 "WinBox | Elite | F11": ("winbox-elite" "WinBoxElite")  1920x984+0+0'
assert one(game, mod["ELITE_GAME"]) == "0x21"
for invalid in (launcher, game + "\n" + game, game.replace("1280x720", "1x1"),
                game.replace("elitedangerous64", "edlaunch"), game.replace("CLIENT", "LAUNCHER")):
    assert not one(invalid, mod["ELITE_GAME"])
assert not one(host, mod["OUTER"]) and not one(game, mod["GAME"])
assert not one(host.replace("Steam", "Other"), mod["ELITE_OUTER"])
assert one(view, mod["ELITE_VIEW"]) == "0x31"

auth = Path(os.environ["TEST_ROOT"]).resolve() / "mock.auth"
auth.write_bytes(b"fixture")
auth.chmod(0o600)
args = ["--elite", ":68", str(auth)]
binary = sys.argv[1]
with patch.dict(os.environ, DISPLAY=":1"):
    for wrong in (":1", ":64", ":80", ":68.0", "remote:68", ":068"):
        assert main(["--elite", wrong, str(auth)]) == 2
        # Reject the display before any X11 connection, even with no authority file.
        assert subprocess.run([binary, wrong, "", "1", "2", "--elite"]).returncode == 2
    assert main(args[1:]) == 2
    assert subprocess.run([binary, ":68", "", "1", "2"]).returncode == 2
    auth.chmod(0o644)
    assert main(args) == 3
    auth.chmod(0o600)
    with patch("os.access", return_value=True), patch("os.execv") as launch, \
         patch("stat.S_ISFIFO", return_value=False), patch("time.sleep"):
        launch.side_effect = SystemExit(0)
        # Ignore the launcher, wait for mapping, and only then attach.
        tree = Mock(side_effect=[launcher, game, launcher + "\n" + game, host])
        mapped = Mock(side_effect=[False, True, True])
        with patch.dict(main.__globals__, tree=tree, mapped=mapped):
            try:
                main(args)
            except SystemExit as result:
                assert result.code == 0
            else:
                raise AssertionError("Viewer was never started")
        assert launch.call_args.args[1] == ["full", ":68", str(auth), "0x11", "0x21", "--elite"]
        launch.reset_mock()
        with patch.dict(main.__globals__, tree=Mock(side_effect=[game, host+"\n"+view]),
                        mapped=lambda env, xid: True):
            assert main(args) == 0 and not launch.called

    # Private game variables must stay in the launch process.
    with patch.dict(os.environ, MADEIRA_STEAM_HOST_ACCOUNT="fixture"), patch("subprocess.Popen") as popen:
        with mod["elite_view"](":68", auth, subprocess.DEVNULL):
            assert popen.call_args.args[0][-3:] == args
            assert "MADEIRA_STEAM_HOST_ACCOUNT" not in popen.call_args.kwargs["env"]
            assert not popen.return_value.stdin.close.called
        popen.return_value.stdin.close.assert_called_once()
        popen.return_value.wait.assert_called_once()
print("Elite fullscreen selection, mapped windows, display bounds and viewer lifetime OK")
