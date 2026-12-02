#!/usr/bin/env python3
"""Empaqueta imagenes PNG en archivos .asset de Aurora (dashboard de Xbox 360).

Formato (de AuroraAssetEditor, dominio publico, y de archivos reales de
Aurora): cabecera "RXEA" v1, tabla de 25 entradas (icono, banner, portada,
slot, fondo, 20 capturas) y luego las texturas en DXT5, sin teselar, con los
bytes intercambiados de a pares (orden 8in16), ancho y alto alineados a 128.

    python3 tools/make_aurora_assets.py assets/aurora build/aurora 584E4331

Genera GC<id>.asset (portada 900x600), GL<id>.asset (banner 420x95) y
BK<id>.asset (fondo 1280x720).
"""
import io
import os
import struct
import sys

from PIL import Image

ICON, BANNER, BOXART, SLOT, BACKGROUND = range(5)
HEADER_BYTES = 0x800


def align(v, a):
    return (v + a - 1) // a * a


def dxt5(img, w_pad, h_pad):
    """Textura DXT5 de w_pad x h_pad (la imagen arriba a la izquierda)."""
    canvas = Image.new("RGBA", (w_pad, h_pad), (0, 0, 0, 255))
    canvas.paste(img.convert("RGBA"), (0, 0))
    buf = io.BytesIO()
    canvas.save(buf, format="DDS", pixel_format="DXT5")
    data = buf.getvalue()[128:]              # sin la cabecera DDS
    assert len(data) == w_pad * h_pad, (len(data), w_pad, h_pad)
    swapped = bytearray(data)
    swapped[0::2], swapped[1::2] = data[1::2], data[0::2]   # 8in16
    return bytes(swapped)


def texture_header(w, h, w_pad):
    fetch = [
        ((w_pad // 32) << 22) | 2,            # pitch (en bloques de 32), tipo textura
        0x54,                                 # DXT4_5, endian 8in16
        ((h - 1) << 13) | (w - 1),            # tamaño 2D
        0xD10, 0x0, 0xA00,                    # filtros: los mismos que usa Aurora
    ]
    return struct.pack(">7I6I", 3, 1, 0, 0, 0, 0xFFFF0000, 0xFFFF0000, *fetch)


def write_asset(path, slot, img):
    w, h = img.size
    w_pad, h_pad = align(w, 128), align(h, 128)
    data = dxt5(img, w_pad, h_pad)
    table = bytearray()
    for i in range(25):
        if i == slot:
            table += struct.pack(">III", 0, len(data), 0) + texture_header(w, h, w_pad)
        else:
            table += bytes(64)
    head = struct.pack(">4sII", b"RXEA", 1, len(data)) + struct.pack(">II", 1 << slot, 0) + table
    head += bytes(HEADER_BYTES - len(head))
    with open(path, "wb") as f:
        f.write(head + data)
    print(f"{os.path.basename(path)}: {w}x{h} ({len(head) + len(data)} bytes)")


def main(src, dst, title_id):
    os.makedirs(dst, exist_ok=True)
    jobs = [("GC", BOXART, "xenoncast_portada.png", (900, 600)),
            ("GL", BANNER, "xenoncast_banner.png", (420, 95)),
            ("BK", BACKGROUND, "xenoncast_fondo.png", (1280, 720))]
    for prefix, slot, name, size in jobs:
        img = Image.open(os.path.join(src, name))
        if img.size != size:
            img = img.resize(size, Image.LANCZOS)
        write_asset(os.path.join(dst, f"{prefix}{title_id}.asset"), slot, img)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], sys.argv[3].upper())
