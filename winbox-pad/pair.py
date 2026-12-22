#!/usr/bin/env python3
"""Display the local Android pairing code only on an interactive terminal."""
import os
import secrets
import stat
import sys
from pathlib import Path

if not sys.stdout.isatty() or not sys.stdin.isatty():
    raise SystemExit("Open an interactive terminal. Never log the pairing code.")
if sys.argv[1:] not in ([], ["--rotate"]):
    raise SystemExit("Usage: pair.py [--rotate]")
os.umask(0o077)
folder = Path.home()/".config"/"winbox-pad-2"
folder.mkdir(mode=0o700,parents=True,exist_ok=True)
st=folder.lstat()
if not stat.S_ISDIR(st.st_mode) or st.st_uid!=os.geteuid() or st.st_mode & 0o077:
    raise SystemExit("Use a private directory owned by your user.")
key = folder/"token-v2"
if sys.argv[1:]:
    tmp=folder/("new-"+secrets.token_hex(8))
    with tmp.open("xb") as fp:
        fp.write(secrets.token_bytes(16))
    os.replace(tmp,key)
if not key.exists():
    with key.open("xb") as fp:
        fp.write(secrets.token_bytes(16))
st=key.lstat()
if not stat.S_ISREG(st.st_mode) or st.st_uid!=os.geteuid() or st.st_mode & 0o077 or st.st_size!=16:
    raise SystemExit("Invalid key file")
print("Enter these 32 characters in WinBox Pad 2. Keep the code private.")
print(key.read_bytes().hex())
