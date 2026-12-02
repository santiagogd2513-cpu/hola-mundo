#!/usr/bin/env python3
"""Genera source/font.h a partir de una fuente BDF (X11 misc-fixed 8x13,
de dominio publico: "Public domain font.  Share and enjoy.").

Cada letra queda en una celda de 8x16 (la fuente mide 8x13; se centra con 2
filas arriba y 1 abajo), para que la interfaz mida igual que antes.

    python3 tools/gen_font.py assets/misc-fixed-8x13.bdf source/font.h
"""
import sys

# Lo que usa el espanol y lo comun en titulos de YouTube.
WANTED = list(range(0x20, 0x7F)) + list(range(0xA0, 0x100)) + [
    0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2026,
    0x20AC, 0x2122, 0x2190, 0x2191, 0x2192, 0x2193, 0x25B6, 0x25C0,
]
CELL_H, TOP = 16, 2


def parse(path):
    glyphs, ascent = {}, None
    with open(path, encoding="latin-1") as f:
        lines = iter(f.read().splitlines())
    for line in lines:
        if line.startswith("FONT_ASCENT"):
            ascent = int(line.split()[1])
        if not line.startswith("STARTCHAR"):
            continue
        enc = bbx = None
        for line in lines:
            if line.startswith("ENCODING"):
                enc = int(line.split()[1])
            elif line.startswith("BBX"):
                bbx = [int(v) for v in line.split()[1:]]
            elif line == "BITMAP":
                rows = []
                for line in lines:
                    if line == "ENDCHAR":
                        break
                    rows.append(int(line, 16) >> (len(line) * 4 - 8) if len(line) > 2 else int(line, 16))
                glyphs[enc] = (bbx, rows)
                break
    return glyphs, ascent


def main(src, dst):
    glyphs, ascent = parse(src)
    out = []
    points = [p for p in WANTED if p in glyphs]
    for p in points:
        (w, h, xoff, yoff), rows = glyphs[p]
        cell = [0] * CELL_H
        top = ascent - yoff - h
        for i, bits in enumerate(rows):
            r = TOP + top + i
            if 0 <= r < CELL_H:
                cell[r] = (bits >> xoff) & 0xFF if xoff >= 0 else (bits << -xoff) & 0xFF
        out.append((p, cell))
    with open(dst, "w") as f:
        f.write("/* Generado por tools/gen_font.py desde assets/misc-fixed-8x13.bdf.\n"
                " * X11 misc-fixed 8x13 (Markus Kuhn): \"Public domain font.  Share and enjoy.\" */\n")
        f.write("#ifndef XENONCAST_FONT_H\n#define XENONCAST_FONT_H\n\n#include <stdint.h>\n\n")
        f.write(f"#define FONT_GLYPHS {len(out)}\n\n")
        f.write("/* Puntos de codigo Unicode, ordenados (para busqueda binaria). */\n")
        f.write("static const uint16_t font_points[FONT_GLYPHS] = {\n")
        for i in range(0, len(out), 12):
            f.write("\t" + ", ".join(f"0x{p:04X}" for p, _ in out[i:i + 12]) + ",\n")
        f.write("};\n\n/* 16 filas de 8 pixeles por letra (bit 7 = izquierda). */\n")
        f.write("static const uint8_t font_rows[FONT_GLYPHS][16] = {\n")
        for p, cell in out:
            f.write("\t{" + ", ".join(f"0x{b:02X}" for b in cell) + f"}}, /* U+{p:04X} */\n")
        f.write("};\n\n#endif\n")
    print(f"{len(out)} letras -> {dst}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
