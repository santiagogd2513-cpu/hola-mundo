"""Inspect a GTA V RSC7 resource and list clips in unpacked Xbox 360 version 45 dictionaries."""

import argparse
import hashlib
import json
import struct
from pathlib import Path

CLIP_DICTIONARY_VERSION = 45
SYSTEM_BASE = 0x50000000
PAGE_FIELDS = (
    (27, 1, 1), (26, 1, 2), (25, 1, 4), (24, 1, 8), (17, 127, 16),
    (11, 63, 32), (7, 15, 64), (5, 3, 128), (4, 1, 256),
)


def section_size(flags):
    pages = sum(((flags >> shift) & mask) * weight for shift, mask, weight in PAGE_FIELDS)
    return (512 << (flags & 15)) * pages


def read_header(data):
    if len(data) <= 16 or data[:4] not in (b"RSC7", b"7CSR"):
        raise ValueError("expected an extracted RSC7/7CSR resource with a payload")
    candidates = []
    for endian in (">", "<"):
        version, system, graphics = struct.unpack_from(endian + "III", data, 4)
        flag_version = ((system >> 28) << 4) | (graphics >> 28)
        if version and version == flag_version:
            candidates.append((endian, version, section_size(system) + section_size(graphics),
                               system, graphics))
    if len(candidates) != 1:
        raise ValueError("could not determine byte order from RSC7 version and flags")
    return candidates[0]


def read_console_clips(system):
    def offset(pointer, size):
        start = pointer - SYSTEM_BASE
        if start < 0 or start + size > len(system):
            raise ValueError(f"system pointer outside resource: 0x{pointer:08x}")
        return start

    def at(pointer, fmt):
        layout = struct.Struct(">" + fmt)
        return layout.unpack_from(system, offset(pointer, layout.size))

    buckets, capacity, count = at(SYSTEM_BASE + 0x14, "IHH")
    if not capacity and not count:
        return []
    clips, seen = [], set()
    for entry in at(buckets, f"{capacity}I"):
        while entry:
            if entry in seen or len(clips) >= count:
                raise ValueError("invalid clip bucket chain")
            seen.add(entry)
            clip_hash, clip, entry = at(entry, "III")
            name, length, name_capacity = at(clip + 0x0C, "IHH")
            if not length or length >= name_capacity:
                raise ValueError("invalid clip name length")
            start = offset(name, length + 1)
            if system[start + length] != 0:
                raise ValueError("clip name is missing its terminator")
            label = bytes(system[start:start + length]).decode("ascii")
            clips.append({"hash": f"0x{clip_hash:08x}", "name": label})
    if len(clips) != count:
        raise ValueError(f"clip table declares {count} entries but contains {len(clips)}")
    return clips


def inspect(path):
    data = path.read_bytes()
    endian, version, expected, system, graphics = read_header(data)
    payload = data[16:]
    result = {
        "file": path.name,
        "magic": data[:4].decode("ascii"),
        "byte_order": "big" if endian == ">" else "little",
        "version_field": f"0x{version:08x}",
        "system_flags": f"0x{system:08x}",
        "graphics_flags": f"0x{graphics:08x}",
        "payload_bytes": len(payload),
        "unpacked_bytes": expected,
        "payload_prefix": payload[:16].hex(" "),
        "sha256": hashlib.sha256(data).hexdigest(),
    }
    if endian == ">" and version == CLIP_DICTIONARY_VERSION and len(payload) == expected:
        result["clips"] = read_console_clips(memoryview(payload)[:section_size(system)])
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("resource", type=Path)
    args = parser.parse_args()
    try:
        print(json.dumps(inspect(args.resource), indent=2))
    except (OSError, ValueError) as error:
        parser.exit(1, f"{error}\n")
