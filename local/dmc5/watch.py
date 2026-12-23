"""Find a dedicated DMC5 Xephyr session and open a fullscreen view."""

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


def tree(env):
    return subprocess.check_output(
        ['xwininfo', '-root', '-tree'], env=env, stderr=subprocess.DEVNULL,
        timeout=3, text=True, errors='ignore')


def main(args):
    if len(args) != 2 or os.environ.get('DISPLAY') != ':1' or not re.fullmatch(':8[0-9]', args[0]):
        return 2
    display, auth = args
    if not private(Path(auth)):
        return 3
    viewer = Path(__file__).resolve().with_name('full')
    if not os.access(viewer, os.X_OK):
        return 4
    nested = dict(os.environ, DISPLAY=display, XAUTHORITY=auth)
    # A launcher can supply a pipe and close its write end when the game exits.
    pipe = stat.S_ISFIFO(os.fstat(0).st_mode)
    for _ in range(150):
        if pipe:
            if select.select([0], [], [], 1.5)[0]:
                return 0
        else:
            time.sleep(1.5)
        try:
            target = one(tree(nested), GAME)
            if not target:
                continue
            host = tree(os.environ)
            if one(host, VIEW):
                return 0
            outer = one(host, OUTER)
            if outer:
                os.execv(viewer, ['full', display, auth, outer, target])
        except (subprocess.TimeoutExpired, subprocess.CalledProcessError):
            continue
    return 5


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
