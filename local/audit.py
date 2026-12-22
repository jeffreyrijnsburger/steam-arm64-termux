"""Read-only comparison of selected installed Steam executables to the pinned ZIPs."""
from pathlib import Path
import hashlib, json, re, sys, zipfile

src = Path(__file__).resolve().parent
cache = Path('/root/.local/opt/steam-arm64/downloads')
client = cache.parent / 'client'
lock = json.loads((src/'arm64.json').read_text())
def sha(fp):
    return hashlib.file_digest(fp,'sha256').hexdigest()
raw = (cache/'steam_client_linuxarm64.locked').read_bytes()
if hashlib.sha256(raw).hexdigest() != lock['manifest']['sha256']:
    sys.exit('Different manifest')
failed = []
for name, files in {
    'bins_linuxarm64_linuxarm64': ('steam', 'steamclient.so', 'steamui.so', 'steamwebhelper', 'steamwebhelper.sh', 'chromehtml.so'),
    'webkit_linuxarm64_linuxarm64': ('libcef.so',),
    'sdl3_linuxarm64_linuxarm64': ('libSDL3.so.0',),
}.items():
    archive = cache/(name+'.zip')
    expected = re.search(r'"'+name+r'"\s*\{[^}]*?"sha2"\s+"([a-f0-9]{64})"',raw.decode()).group(1)
    with archive.open('rb') as fp:
        if sha(fp) != expected:
            sys.exit('Changed archive '+name)
    with zipfile.ZipFile(archive) as z:
        for file in files:
            member = 'steamrtarm64/'+file
            item = client/member
            if item.is_symlink() or not item.is_file():
                failed.append(member)
                continue
            with z.open(member) as original, item.open('rb') as installed:
                if sha(original) != sha(installed):
                    failed.append(member)
                else:
                    print('OK', member)
if failed:
    sys.exit('Missing or changed files: '+', '.join(failed))
