"""Synthetic xwininfo fixtures. No live display or authentication required."""
import runpy

view = runpy.run_path("local/view/watch.py")
one, child = view["one_window"], view["surface"]
outer = '  0x22 "DMC4SE | WinBox": ("Xephyr" "Xephyr")  1280x720+0+0'
game = '  0xabc "DEVIL MAY CRY 4 Special Edition": ("devilmaycry4specialedition.exe" "devilmaycry4specialedition.exe")'
assert one(outer, view["OUTER"]) == "0x22"
assert one(outer.replace("Xephyr", "other"), view["OUTER"]) is None
assert one(game, view["GAME"]) == "0xabc"
assert one(game + "\n" + game, view["GAME"]) is None
assert one(outer, view["GAME"]) is None
assert child("  0x8 (has no name): ()  960x540+3+29") == "0x8"
assert child("  0x9 (has no name): ()  2x2+3+29") is None
