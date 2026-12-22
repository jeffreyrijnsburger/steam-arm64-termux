#!/usr/bin/env python3
"""Find the dedicated DMC4SE window, then present just its render surface."""
import os
from pathlib import Path
import re
import subprocess
import sys
import time

OUTER = r'"DMC4SE \| WinBox": \("Xephyr" "Xephyr"\)'
GAME = r'"DEVIL MAY CRY 4 Special Edition": \("devilmaycry4specialedition\.exe" "devilmaycry4specialedition\.exe"\)'


def one_window(tree, pattern):
    hits = re.findall(r"^\s*(0x[0-9a-f]+) " + pattern, tree, re.M | re.I)
    return hits[0] if len(hits) == 1 else None


def surface(tree):
    matches = re.findall(r"^\s*(0x[0-9a-f]+) \(has no name\): \(\)\s+(\d+)x(\d+)[+-]", tree, re.M)
    return next((wid for wid, w, h in matches if int(w) >= 320 and int(h) >= 180), None)


def query(env, *args):
    return subprocess.run(["xwininfo", *args], env=env, stdout=subprocess.PIPE,
                          stderr=subprocess.DEVNULL, text=True, errors="replace", timeout=3).stdout


def windows(env, nested):
    outer = one_window(query(env, "-root", "-tree"), OUTER)
    if not outer:
        return None
    game = one_window(query(nested, "-root", "-tree"), GAME)
    if game:
        target = surface(query(nested, "-id", game, "-tree"))
        if target:
            return outer, game, target
    return None


def main():
    if len(sys.argv) != 2 or os.environ.get("DISPLAY") != ":1":
        return 2
    auth = Path(sys.argv[1])
    if not auth.is_absolute() or auth.is_symlink() or not auth.is_file() or auth.stat().st_mode & 0o077:
        return 3
    env = dict(os.environ, LC_ALL="C", WINBOX_VIEW_AUTH=str(auth))
    nested = dict(env, DISPLAY=":63", XAUTHORITY=str(auth))
    viewer = Path(__file__).resolve().with_name("winbox-view")
    if not os.access(viewer, os.X_OK):
        return 4
    for _ in range(90):
        try:
            if one_window(query(env, "-root", "-tree"), r'"WinBox \| DMC4SE \| F11"'):
                return 0
            ids = windows(env, nested)
            if ids:
                os.execve(viewer, [str(viewer), *ids], env)
        except subprocess.TimeoutExpired:
            pass
        time.sleep(2)
    return 5


if __name__ == "__main__":
    sys.exit(main())
