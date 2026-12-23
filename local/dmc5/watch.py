"""Find a dedicated DMC5 or Elite Dangerous Xephyr session and open a fullscreen view."""

from contextlib import contextmanager
import os
from pathlib import Path
import re
import select
import stat
import subprocess
import sys
import time

OUTER = r'"DMC5 \| WinBox": \("Xephyr" "Xephyr"\)'
GAME = r'"Devil May Cry 5": \("devilmaycry5\.exe" "devilmaycry5\.exe"\)\s+[0-9]{3,4}x[0-9]{3,4}'
VIEW = r'"WinBox \| DMC5 \| F11": \("winbox-dmc5" "WinBoxDMC5"\)'


ELITE_OUTER = r'"Elite Dangerous \| Steam \| WinBox": \("Xephyr" "Xephyr"\)'
ELITE_GAME = (r'"Elite - Dangerous \(CLIENT\)": \("elitedangerous64\.exe" "elitedangerous64\.exe"\)'
              r'\s+[0-9]{3,4}x[0-9]{3,4}')
ELITE_VIEW = r'"WinBox \| Elite \| F11": \("winbox-elite" "WinBoxElite"\)'


def one(tree, pattern):
    hits = re.findall(r'^\s*(0x[0-9a-f]+) ' + pattern, tree, re.M | re.I)
    return hits[0] if len(hits) == 1 else None


def private(path):
    try:
        info = path.lstat()
        return (path.is_absolute() and path.resolve() == path and stat.S_ISREG(info.st_mode)
                and info.st_nlink == 1 and not info.st_mode & 0o077 and info.st_size > 0)
    except (OSError, RuntimeError):
        return False


def inspect_window(env, *args):
    return subprocess.check_output(
        ["xwininfo", *args], env=dict(env, LC_ALL="C"), stderr=subprocess.DEVNULL,
        timeout=3, text=True, errors='ignore')


def tree(env):
    return inspect_window(env, "-root", "-tree")


def mapped(env, xid):
    return "Map State: IsViewable" in inspect_window(env, "-id", xid)


@contextmanager
def elite_view(display, auth, log):
    """Run alongside the existing Wine session without passing Steam variables."""
    env = {k: os.environ[k] for k in ("DISPLAY", "XAUTHORITY", "HOME", "LANG", "PATH")
           if k in os.environ}
    try:
        process = subprocess.Popen(
            [sys.executable, "-IB", str(Path(__file__).resolve()), "--elite", display, str(auth)],
            env=env, stdin=subprocess.PIPE, stdout=log, stderr=log)
    except OSError as exc:
        print(f'Could not start fullscreen viewer: {exc}', file=sys.stderr)
        # Keep the original Xephyr window available if the optional viewer fails.
        yield
        return
    try:
        yield
    finally:
        process.stdin.close()
        try:
            process.wait(timeout=3)
        except subprocess.TimeoutExpired:
            pass


def main(args):
    elite = args[:1] == ["--elite"]
    if elite:
        args = args[1:]
    pattern = r":(?:6[5-9]|7[0-9])" if elite else r":8[0-9]"
    if len(args) != 2 or os.environ.get("DISPLAY") != ":1" or not re.fullmatch(pattern, args[0]):
        return 2
    display, auth = args
    outer_pattern, game_pattern, view_pattern = (
        (ELITE_OUTER, ELITE_GAME, ELITE_VIEW) if elite else (OUTER, GAME, VIEW))
    if not private(Path(auth)):
        return 3
    viewer = Path(__file__).resolve().with_name('full')
    if not os.access(viewer, os.X_OK):
        return 4
    nested = dict(os.environ, DISPLAY=display, XAUTHORITY=auth)
    # A launcher can supply a pipe and close its write end when the game exits.
    pipe = stat.S_ISFIFO(os.fstat(0).st_mode)
    # Frontier can wait for manual sign-in before creating the game window.
    for _ in range(600 if elite else 150):
        if pipe:
            if select.select([0], [], [], 1.5)[0]:
                return 0
        else:
            time.sleep(1.5)
        try:
            target = one(tree(nested), game_pattern)
            if not target or not mapped(nested, target):
                continue
            host = tree(os.environ)
            if re.search(view_pattern, host, re.I):
                return 0
            outer = one(host, outer_pattern)
            if outer and mapped(os.environ, outer):
                command = ["full", display, auth, outer, target]
                if elite:
                    command.append("--elite")
                os.execv(viewer, command)
        except (subprocess.TimeoutExpired, subprocess.CalledProcessError):
            continue
    return 5


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
