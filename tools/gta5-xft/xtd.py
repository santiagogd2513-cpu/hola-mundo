"""Piezas básicas de texturas de Xbox 360: orden de bloques (tiling) y volteo de bytes."""
BLOCK = {0x12, 0x13, 0x14, 0x31, 0x3a, 0x3b}
LOGBPB = {0x12: 3, 0x3a: 3, 0x3b: 3, 0x13: 4, 0x14: 4, 0x31: 4, 0x06: 2, 0x04: 1, 0x0f: 1, 0x03: 1, 0x0a: 1, 0x02: 0}
FMT = {0x12: 'DXT1', 0x13: 'DXT3', 0x14: 'DXT5', 0x31: 'DXN', 0x3a: 'DXT3A', 0x3b: 'DXT5A', 0x06: '8888', 0x02: '8'}


def tiled_offset(x, y, aw, lb):
    macro = ((x >> 5) + (y >> 5) * (aw >> 5)) << (lb + 7)
    micro = ((x & 7) + ((y & 0xE) << 2)) << lb
    off = macro + ((micro & ~0xF) << 1) + (micro & 0xF) + ((y & 1) << 4)
    return (((off & ~0x1FF) << 3) + ((y & 16) << 7) + ((off & 0x1C0) << 2) +
            (((((y & 8) >> 2) + (x >> 3)) & 3) << 6) + (off & 0x3F))


def swap(d, endian):
    b = bytearray(d)
    if endian == 1:
        n = len(b) & ~1
        b[0:n:2], b[1:n:2] = d[1:n:2], d[0:n:2]
    elif endian == 2:
        n = len(b) & ~3
        for k in range(4):
            b[k:n:4] = d[3 - k:n:4]
    elif endian == 3:
        n = len(b) & ~3
        for k in range(4):
            b[k:n:4] = d[k ^ 2:n:4]
    return b
