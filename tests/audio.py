"""Private, offline tests. No real PulseAudio, D-Bus or game processes."""
import os
from pathlib import Path
import runpy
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
    first.chmod(0o755)
    assert not mod["private"](first)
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
print("Private AAudio setup, existing sink, timeout and fallback OK")
