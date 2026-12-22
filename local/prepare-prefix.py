"""Copy an idle, clean WinBox prefix without links to personal folders."""
import argparse
import os
import shutil
import stat
from pathlib import Path

def prepare(source, root, kind):
    if not (source/"drive_c/windows").is_dir() or not (source/"system.reg").is_file():
        raise ValueError("Provide a clean, initialized Wine prefix.")
    if source.resolve()==root.resolve() or source.resolve() in root.resolve().parents:
        raise ValueError("Refusing to copy into the source prefix.")
    root.mkdir(mode=0o700,parents=True,exist_ok=True)
    target=root/kind
    target.mkdir(mode=0o700, exist_ok=True)
    if target.is_symlink() or target.stat().st_uid!=os.geteuid() or target.stat().st_mode & 0o077:
        raise ValueError("Destination must be private.")
    dest=target/"prefix"
    if dest.exists() or dest.is_symlink():
        raise ValueError("Existing prefix left unchanged.")
    for name in ("home","tmp","run","logs"):
        (target/name).mkdir(mode=0o700,exist_ok=True)
    def ignore(path,names):
        return [name for name in names if name=="dosdevices" or
                not (stat.S_ISDIR((Path(path)/name).lstat().st_mode) or
                     stat.S_ISREG((Path(path)/name).lstat().st_mode))]
    shutil.copytree(source,dest,symlinks=True,ignore=ignore)
    drives=dest/"dosdevices"
    drives.mkdir()
    (drives/"c:").symlink_to("../drive_c")
    if kind=="games":
        (drives/"z:").symlink_to("/")
    for name in ("Documents","Downloads"):
        (dest/"drive_c/users/root"/name).mkdir(parents=True,exist_ok=True)
    return dest

if __name__=="__main__":
    os.umask(0o077)
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("kind",choices=("cli","games"))
    parser.add_argument("source",type=Path,help="A clean, idle, trusted Wine prefix")
    args=parser.parse_args()
    print(prepare(args.source,Path("/root/.local/opt/steam-arm64"),args.kind))
