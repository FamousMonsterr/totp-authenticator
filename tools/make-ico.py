"""Packs PNG images into a .ico file. Usage: python3 make-ico.py output.ico one.png other.png ..."""

import struct
import sys
from pathlib import Path

output, sources = sys.argv[1], sys.argv[2:]
images = [Path(source).read_bytes() for source in sources]

header = struct.pack("<HHH", 0, 1, len(images))
offset = len(header) + 16 * len(images)
entries = b""
for data in images:
    width, height = struct.unpack(">II", data[16:24])
    entries += struct.pack("<BBBBHHII", width % 256, height % 256, 0, 0, 1, 32, len(data), offset)
    offset += len(data)

Path(output).write_bytes(header + entries + b"".join(images))
