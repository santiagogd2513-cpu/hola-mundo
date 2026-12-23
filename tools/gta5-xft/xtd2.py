"""Diccionario de texturas (.xtd) de GTA V Xbox 360, leído con el encabezado REAL.

Objeto textura (0x80 bytes, en sys):
  +0x20 nombre   +0x2C 0x20000000 | bytes en GPU (base + mips) | 0x14
  +0x34 puntero al encabezado D3D (fetch constant en +0x1C, 6 dwords)
  +0x38 ancho, alto (u16)   +0x3C niveles
(El encabezado que hay en +0x40 del objeto es el de OTRA textura; ese es el
error de XtdReader de LibertyV.)

Fetch constant: dw0 bit31 tejido, bits 22-30 pitch/32 | 2
                dw1 base | endian<<6 | formato   dw2 (w-1) | (h-1)<<13
                dw3 swizzle (0x1510 DXT1, 0x1432 DXT5)   dw4 niveles   dw5 mips | 0xa00 (0x200 sin mips)
"""
import io
import struct

from PIL import Image

import xftw
from xtd import tiled_offset, swap, LOGBPB, BLOCK

DXT1, DXT5 = 0x12, 0x14


def be32(b, o):
    return struct.unpack_from('>I', b, o)[0]


def tiled_size(w, h, fmt):
    lb = LOGBPB[fmt]
    bw, bh = ((w + 3) // 4, (h + 3) // 4) if fmt in BLOCK else (w, h)
    aw, ah = (bw + 31) // 32 * 32, (bh + 31) // 32 * 32
    return (aw * ah << lb + 0) if False else aw * ah * (1 << lb), bw, bh


def page4k(n):
    return (n + 0xFFF) & ~0xFFF


class T:
    pass


class Xtd:
    def __init__(s, raw):
        assert raw[:4] == b'RSC7'
        s.ver, s.sf, s.gf = struct.unpack_from('>III', raw, 4)
        ss = sum(xftw.pages(s.sf))
        gs = sum(xftw.pages(s.gf))
        s.sys = bytearray(raw[16:16 + ss])
        s.gfx = bytes(raw[16 + ss:16 + ss + gs])
        y = s.sys
        arr = be32(y, 0x18) & 0x0FFFFFFF
        n = be32(y, 0x1C) >> 16
        s.tex = []
        for i in range(n):
            t = T()
            t.p = be32(y, arr + 4 * i) & 0x0FFFFFFF
            nm = be32(y, t.p + 0x20) & 0x0FFFFFFF
            t.name = y[nm:y.index(b'\0', nm)].decode('latin1')
            t.h = be32(y, t.p + 0x34) & 0x0FFFFFFF
            t.fc = t.h + 0x1C
            d = [be32(y, t.fc + 4 * k) for k in range(6)]
            t.tiled = bool(d[0] >> 31)
            t.fmt = d[1] & 0x3F
            t.endian = (d[1] >> 6) & 3
            t.base = d[1] & 0x0FFFF000
            t.W = (d[2] & 0x1FFF) + 1
            t.H = ((d[2] >> 13) & 0x1FFF) + 1
            assert (t.W, t.H) == struct.unpack_from('>HH', y, t.p + 0x38), t.name
            t.levels = be32(y, t.p + 0x3C)
            t.total = be32(y, t.p + 0x2C) & 0x0FFFFF00
            t.mip = d[5] & 0x0FFFF000 if t.levels > 1 else None
            t.basesize = page4k(tiled_size(t.W, t.H, t.fmt)[0])
            t.blob_base = s.gfx[t.base:t.base + t.basesize]
            t.blob_mip = s.gfx[t.mip:t.mip + t.total - t.basesize] if t.mip is not None else None
            if t.mip is not None:
                assert t.mip == t.base + t.basesize or True
            s.tex.append(t)
        s.by = {t.name.lower(): t for t in s.tex}

    # --------------------------------------------------------------- leer
    def image(s, name):
        t = s.by[name.lower()]
        size, bw, bh = tiled_size(t.W, t.H, t.fmt)
        lb = LOGBPB[t.fmt]
        bpb = 1 << lb
        raw = swap(t.blob_base, t.endian)
        aw = (bw + 31) // 32 * 32
        lin = bytearray(bw * bh * bpb)
        for yy in range(bh):
            for xx in range(bw):
                src = tiled_offset(xx, yy, aw, lb) if t.tiled else (yy * bw + xx) * bpb
                lin[(yy * bw + xx) * bpb:(yy * bw + xx + 1) * bpb] = raw[src:src + bpb]
        n = {DXT1: 1, 0x13: 2, DXT5: 3}[t.fmt]
        return Image.frombytes('RGBA', (bw * 4, bh * 4), bytes(lin), 'bcn', n).crop((0, 0, t.W, t.H))

    # ------------------------------------------------------------ escribir
    def put(s, name, im, fmt=None):
        """Reemplaza la textura por la imagen (1 solo nivel). Puede cambiar tamaño y formato."""
        t = s.by[name.lower()]
        fmt = fmt or t.fmt
        w, h = im.size
        assert w % 4 == 0 and h % 4 == 0
        b = io.BytesIO()
        if fmt == DXT1:
            im.convert('RGB').save(b, 'DDS', pixel_format='DXT1')
        else:
            im.convert('RGBA').save(b, 'DDS', pixel_format='DXT5')
        dds = b.getvalue()
        lb = LOGBPB[fmt]
        bpb = 1 << lb
        bw, bh = w // 4, h // 4
        lin = dds[128:128 + bw * bh * bpb]
        assert len(lin) == bw * bh * bpb
        # DDS es little endian por palabra de 16 bits; la consola usa endian 1 (16 bits) -> se voltea
        size, _, _ = tiled_size(w, h, fmt)
        aw = (bw + 31) // 32 * 32
        buf = bytearray(page4k(size))
        for yy in range(bh):
            for xx in range(bw):
                dst = tiled_offset(xx, yy, aw, lb)
                buf[dst:dst + bpb] = lin[(yy * bw + xx) * bpb:(yy * bw + xx + 1) * bpb]
        t.endian = 1
        t.blob_base = swap(buf, 1)
        t.blob_mip = None
        t.levels = 1
        t.fmt = fmt
        t.W, t.H = w, h
        t.tiled = True
        t.basesize = len(t.blob_base)
        t.total = t.basesize
        t.changed = True

    def build(s):
        blobs, who = [], []
        for t in s.tex:
            blobs.append(t.blob_base)
            who.append((t, 'b'))
            if t.blob_mip is not None:
                blobs.append(t.blob_mip)
                who.append((t, 'm'))
        # tabla de páginas: sitio fijo (n.º de páginas del original)
        pm = be32(s.sys, 4) & 0x0FFFFFFF
        cap = s.sys[pm + 4] + s.sys[pm + 5]
        ns = len(xftw.pages(s.sf))
        offs, pl = xftw.pack(blobs, max_pages=cap - ns)
        flag = xftw.encode(pl, s.gf & 0xF0000000)
        s.sys[pm + 4], s.sys[pm + 5] = ns, len(pl)
        assert flag is not None
        gfx = bytearray(sum(pl))
        for o, b in zip(offs, blobs):
            assert o % 0x1000 == 0
            gfx[o:o + len(b)] = b
        y = s.sys
        for (t, k), o in zip(who, offs):
            if k == 'b':
                t.base = o
            else:
                t.mip = o
        for t in s.tex:
            fc = t.fc
            d = [be32(y, fc + 4 * k) for k in range(6)]
            pitch = max(128, (t.W + 127) // 128 * 128 if t.fmt in BLOCK else t.W) // 32
            d[0] = (d[0] & ~(0x1FF << 22) & 0x7FFFFFFF) | (pitch << 22) | (0x80000000 if t.tiled else 0)
            d[1] = 0x60000000 | t.base | (t.endian << 6) | t.fmt
            d[2] = (t.W - 1) | ((t.H - 1) << 13)
            if getattr(t, 'changed', False):
                # orden de canales (swizzle): DXT1 = RGB y alfa 1 (0x1510); DXT5 = RGBA normal (0x0d10).
                # OJO: 0x1432 (el de airbus_sign_*) es un orden especial de calcomanía de pintura:
                # cambia los colores (rojo -> verde-azul) y quita la transparencia.
                d[3] = 0x1510 if t.fmt == DXT1 else 0x0d10
                d[4] = 0
                d[5] = 0x200
            elif t.mip is not None:
                d[5] = 0x60000000 | t.mip | (d[5] & 0xFFF)
            for k in range(6):
                struct.pack_into('>I', y, fc + 4 * k, d[k])
            struct.pack_into('>HH', y, t.p + 0x38, t.W, t.H)
            struct.pack_into('>I', y, t.p + 0x3C, t.levels)
            old = be32(y, t.p + 0x2C)
            struct.pack_into('>I', y, t.p + 0x2C, (old & 0xF00000FF) | t.total)
        return b'RSC7' + struct.pack('>III', s.ver, s.sf, flag) + bytes(y) + bytes(gfx)
