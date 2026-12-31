"""Escritor de fragmentos (.xft) y drawables de GTA V Xbox 360 (RSC7 v160).

Idea: la parte de sistema (estructuras) NO se mueve; solo se cambian
campos en su sitio. La parte gráfica (vértices + índices) se rearma
completa, empacada como lo hace RAGE: bloques de mayor a menor, cada uno
en la primera página donde quepa (alineado a 16).

Campos que apuntan a la parte gráfica (todos 0x6xxxxxxx):
  geometría +0x40           datos de vértices
  buffer de vértices +0x08  datos      +0x10 datos (copia)
                     +0x38  constante de lectura GPU: dir|3, sig: (tam/4)<<2|...
  buffer de índices  +0x08  datos      +0x28 dir, +0x2C tamaño en bytes
"""
import struct

BASE = 8192


def pages(flag):
    """Lista de tamaños de página, de mayor a menor, como las arma RAGE."""
    f = flag & 0x0FFFFFFF
    b = BASE << (f & 0xF)
    out = []
    out += [b * 16] * ((f >> 4) & 1)
    out += [b * 8] * ((f >> 5) & 3)
    out += [b * 4] * ((f >> 7) & 0xF)
    out += [b * 2] * ((f >> 11) & 0x3F)
    out += [b] * ((f >> 17) & 0x7F)
    for i in range(4):
        if (f >> (24 + i)) & 1:
            out.append(b >> (1 + i))
    return out


def encode(sizes, keep_hi=0):
    """Tamaños de página -> bandera. Devuelve None si no se puede."""
    if not sizes:
        return keep_hi
    for sh in range(16):
        b = BASE << sh
        cnt = {}
        ok = True
        for s in sizes:
            if s % (b >> 4) or s > b * 16:
                ok = False
                break
            cnt[s] = cnt.get(s, 0) + 1
        if not ok:
            continue
        lim = {b * 16: (4, 1), b * 8: (5, 3), b * 4: (7, 15), b * 2: (11, 63), b: (17, 127),
               b >> 1: (24, 1), b >> 2: (25, 1), b >> 3: (26, 1), b >> 4: (27, 1)}
        f = sh
        for s, n in cnt.items():
            if s not in lim or n > lim[s][1]:
                ok = False
                break
            f |= n << lim[s][0]
        if ok and sorted(sizes, reverse=True) == pages(f):
            return f | keep_hi
    return None


def pack(blobs, page_list=None, max_pages=None):
    """Empaca bloques (bytes) en páginas. Devuelve (offsets, page_list).

    Con page_list fija se usa esa (para reproducir un archivo original).
    Sin ella, se eligen páginas: la menor potencia de 2 que alcance.
    """
    order = sorted(range(len(blobs)), key=lambda i: (-len(blobs[i]), -i))  # empates: el último primero, como RAGE
    if page_list is not None:
        free = [0] * len(page_list)
        place = {}
        for i in order:
            n = len(blobs[i])
            for p, size in enumerate(page_list):
                o = (free[p] + 15) & ~15
                if o + n <= size:
                    place[i] = (p, o)
                    free[p] = o + n
                    break
            else:
                return None
        starts = [sum(page_list[:p]) for p in range(len(page_list))]
        return [starts[place[i][0]] + place[i][1] for i in range(len(blobs))], page_list
    best = None
    for sh in range(8):
        b = BASE << sh
        if blobs and max(len(x) for x in blobs) > b * 16:
            continue
        sizes, free, place = [], [], {}
        for i in order:
            n = len(blobs[i])
            for p in range(len(sizes)):
                o = (free[p] + 15) & ~15
                if o + n <= sizes[p]:
                    place[i] = (p, o)
                    free[p] = o + n
                    break
            else:
                s = b
                while s < n:
                    s *= 2
                sizes.append(s)
                free.append(n)
                place[i] = (len(sizes) - 1, 0)
        # páginas de mayor a menor (orden estable)
        idx = sorted(range(len(sizes)), key=lambda p: -sizes[p])
        pl = [sizes[p] for p in idx]
        if encode(pl) is None or (max_pages is not None and len(pl) > max_pages):
            continue
        starts = {}
        acc = 0
        for p in idx:
            starts[p] = acc
            acc += sizes[p]
        offs = [starts[place[i][0]] + place[i][1] for i in range(len(blobs))]
        if best is None or acc < best[0]:
            best = (acc, offs, pl)
    return best[1], best[2]


class Res:
    def __init__(s, data):
        s.magic = data[:4]
        s.ver, s.sf, s.gf = struct.unpack('>III', data[4:16])
        ss = sum(pages(s.sf))
        gs = sum(pages(s.gf))
        s.sys = bytearray(data[16:16 + ss])
        s.gfx = bytes(data[16 + ss:16 + ss + gs])
        assert len(data) == 16 + ss + gs, 'tamaño no cuadra'

    # lectura
    def u32(s, o): return struct.unpack_from('>I', s.sys, o)[0]
    def u16(s, o): return struct.unpack_from('>H', s.sys, o)[0]
    def w32(s, o, v): struct.pack_into('>I', s.sys, o, v)
    def w16(s, o, v): struct.pack_into('>H', s.sys, o, v)

    def ptr(s, o):
        v = s.u32(o)
        return v & 0x0FFFFFFF if (v >> 28) == 5 else None

    def gptr(s, o):
        v = s.u32(o)
        return v & 0x0FFFFFFF if (v >> 28) == 6 else None

    def build(s):
        return s.magic + struct.pack('>III', s.ver, s.sf, s.gf) + bytes(s.sys) + s.gfx


class Geometry:
    """Una geometría con sus dos buffers."""

    def __init__(s, r, g):
        s.r, s.g = r, g
        s.vb = r.ptr(g + 0x0C)
        s.ib = r.ptr(g + 0x1C)
        s.decl = r.ptr(s.vb + 0x18)
        s.stride = r.u16(s.vb + 4)
        s.vcount = r.u32(s.vb + 0x0C)
        s.icount = r.u32(s.ib + 4)
        va, ia = r.gptr(s.vb + 8), r.gptr(s.ib + 8)
        s.orig = (va, ia)
        s.vdata = r.gfx[va:va + s.vcount * s.stride]
        s.idata = r.gfx[ia:ia + s.icount * 2]
        s.check()

    def check(s):
        r, g, vb, ib = s.r, s.g, s.vb, s.ib
        va = r.gptr(vb + 8)
        assert r.gptr(vb + 0x10) == va and r.gptr(g + 0x40) == va, hex(g)
        assert r.u32(vb + 0x38) == (0x60000000 | va | 3), hex(vb)
        assert r.u32(vb + 0x3C) == 0x10000000 | (len(s.vdata) & ~3) | 2, hex(vb)
        assert r.u16(g + 0x34) == s.vcount and r.u32(g + 0x2C) == s.icount, hex(g)
        assert r.u32(g + 0x30) == s.icount // 3, hex(g)
        assert r.sys[g + 0x3C] == s.stride, hex(g)
        ia = r.gptr(ib + 8)
        assert r.u32(ib + 0x28) == 0x60000000 | ia and r.u32(ib + 0x2C) == len(s.idata), hex(ib)

    def set_mesh(s, vdata, idata):
        assert len(vdata) % s.stride == 0 and len(idata) % 6 == 0
        s.vdata, s.idata = bytes(vdata), bytes(idata)
        s.vcount = len(vdata) // s.stride
        s.icount = len(idata) // 2
        assert s.vcount <= 0xFFFF

    def write(s, va, ia):
        r, g, vb, ib = s.r, s.g, s.vb, s.ib
        r.w32(g + 0x40, 0x60000000 | va)
        r.w32(g + 0x2C, s.icount)
        r.w32(g + 0x30, s.icount // 3)
        r.w16(g + 0x34, s.vcount)
        r.w32(vb + 8, 0x60000000 | va)
        r.w32(vb + 0x0C, s.vcount)
        r.w32(vb + 0x10, 0x60000000 | va)
        r.w32(vb + 0x38, 0x60000000 | va | 3)
        r.w32(vb + 0x3C, 0x10000000 | (len(s.vdata) & ~3) | 2)
        r.w32(ib + 4, s.icount)
        r.w32(ib + 8, 0x60000000 | ia)
        r.w32(ib + 0x28, 0x60000000 | ia)
        r.w32(ib + 0x2C, len(s.idata))


def lods(r, d):
    out = []
    for off in (0x40, 0x44, 0x48, 0x4C):
        l = r.ptr(d + off)
        models = []
        if l is not None:
            arr = r.ptr(l)
            for i in range(r.u16(l + 4)):
                m = r.ptr(arr + 4 * i)
                ga = r.ptr(m + 4)
                models.append((m, [Geometry(r, r.ptr(ga + 4 * j)) for j in range(r.u16(m + 8))]))
        out.append(models)
    return out


DRAWABLE_TYPE = 0xECE18900


def drawables(r):
    return [o for o in range(0, len(r.sys), 16) if r.u32(o) == DRAWABLE_TYPE]


class Fragment:
    def __init__(s, data):
        s.r = Res(data)
        s.geos = []
        s.tree = {}
        for d in drawables(s.r):
            t = lods(s.r, d)
            if any(t):
                s.tree[d] = t
                for L in t:
                    for m, gs in L:
                        s.geos += gs

    def build(s, same_pages=False, keep=False):
        """keep=True: cada bloque en su sitio original (solo para probar)."""
        r = s.r
        blobs = []
        for g in s.geos:
            blobs += [g.vdata, g.idata]
        if keep:
            res = ([o for g in s.geos for o in g.orig], pages(r.gf))
        else:
            res = pack(blobs, pages(r.gf) if same_pages else None)
        if res is None:
            raise ValueError('no cabe en las páginas originales')
        offs, pl = res
        size = sum(pl)
        gfx = bytearray(size)
        for b, o in zip(blobs, offs):
            gfx[o:o + len(b)] = b
        for k, g in enumerate(s.geos):
            g.write(offs[2 * k], offs[2 * k + 1])
        r.gfx = bytes(gfx)
        r.gf = encode(pl, r.gf & 0xF0000000)
        return r.build()


if __name__ == '__main__':
    import sys
    for fn in sys.argv[1:]:
        raw = open(fn, 'rb').read()
        f = Fragment(raw)
        print(fn, len(f.geos), 'geometrías;',
              'idéntico dejando cada bloque en su sitio:', Fragment(raw).build(keep=True) == raw,
              '| idéntico reempacando:', Fragment(raw).build(same_pages=True) == raw)
        f2 = Fragment(raw)
        new = f2.build()
        f3 = Fragment(new)
        eq = all(a.vdata == b.vdata and a.idata == b.idata for a, b in zip(f.geos, f3.geos))
        print('  empacado propio:', len(raw), '->', len(new), 'bytes; mallas iguales al releer:', eq)
