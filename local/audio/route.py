"""Start the game's private Android audio sink using the active native LXQt session."""
import os, subprocess, sys, time
from pathlib import Path

HOME = Path("/data/data/com.termux/files/home")
BASE = HOME / ".local/state/winbox-aaudio"
COOKIE = HOME / ".config/pulse/cookie"
SLOTS = ("output", "spare")


def setup(base=BASE):
    """Write only a new private directory. Do not overwrite any existing setup."""
    if base.resolve() != base:
        raise ValueError("Refusing a redirected state directory")
    base.mkdir(mode=0o700, parents=True, exist_ok=False)
    for name in SLOTS:
        setup_slot(base / name)


def setup_slot(slot):
    template = Path(__file__).with_name("server")
    for directory in (slot, slot / "pulse", slot / "state"):
        directory.mkdir(mode=0o700)
    module = "module-aaudio-sink"
    if slot.name == "compat":
        module += " rate=48000 no_close_hack=1"
    (slot / "server.pa").write_text(
        ".fail\nload-module module-native-protocol-unix auth-cookie=" + str(COOKIE)
        + "\nload-module " + module + "\n")
    (slot / "client.conf").write_text("enable-shm = no\nautospawn = no\n")
    script = slot / "audio"
    script.write_bytes(template.read_bytes())
    script.chmod(0o700)
    (slot / "audio.desktop").write_text(
        "[Desktop Entry]\nType=Application\nName=WinBox AAudio\nExec="
        + str(script) + "\nTerminal=false\n")


def private(slot):
    return all(not p.is_symlink() and p.is_dir() and p.stat().st_mode & 0o077 == 0
               for p in (slot.parent, slot, slot / "pulse", slot / "state")) and all(
        p.is_file() and not p.is_symlink() and p.stat().st_mode & 0o022 == 0
        for p in (slot / "audio.desktop", slot / "audio", slot / "client.conf", slot / "server.pa"))


def session():
    for process in Path('/proc').glob('[0-9]*'):
        try:
            if (process/'cmdline').read_bytes().split(b'\0')[0]!=b'lxqt-session':
                continue
            env=dict(x.split(b'=',1) for x in (process/'environ').read_bytes().split(b'\0') if b'=' in x)
            if env.get(b'DISPLAY')!=b':1':
                continue
            addr=env[b'DBUS_SESSION_BUS_ADDRESS'].decode()
            if addr.startswith("unix:path=/data/data/com.termux/files/usr/tmp/dbus-") and ";" not in addr:
                return addr
        except (OSError,ValueError,KeyError):
            continue


def available(base):
    server=base/'pulse/native'
    if server.is_symlink() or not server.is_socket():
        return False
    env=dict(os.environ,PULSE_COOKIE=str(COOKIE),
             PULSE_CLIENTCONFIG=str(base/'client.conf'))
    try:
        result=subprocess.run(['/usr/bin/pactl','-s','unix:'+str(server),'list','short','sinks'],
                              env=env,capture_output=True,timeout=1.5)
        expected = [b'AAudio_sink', b'module-aaudio-sink.c']
        return result.returncode == 0 and any(row.split()[1:3] == expected
                                               for row in result.stdout.splitlines())
    except (OSError,subprocess.TimeoutExpired):
        return False

def launch(base):
    try:
        addr=session()
        if not addr:
            return False
        creds={}
        for line in Path('/proc/self/status').read_text().splitlines():
            if line.startswith(('Uid:','Gid:')):
                creds[line[:3]]=int(line.split()[1])
        if min(creds.values())<10000:
            return False
        cmd=['/usr/bin/gdbus','call','--session','--dest','org.lxqt.session',
             '--object-path','/LXQtSession','--method','org.lxqt.session.execDesktopFile',str(base/'audio.desktop')]
        if os.geteuid()==0:
            cmd=['/usr/bin/setpriv','--reuid='+str(creds['Uid']),'--regid='+str(creds['Gid']),'--clear-groups']+cmd
        subprocess.run(cmd,env=dict(os.environ,DBUS_SESSION_BUS_ADDRESS=addr),check=True,timeout=4,capture_output=True)
        deadline=time.monotonic()+4
        while time.monotonic()<deadline:
            time.sleep(.15)
            if available(base):
                return True
    except (OSError,subprocess.SubprocessError,ValueError):
        pass
    return False


def occupied(slot):
    endpoint = slot / "pulse/native"
    return endpoint.is_symlink() or endpoint.exists()


def start(compat=False):
    if BASE.resolve() != BASE:
        return None
    slots = [BASE / name for name in SLOTS if private(BASE / name)]
    if compat:
        # Provision one separate AAudio slot in an existing private setup.
        slot = BASE / "compat"
        if len(slots) != len(SLOTS):
            return None
        try:
            setup_slot(slot)
        except FileExistsError:
            pass
        slots = [slot] if private(slot) else []

    # Never start a second server over an occupied or stale socket.
    for path in slots:
        if available(path):
            return path.name
    for path in slots:
        if not occupied(path) and launch(path):
            return path.name
    return None


def main(args):
    os.umask(0o077)
    if args == ["--setup"]:
        setup()
        return 0
    if args not in ([], ["--compat"]):
        return 2
    if COOKIE.is_symlink() or not COOKIE.is_file() or COOKIE.stat().st_mode & 0o077:
        sys.exit("A private Termux PulseAudio cookie is required.")
    selected = start(compat=args == ["--compat"])
    if not selected:
        sys.exit("No private Android audio output available. Check setup and the LXQt session on :1.")
    print(selected)
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main(sys.argv[1:]))
    except (OSError, ValueError) as error:
        sys.exit(str(error))
