"""Generate lock for the reviewed Valve build from local, verified downloads."""
import hashlib, json, re, sys, zipfile
from pathlib import Path
src = Path(__file__).resolve().parent
cache = Path(sys.argv[1])
lock = json.loads((src.parent/'reference-steamclienttermux/config/steam-arm64-bootstrap-lock.json').read_text())
raw = (cache/'steam_client_linuxarm64.locked').read_bytes()
if hashlib.sha256(raw).hexdigest() != 'fe42779e367b956264691115ea1b6fc3a8124ee54e1b4b6083772675c24f470e':
    sys.exit('Valve manifest changed. Review before updating.')
def record(data):
    return dict(size=len(data), sha256=hashlib.sha256(data).hexdigest())
lock['manifest'].update(record(raw))
lock.update(build_id=1797451042, updated_at='2026-12-22')
for name, section in [('bins_linuxarm64_linuxarm64',lock['seed_archive']), ('sdl3_linuxarm64_linuxarm64',lock['supplemental_archives'][0])]:
    fn, size, sha = re.search(r'"'+name+r'"\s*\{\s*"file"\s+"([\w.]+)"\s+"size"\s+"(\d+)"\s+"sha2"\s+"([a-f0-9]{64})"',raw.decode()).groups()
    path = cache/(name+'.zip')
    with path.open('rb') as fp:
        if path.stat().st_size != int(size) or hashlib.file_digest(fp,'sha256').hexdigest() != sha:
            sys.exit('Bad archive '+name)
    section.update(url='https://client-update.steamstatic.com/'+fn,size=int(size),sha256=sha)
    with zipfile.ZipFile(path) as z:
        if 'members' in section:
            section['cache_name'] = path.name
            for member in section['members']:
                section['members'][member].update(record(z.read(member)))
        else:
            section['member_count'] = len(z.infolist())
            seed = lock['seed_executable']
            seed.update(record(z.read(seed['member'])))
(src/'arm64.json').write_text(json.dumps(lock,indent=2)+'\n')
