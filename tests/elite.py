"""Offline route tests with synthetic Linux error queue data."""

import importlib.util
import ipaddress
from pathlib import Path
import socket
import struct
import tempfile
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("routes", "local/elite/routes.py")
routes = importlib.util.module_from_spec(spec)
spec.loader.exec_module(routes)
interface = ipaddress.IPv4Interface("192.168.7.33/24")
router = ipaddress.IPv4Address("192.168.7.254")
active = ("wlan0", interface)


def event(address, origin=2, kind=11, code=0):
    data = struct.pack("=IBBBBIIHH4s8x", 113, origin, kind, code, 0, 0, 0,
                       socket.AF_INET, 0, ipaddress.IPv4Address(address).packed)
    return socket.IPPROTO_IP, routes.IP_RECVERR, data


assert routes.first_hop([event(router)], interface) == router
for message in [event("192.168.8.1"), event("192.168.7.255"), event(interface.ip),
                event("192.168.7.0"), event(router, origin=1), event(router, kind=3),
                event(router, code=1), (0, routes.IP_RECVERR, b""), (0, 0, event(router)[2])]:
    assert routes.first_hop([message], interface) is None
assert routes.gateway("tun0", interface) is None
assert routes.gateway("wlan0", ipaddress.IPv4Interface("203.0.113.1/24")) is None

with tempfile.TemporaryDirectory() as tmp, patch.object(routes, "active", return_value=active):
    folder = Path(tmp).resolve()
    table = folder / "route"
    table.touch()
    with patch.object(routes, "gateway", return_value=router):
        assert routes.update(folder)
    data = table.read_text()
    assert data.splitlines()[1].split()[:4] == ["wlan0", "00000000", "FE07A8C0", "0003"]
    assert data.splitlines()[2].split()[1:4] == ["0007A8C0", "00000000", "0001"]
    assert routes.current(data)
    assert not routes.current(data.replace("FE07A8C0", "FE08A8C0"))
    assert not routes.current("")
    with patch.object(routes, "gateway", side_effect=OSError):
        assert not routes.update(folder)
        assert not routes.current(table.read_text())
        assert "FE07A8C0" not in table.read_text()
    table.rename(folder / "real")
    table.symlink_to(folder / "real")
    try:
        routes.update(folder)
    except ValueError:
        pass
    else:
        raise AssertionError("Replaced a symlink")
print("Elite IPv4 route snapshot and gateway validation OK")
