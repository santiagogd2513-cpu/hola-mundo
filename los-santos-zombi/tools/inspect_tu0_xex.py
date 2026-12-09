"""Read the identity of a local XEX2 from its execution metadata."""
import hashlib
import json
import struct
import sys
from pathlib import Path

XEX_EXECUTION_INFO = 0x00040006
GTA5_TITLE_ID = 0x545408A7


def inspect(path: Path) -> dict:
    data = path.read_bytes()
    if len(data) < 24:
        raise ValueError("Encabezado XEX2 incompleto")
    magic, flags, image, _, _, count = struct.unpack_from(">4s5I", data)
    header_end = 24 + count * 8
    if magic != b"XEX2" or not (header_end <= image <= len(data)):
        raise ValueError("Encabezado XEX2 inválido")
    execution_offsets = [
        value for key, value in struct.iter_unpack(">II", data[24:header_end])
        if key == XEX_EXECUTION_INFO
    ]
    if len(execution_offsets) != 1 or not header_end <= execution_offsets[0] <= image - 24:
        raise ValueError("Falta un identificador de ejecución válido")
    media, version, base, title, _, _, disc, discs, _ = struct.unpack_from(
        ">4I4BI", data, execution_offsets[0]
    )
    return {
        "title_id": f"{title:08X}",
        "media_id": f"{media:08X}",
        "version": f"{version:08X}",
        "base_version": f"{base:08X}",
        "disc": disc,
        "disc_count": discs,
        "base_game_candidate": bool(
            flags & 1 and title == GTA5_TITLE_ID and version == base
            and (discs <= 1 or disc != 1)
        ),
        "sha256": hashlib.sha256(data).hexdigest(),
    }


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("Uso: python3 tools/inspect_tu0_xex.py /ruta/default.xex")
    try:
        print(json.dumps(inspect(Path(sys.argv[1])), indent=2))
    except (OSError, ValueError) as error:
        sys.exit(str(error))
