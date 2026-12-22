"""Check the Android 11+ resource table requirement on the final signed APK."""
import struct
import sys
import zipfile


def check_resources(path):
    with open(path, "rb") as raw, zipfile.ZipFile(raw) as apk:
        if apk.namelist().count("resources.arsc") != 1:
            raise ValueError("Expected one resources.arsc")
        entry = apk.getinfo("resources.arsc")
        if entry.compress_type != zipfile.ZIP_STORED:
            raise ValueError("resources.arsc must be uncompressed")
        # Use the local ZIP header. Its extra field may differ from the directory.
        raw.seek(entry.header_offset + 26)
        name_len, extra_len = struct.unpack("<HH", raw.read(4))
        offset = raw.tell() + name_len + extra_len
        if offset % 4:
            raise ValueError(f"Unaligned resources.arsc at byte {offset}")
        return offset


if __name__ == "__main__":
    print("Aligned resources.arsc at byte", check_resources(sys.argv[1]))
