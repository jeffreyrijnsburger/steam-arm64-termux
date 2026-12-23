"""Prepare a separate DMC5 save directory from a private backup and a local index."""

import argparse
import hashlib
import os
from pathlib import Path
import re
import stat
import tempfile
import time

NAMES = ("data00-1.bin", "data000.bin", "data003Slot.bin")
LIMIT = 64 * 1024 * 1024


def regular(path, limit=LIMIT):
    mode = path.lstat()
    if (path.resolve() != path or not stat.S_ISREG(mode.st_mode)
            or not 0 < mode.st_size <= limit or mode.st_nlink != 1):
        raise ValueError(f"Unexpected file: {path.name}")
    return path.read_bytes()


def directory(path, expected=None):
    if path.resolve() != path or not path.is_dir():
        raise ValueError("Use real directories without symbolic links")
    if expected is not None and {f.name for f in path.iterdir()} != set(expected):
        raise ValueError("Unexpected directory contents. Check the game, version and backup.")


def change(block, field, value, old=None):
    pattern = rb'("' + field + rb'"\s+")([^"]+)(")'
    values = re.findall(pattern, block)
    if len(values) != 1 or (old is not None and values[0][1] != str(old).encode()):
        raise ValueError(f"Local index mismatch: {field.decode()}")
    return re.sub(pattern, lambda m: m[1] + str(value).encode() + m[3], block)


def prepare(current, backup, output):
    current, backup, output = (Path(p).absolute() for p in (current, backup, output))
    if current.name != "601150" or output.name != "601150":
        raise ValueError("Expected app directory 601150 for both input and output")
    directory(current, ["remote", "remotecache.vdf"])
    directory(current / "remote", ["win64_save"])
    directory(current / "remote/win64_save", NAMES)
    directory(backup, NAMES)
    directory(output.parent)
    if os.path.lexists(output) or current in output.parents or backup in output.parents:
        raise ValueError("Choose a fresh output directory outside both inputs")
    index = regular(current / "remotecache.vdf", 65536)
    if not re.match(rb'^\s*"601150"\s*\{', index) or index.count(b'"win64_save/') != len(NAMES):
        raise ValueError("Expected a complete local DMC5 index")
    stamp = int(time.time())
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        staged = Path(tmp) / "601150"
        target = staged / "remote/win64_save"
        target.mkdir(parents=True)
        for name in NAMES:
            relative = "win64_save/" + name
            original = regular(current / "remote" / relative)
            restored = regular(backup / name)
            if restored.lstrip().lower().startswith((b"<!doctype", b"<html", b"mz")):
                raise ValueError("Expected a binary save file")
            blocks = re.findall(rb'"' + re.escape(relative.encode()) + rb'"\s*\{[^{}]*\}', index)
            if len(blocks) != 1:
                raise ValueError("Missing or repeated save entry")
            block = blocks[0]
            if not re.search(rb'"root"\s+"0"', block) or not re.search(rb'"remotetime"\s+"0"', block):
                raise ValueError("Only a local index with no recorded remote timestamp is supported")
            updated = change(block, b"size", len(restored), len(original))
            # Match Steam's existing local file metadata. This is not a signature.
            updated = change(updated, b"sha", hashlib.sha1(restored).hexdigest(),
                             hashlib.sha1(original).hexdigest())
            updated = change(updated, b"localtime", stamp)
            updated = change(updated, b"time", stamp)
            index = index.replace(block, updated, 1)
            path = target / name
            with path.open("xb") as file:
                file.write(restored)
            os.utime(path, (stamp, stamp))
            if regular(path) != restored:
                raise ValueError("Copy verification failed")
        (staged / "remotecache.vdf").write_bytes(index)
        # Reserve a new output directory exclusively. Never replace an existing save.
        output.mkdir(mode=0o700)
        try:
            (staged / "remote").rename(output / "remote")
            (staged / "remotecache.vdf").rename(output / "remotecache.vdf")
        except OSError:
            # Leave any partial output available for inspection.
            raise RuntimeError("Incomplete output. Do not install it.") from None


if __name__ == "__main__":
    os.umask(0o077)
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("current", help="Copy of the complete local 601150 directory")
    parser.add_argument("backup", help="Folder containing exactly the three original .bin files")
    parser.add_argument("output", help="New directory named 601150, outside Steam")
    args = parser.parse_args()
    try:
        prepare(args.current, args.backup, args.output)
    except (OSError, ValueError, RuntimeError) as error:
        parser.exit(1, f"Could not prepare saves: {error}\n")
    print("Three files verified. Keep both backups and install only while Steam is closed.")
