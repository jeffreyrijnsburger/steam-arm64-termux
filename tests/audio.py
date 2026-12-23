"""Private, offline tests. No real PulseAudio, D-Bus or game processes."""
import os
from pathlib import Path
import runpy
import socket
import subprocess
from unittest.mock import Mock, patch

mod = runpy.run_path("local/audio/route.py")
start = mod["start"]
root = Path(os.environ["TEST_ROOT"]) / "audio"
mod["setup"](root)
first, spare = root / "output", root / "spare"
assert mod["private"](first) and mod["private"](spare)
try:
    mod["setup"](root)
except FileExistsError:
    pass
else:
    raise AssertionError("Replaced an existing setup")
server = (first / "server.pa").read_text()
assert "module-native-protocol-unix auth-cookie=" in server
assert "module-aaudio-sink" in server and "tcp" not in server
assert "auth-anonymous" not in server
assert "autospawn = no" in (first / "client.conf").read_text()
with patch.dict(start.__globals__, BASE=root):
    launch = Mock(return_value=False)
    with patch.dict(start.__globals__, available=lambda p: p == spare, launch=launch):
        assert start() == "spare" and not launch.called
    launch = Mock(side_effect=lambda p: p == spare)
    with patch.dict(start.__globals__, available=lambda p: False, launch=launch):
        assert start() == "spare" and launch.call_count == 2
    # Keep names short enough for Android Unix sockets even in a deep checkout.
    original = Path.cwd()
    try:
        os.chdir(root)
        for directory in (first, spare):
            with socket.socket(socket.AF_UNIX) as sock:
                sock.bind(directory.name + "/pulse/native")
    finally:
        os.chdir(original)
    endpoints = [p / "pulse/native" for p in (first, spare)]
    before = [p.stat().st_ino for p in endpoints]
    compat = root / "compat"
    launch = Mock(return_value=True)
    with patch.dict(start.__globals__, available=lambda p: False, launch=launch):
        assert start() is None and not launch.called
        assert not compat.exists()
        assert start(compat=True) == "compat"
        launch.assert_called_once_with(compat)
        assert mod["private"](compat)
        config = (compat / "server.pa").read_text()
        assert "module-aaudio-sink rate=48000 no_close_hack=1" in config
        assert "auth-cookie=" in config and "tcp" not in config
        assert "no_close_hack" not in (first / "server.pa").read_text()
        assert [p.stat().st_ino for p in endpoints] == before
    launch.reset_mock()
    with patch.dict(start.__globals__, available=lambda p: p == compat, launch=launch):
        assert start(compat=True) == "compat" and not launch.called
    (compat / "pulse/native").symlink_to("missing")
    with patch.dict(start.__globals__, available=lambda p: False, launch=launch):
        assert start(compat=True) is None and not launch.called
    # Use a fresh private fixture for permissions checks.
    root = root.parent / "permissions"
    mod["setup"](root)
    first, spare = root / "output", root / "spare"
with patch.dict(start.__globals__, BASE=root):
    first.chmod(0o755)
    assert not mod["private"](first)
    assert start(compat=True) is None and not (root / "compat").exists()
    launch = Mock(return_value=False)
    with patch.dict(start.__globals__, available=lambda p: False, launch=launch):
        assert start() is None
        launch.assert_called_once_with(spare)
with patch("pathlib.Path.is_socket", return_value=True):
    for text, expected in (("0 auto_null module-null-sink.c",False),
                           ("0 AAudio_sink module-aaudio-sink.c",True)):
        result = subprocess.CompletedProcess([],0,text.encode())
        with patch("subprocess.run",return_value=result):
            assert mod["available"](first) == expected
    with patch("subprocess.run",side_effect=subprocess.TimeoutExpired("probe",1)):
        assert not mod["available"](first)
# Source the real Bash selector with an offline stand-in for the route probe.
fixture = root / "selector"
fixture.mkdir()
(fixture / "select").write_bytes(Path("local/audio/select").read_bytes())
(fixture / "route.py").write_text(
    'import sys\nprint("compat" if sys.argv[1:] == ["--compat"] else "spare")\n')
for mode, expected in (("compat", "compat"), ("1", "spare"), ("0", None)):
    env = dict(os.environ, WINBOX_AAUDIO=mode, PULSE_SINK="old", PULSE_SERVER="old")
    check = subprocess.run(["bash", "-ec", 'source ./select; echo "$PULSE_SINK $PULSE_SERVER"'],
                           env=env, cwd=fixture, capture_output=True, check=True, text=True)
    if expected:
        assert check.stdout.startswith("AAudio_sink unix:")
        assert check.stdout.strip().endswith(f"/{expected}/pulse/native")
    else:
        assert check.stdout.strip() == "old old"
print("Private AAudio setup, stale sockets, timeout, fallback and compatibility mode OK")
