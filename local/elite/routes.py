"""Generate a private IPv4 route snapshot for Wine in an Android PRoot."""

import array
import fcntl
import ipaddress
import os
from pathlib import Path
import re
import select
import socket
import stat
import struct
import sys
import tempfile

TARGET = ("1.1.1.1", 53)
IP_RECVERR = getattr(socket, "IP_RECVERR", 11)  # Linux
PRIVATE = tuple(map(ipaddress.IPv4Network, ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")))
HEADER = "Iface\tDestination\tGateway\tFlags\tRefCnt\tUse\tMetric\tMask\tMTU\tWindow\tIRTT\n"


def interfaces(sock):
    try:
        return [name for _, name in socket.if_nameindex()]
    except OSError:
        # Some Android builds deny netlink. SIOCGIFCONF uses 40-byte
        # ifreq records on the target Linux LP64 ABI.
        if struct.calcsize("P") != 8:
            raise
        buf = array.array("B", bytes(40 * 128))
        info = struct.pack("iP", len(buf), buf.buffer_info()[0])
        used = struct.unpack_from("i", fcntl.ioctl(sock, 0x8912, info))[0]
        if not 0 < used < len(buf) or used % 40:
            raise
        return [buf[i:i + 16].tobytes().split(b"\0")[0].decode("ascii", "replace")
                for i in range(0, used, 40)]


def active():
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
        sock.connect(TARGET)  # Route selection only.
        local = ipaddress.IPv4Address(sock.getsockname()[0])
        if local.is_loopback or local.is_unspecified:
            raise ValueError("No outbound address")
        for name in interfaces(sock):
            if not re.fullmatch(r"[a-zA-Z0-9_.-]{1,15}", name) or name == "lo":
                continue
            request = struct.pack("256s", name.encode("ascii"))

            def get(cmd):
                return fcntl.ioctl(sock, cmd, request)

            try:
                if not struct.unpack_from("H", get(0x8913), 16)[0] & 1:
                    continue
                if get(0x8915)[20:24] != local.packed:
                    continue
                mask = socket.inet_ntoa(get(0x891b)[20:24])
                return name, ipaddress.IPv4Interface((local, mask))
            except OSError:
                continue
    raise OSError("No matching interface")


def first_hop(messages, interface):
    for level, kind, data in messages:
        if level != socket.IPPROTO_IP or kind != IP_RECVERR or len(data) < 32:
            continue
        # Linux sock_extended_err followed by sockaddr_in. Accept only ICMP
        # time exceeded in transit for this socket on the selected network.
        if data[4:7] != bytes((2, 11, 0)) or struct.unpack_from("H", data, 16)[0] != socket.AF_INET:
            continue
        hop = ipaddress.IPv4Address(data[20:24])
        net = interface.network
        if hop in net and hop not in (interface.ip, net.network_address, net.broadcast_address):
            return hop
    return None


def gateway(name, interface):
    if name != "wlan0" or not any(interface.network.subnet_of(net) for net in PRIVATE):
        return None
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
        sock.setsockopt(socket.IPPROTO_IP, IP_RECVERR, 1)
        sock.setsockopt(socket.IPPROTO_IP, socket.IP_TTL, 1)
        sock.connect(TARGET)
        if sock.getsockname()[0] != str(interface.ip):
            raise OSError("Network changed")
        sock.send(b"")
        poll = select.poll()
        poll.register(sock, select.POLLERR)
        if poll.poll(1100):
            return first_hop(sock.recvmsg(1, 256, socket.MSG_ERRQUEUE | socket.MSG_DONTWAIT)[1], interface)
    return None


def listing(name, interface, hop=None):
    if not re.fullmatch(r"[a-zA-Z0-9_.-]{1,15}", name):
        raise ValueError("Invalid interface")
    net = interface.network
    if hop is not None and (hop not in net or hop in (net.network_address, net.broadcast_address, interface.ip)):
        raise ValueError("Invalid gateway")

    def little(address):
        return int.from_bytes(address.packed, "little")

    def row(dest=0, mask=0, via=0):
        flags = 3 if via else 1  # RTF_UP and optionally RTF_GATEWAY
        return f"{name}\t{dest:08X}\t{via:08X}\t{flags:04X}\t0\t0\t1\t{mask:08X}\t0\t0\t0\n"

    text = HEADER + row(via=little(hop) if hop else 0)
    if net.prefixlen:
        text += row(little(net.network_address), little(net.netmask))
    return text


def current(text):
    """Check the selected subnet and stored hop without sending another probe."""
    name, interface = active()
    try:
        field = text.splitlines()[1].split()[2]
        hop = ipaddress.IPv4Address(bytes.fromhex(field)[::-1])
        return not hop.is_unspecified and text == listing(name, interface, hop)
    except (ValueError, IndexError):
        return False


def update(folder):
    folder = Path(folder)
    if not folder.is_dir() or folder.resolve() != folder or folder.stat().st_mode & 0o077:
        raise ValueError("Use an absolute private directory")
    table = folder / "route"
    info = table.lstat()
    if not stat.S_ISREG(info.st_mode) or info.st_nlink != 1:
        raise ValueError("Expected a regular route file")
    name, interface = active()
    try:
        hop = gateway(name, interface)
    except (OSError, AttributeError):
        hop = None
    if active() != (name, interface):
        raise OSError("Network changed during discovery")
    data = listing(name, interface, hop)
    with tempfile.NamedTemporaryFile(mode="w", dir=folder, delete=False) as out:
        out.write(data)
    os.replace(out.name, table)
    return hop is not None


if __name__ == "__main__":
    os.umask(0o077)
    try:
        if len(sys.argv) != 2:
            raise ValueError("Expected one directory")
        if not update(sys.argv[1]):
            print("No verified IPv4 gateway. Elite online play may be unavailable.", file=sys.stderr)
    except (OSError, ValueError):
        sys.exit("Unable to refresh the private route snapshot. Check the Wi-Fi connection.")
