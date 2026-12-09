"""Lee las animaciones de un diccionario de clips de Xbox 360 (RSC7 versión 45, sin comprimir).

El formato de las secuencias es el mismo que el de PC (documentado por CodeWalker, licencia MIT), pero en big endian:
los campos van en big endian y los flujos de bits se leen por palabras de 32 bits big endian, bit 0 = el menos
significativo de cada palabra.

    python3 tools/ycd360.py <archivo.xcd> [nombre_del_clip]
"""

import math
import struct
import sys
from pathlib import Path

BASE = 0x50000000

STATIC_QUAT, STATIC_VEC3, STATIC_FLOAT, RAW_FLOAT, QUANT_FLOAT, INDIRECT_QUANT, LINEAR_FLOAT, CACHED_Q1, CACHED_Q2 = range(9)
TYPE_NAMES = ['StaticQuat', 'StaticVec3', 'StaticFloat', 'RawFloat', 'QuantizeFloat', 'IndirectQuantizeFloat',
              'LinearFloat', 'CachedQuat1', 'CachedQuat2']


class Bits:
    """Flujo de bits sobre palabras de 32 bits big endian."""

    def __init__(self, data):
        self.data = data

    def get(self, bit, n):
        out = 0
        for k in range(n):
            b = bit + k
            byte = (b // 32) * 4 + 3 - (b % 32) // 8
            if byte < len(self.data) and (self.data[byte] >> (b % 8)) & 1:
                out |= 1 << k
        return out


class Channel:
    def __init__(self, ctype, seq, index):
        self.type, self.seq, self.index = ctype, seq, index
        self.values = None
        self.frame_bits = 0


def parse_sequence(seqdata):
    """seqdata empieza en la cabecera de 0x20 bytes de la secuencia."""
    (h, data_len, _, frame_offset, root_refs_offset, _, num_frames, frame_length, _, _, chunk_size,
     root_counts) = struct.unpack_from('>IIIIIHHHHHBB', seqdata, 0)
    data = seqdata[0x20:0x20 + data_len]
    bits = Bits(data)
    u32 = lambda o: struct.unpack_from('>I', data, o)[0]
    i32 = lambda o: struct.unpack_from('>i', data, o)[0]
    f32 = lambda o: struct.unpack_from('>f', data, o)[0]
    list_off = frame_offset + frame_length * num_frames
    item_off = list_off + 9 * 2
    pos = 0
    channels = []
    by_type = []
    for t in range(9):
        count = struct.unpack_from('>H', data, list_off + 2 * t)[0]
        this = []
        for c in range(count):
            item = struct.unpack_from('>H', data, item_off)[0]
            item_off += 2
            ch = Channel(t, item >> 2, item & 3)
            if t == STATIC_FLOAT:
                ch.value = f32(pos); pos += 4
            elif t == STATIC_VEC3:
                ch.value = (f32(pos), f32(pos + 4), f32(pos + 8)); pos += 12
            elif t == STATIC_QUAT:
                x, y, z = f32(pos), f32(pos + 4), f32(pos + 8); pos += 12
                ch.value = (x, y, z, math.sqrt(max(0.0, 1 - x * x - y * y - z * z)))
            elif t == RAW_FLOAT:
                ch.frame_bits = 32
            elif t == QUANT_FLOAT:
                ch.value_bits, ch.quantum, ch.offset = i32(pos), f32(pos + 4), f32(pos + 8); pos += 12
                ch.frame_bits = ch.value_bits
            elif t == INDIRECT_QUANT:
                fb, vb, ni, q, o = i32(pos), i32(pos + 4), i32(pos + 8), f32(pos + 12), f32(pos + 16); pos += 20
                n = min((ni * 32) // vb, (1 << fb) - 1)
                ch.table = [bits.get(pos * 8 + k * vb, vb) * q + o for k in range(n)]
                pos += ni * 4
                ch.frame_bits = fb
            elif t == LINEAR_FLOAT:
                ni, counts, q, o = i32(pos), i32(pos + 4), f32(pos + 8), f32(pos + 12)
                start = (pos + 16) * 8
                c1, c2, c3 = counts & 0xFF, (counts >> 8) & 0xFF, (counts >> 16) & 0xFF
                nchunks = (chunk_size + num_frames - 1) // chunk_size
                delta_base = start + nchunks * (c1 + c2)
                offs = [bits.get(start + k * c1, c1) if c1 else 0 for k in range(nchunks)]
                vals = [bits.get(start + nchunks * c1 + k * c2, c2) if c2 else 0 for k in range(nchunks)]
                out = [0.0] * num_frames
                limit = len(data) * 8
                for k in range(nchunks):
                    bp = offs[k] + delta_base
                    value, inc = vals[k], 0
                    for j in range(chunk_size):
                        f = k * chunk_size + j
                        if f >= num_frames:
                            break
                        out[f] = value * q + o
                        if j + 1 >= chunk_size:
                            break
                        delta = bits.get(bp, c3) if c3 else 0
                        bp += c3
                        so = bp
                        while True:
                            b = bits.get(bp, 1); bp += 1
                            if b or bp >= limit:
                                break
                        delta |= (bp - so - 1) << c3
                        if delta:
                            if bits.get(bp, 1):
                                delta = -delta
                            bp += 1
                        inc += delta
                        value += inc
                ch.values = out
                pos += ni * 4
            elif t in (CACHED_Q1, CACHED_Q2):
                ch.quat_index = ch.index
                ch.index = 3 if t == CACHED_Q1 else 4
            this.append(ch)
            channels.append(ch)
        if count % 4:
            item_off += (4 - count % 4) * 2
        by_type.append(this)
    # datos por cuadro
    for ch in channels:
        if ch.type in (RAW_FLOAT, QUANT_FLOAT, INDIRECT_QUANT):
            ch.values = [0.0] * num_frames
    for f in range(num_frames):
        bp = (frame_offset + frame_length * f) * 8
        for t in range(9):
            for ch in by_type[t]:
                if ch.type == RAW_FLOAT:
                    ch.values[f] = struct.unpack('>f', struct.pack('>I', bits.get(bp, 32)))[0]
                elif ch.type == QUANT_FLOAT:
                    ch.values[f] = bits.get(bp, ch.value_bits) * ch.quantum + ch.offset
                elif ch.type == INDIRECT_QUANT:
                    idx = bits.get(bp, ch.frame_bits)
                    ch.values[f] = ch.table[idx] if idx < len(ch.table) else ch.table[-1]
                bp += ch.frame_bits
    nseq = max(c.seq for c in channels) + 1 if channels else 0
    seqs = [dict() for _ in range(nseq)]
    for ch in channels:
        seqs[ch.seq][ch.index] = ch
    return {'hash': h, 'frames': num_frames, 'frame_length': frame_length, 'chunk_size': chunk_size,
            'root_counts': root_counts, 'channels': channels, 'tracks': seqs}


def channel_value(ch, f):
    if ch.type == STATIC_FLOAT:
        return ch.value
    return ch.values[f % len(ch.values)]


def evaluate(track, f):
    """Devuelve un vector de 3 o 4 componentes para el cuadro f."""
    chans = [track[i] for i in sorted(track)]
    cq = next((c for c in chans if c.type in (CACHED_Q1, CACHED_Q2)), None)
    if cq is not None:
        xyz = [channel_value(track[i], f) for i in range(3)]
        w = math.sqrt(max(0.0, 1 - sum(v * v for v in xyz)))
        q = xyz[:]
        q.insert(cq.quat_index, w)
        return q
    out = []
    for c in chans:
        if c.type in (STATIC_VEC3, STATIC_QUAT):
            out.extend(c.value)
        else:
            out.append(channel_value(c, f))
    return out


class Dictionary:
    def __init__(self, raw):
        if raw[:4] != b'RSC7':
            raise ValueError('no es un recurso RSC7')
        self.d = raw[16:]

    def u32(self, p, o=0):
        return struct.unpack_from('>I', self.d, p - BASE + o)[0]

    def clips(self):
        bk, cap = self.u32(BASE + 0x14), self.u32(BASE + 0x18) >> 16
        out = {}
        for i in range(cap):
            e = self.u32(bk + 4 * i)
            while e:
                _, clip, e = struct.unpack_from('>III', self.d, e - BASE)
                name_p = self.u32(clip, 0x0C)
                s = name_p - BASE
                out[self.d[s:self.d.index(b'\0', s)].decode()] = clip
        return out

    def clip_animations(self, clip):
        ctype = self.u32(clip, 8)
        if ctype == 1:  # una sola animación
            return [(0.0, 0.0, 1.0, self.u32(clip, 0x28))]
        arr, n = self.u32(clip, 0x28), self.u32(clip, 0x2C) >> 16
        return [struct.unpack_from('>fffI', self.d, arr - BASE + 16 * i) for i in range(n)]

    def animation(self, anim):
        frames = self.u32(anim, 0x0C) >> 16
        duration = struct.unpack_from('>f', self.d, anim - BASE + 0x10)[0]
        seql, nseq = self.u32(anim, 0x2C), self.u32(anim, 0x30) >> 16
        bones_p, nb = self.u32(anim, 0x34), self.u32(anim, 0x38) >> 16
        bones = [struct.unpack_from('>HBB', self.d, bones_p - BASE + 4 * i) for i in range(nb)]
        seqs = []
        for i in range(nseq):
            sp = self.u32(seql + 4 * i)
            seqs.append(parse_sequence(self.d[sp - BASE:]))
        return {'frames': frames, 'duration': duration, 'bones': bones, 'sequences': seqs}


# ---------------------------------------------------------------- escritura

class BitWriter:
    """Flujo de bits en palabras de 32 bits; bit 0 = el menos significativo de cada palabra."""

    def __init__(self):
        self.words = []
        self.pos = 0

    def put(self, value, n):
        for k in range(n):
            b = self.pos + k
            while b // 32 >= len(self.words):
                self.words.append(0)
            if (value >> k) & 1:
                self.words[b // 32] |= 1 << (b % 32)
        self.pos += n

    def data(self, nwords=None):
        w = self.words + [0] * ((nwords or len(self.words)) - len(self.words))
        return b''.join(struct.pack('>I', x) for x in w)


def quantize_channel(values, tolerance):
    lo, hi = min(values), max(values)
    if hi - lo <= tolerance:
        return ('sf', (lo + hi) / 2)
    bits = 1
    while (hi - lo) / ((1 << bits) - 1) > 2 * tolerance and bits < 24:
        bits += 1
    q = (hi - lo) / ((1 << bits) - 1)
    return ('qf', [min((1 << bits) - 1, max(0, round((v - lo) / q))) for v in values], bits, q, lo)


def quat_track(quats, tolerance=2e-4):
    """Lista de cuaterniones (x, y, z, w) por cuadro -> canales: estático o cacheado (3 canales + reconstruido)."""
    first = quats[0]
    if all(max(abs(a - b) for a, b in zip(q, first)) <= tolerance for q in quats):
        x, y, z, w = first if first[3] >= 0 else [-v for v in first]
        return [('sq', (x, y, z))]
    # el componente reconstruido es el que nunca se acerca a cero
    qi = max(range(4), key=lambda i: min(abs(q[i]) for q in quats))
    fixed = [q if q[qi] >= 0 else [-v for v in q] for q in quats]
    rest = [i for i in range(4) if i != qi]
    return [quantize_channel([q[i] for q in fixed], tolerance) for i in rest] + [('cq1', qi)]


def float_tracks(rows, tolerance=2e-4):
    """rows: valores por cuadro (cada uno, una lista de componentes)."""
    n = len(rows[0])
    if n == 3 and all(max(abs(a - b) for a, b in zip(r, rows[0])) <= tolerance for r in rows):
        return [('sv', tuple(rows[0]))]
    return [quantize_channel([r[i] for r in rows], tolerance) for i in range(n)]


def build_sequence(tracks, bone_ids, frame0, nframes, seq_hash):
    """tracks[i] = lista de canales del hueso i; los canales 'qf' guardan todos los cuadros y aquí se toman
    los cuadros frame0 .. frame0+nframes-1. Devuelve el bloque completo (cabecera de 0x20 + datos)."""
    order = []  # (tipo, secuencia, índice, canal)
    names = {'sq': STATIC_QUAT, 'sv': STATIC_VEC3, 'sf': STATIC_FLOAT, 'qf': QUANT_FLOAT, 'cq1': CACHED_Q1}
    for s, chans in enumerate(tracks):
        for c, ch in enumerate(chans):
            idx = ch[1] if ch[0] == 'cq1' else c
            order.append((names[ch[0]], s, idx, ch))
    order.sort(key=lambda o: (o[0], o[1]))
    main = bytearray()
    counts = [0] * 9
    items = []
    by_type = [[o for o in order if o[0] == t] for t in range(9)]
    meta = {}
    bit = 0
    for t in range(9):
        lst = by_type[t]
        counts[t] = len(lst)
        for (_, s, idx, ch) in lst:
            items.append((s << 2) | idx)
            data_int = len(main) // 4
            if ch[0] == 'sq' or ch[0] == 'sv':
                main += struct.pack('>3f', *ch[1])
            elif ch[0] == 'sf':
                main += struct.pack('>f', ch[1])
            elif ch[0] == 'qf':
                main += struct.pack('>iff', ch[2], ch[3], ch[4])
            meta[(s, t, idx)] = (data_int, bit)
            if ch[0] == 'qf':
                bit += ch[2]
        if len(lst) % 4:
            items += [len(tracks) << 2] * (4 - len(lst) % 4)
    frames = []
    for f in range(nframes):
        bw = BitWriter()
        for t in range(9):
            for (_, s, idx, ch) in by_type[t]:
                if ch[0] == 'qf':
                    bw.put(ch[1][frame0 + f], ch[2])
        frames.append(bw)
    frame_words = max(1, max(len(b.words) for b in frames)) if bit else 0
    frame_data = b''.join(b.data(frame_words) for b in frames) if bit else b''
    clist = b''.join(struct.pack('>H', c) for c in counts)
    citems = b''.join(struct.pack('>H', i) for i in items)
    pos_refs, rot_refs = [], []
    for s, chans in enumerate(tracks):
        track_id = bone_ids[s][2]
        if track_id not in (5, 6):
            continue
        for c, ch in enumerate(chans):
            t = names[ch[0]]
            idx = ch[1] if ch[0] == 'cq1' else c
            data_int, fbit = meta[(s, t, idx)]
            (pos_refs if track_id == 5 else rot_refs).append((t, idx, data_int, fbit))
    refs = b''.join(struct.pack('>BBHH', *r) for r in sorted(pos_refs) + sorted(rot_refs))
    data = bytes(main) + frame_data + clist + citems + refs
    qbits = sum(o[3][2] for o in order if o[3][0] == 'qf')
    header = struct.pack('>IIIIIHHHHHBB', seq_hash, len(data), 0, len(main), 0x20 + len(data) - len(refs), 0,
                         nframes, frame_words * 4, 0, qbits, 255, (len(pos_refs) << 4) | len(rot_refs))
    return header + data


PAGE = 0x2000  # tamaño de las páginas que se agregan al final (las más pequeñas del archivo)


def append_animation(raw, template_anim, bone_ids, tracks, nframes, duration, limit):
    """Agrega una animación nueva en páginas de 8 KB al final del recurso. Devuelve (archivo, puntero)."""
    d = bytearray(raw[16:])
    sysflags, gfxflags = struct.unpack_from('>II', raw, 8)
    if (sysflags & 15) != 0 or len(d) % PAGE:
        raise ValueError('diseño de páginas no esperado')
    tmpl = bytes(d[template_anim - BASE:template_anim - BASE + 0x40])
    seq_hash = struct.unpack_from('>I', d, struct.unpack_from('>I', d, struct.unpack_from(
        '>I', tmpl, 0x2C)[0] - BASE)[0] - BASE)[0]
    blocks = []
    f0 = 0
    while True:
        n = min(limit + 1, nframes - f0)
        blocks.append(build_sequence(tracks, bone_ids, f0, n, seq_hash))
        if f0 + n >= nframes:
            break
        f0 += limit
    head = bytearray(0x40)
    nseq = len(blocks)
    list_size = (4 * nseq + 15) // 16 * 16
    bones = b''.join(struct.pack('>HBB', *b) for b in bone_ids)
    bones += b'\0' * ((-len(bones)) % 16)
    objs = [('anim', 0x40), ('list', list_size), ('bones', len(bones))] + [('seq%d' % i, len(b))
                                                                           for i, b in enumerate(blocks)]
    addr = {}
    cur = len(d)
    for name, size in objs:
        if size > PAGE:
            raise ValueError(f'{name} ocupa {size} bytes, más que una página')
        if cur // PAGE != (cur + size - 1) // PAGE:
            cur = (cur // PAGE + 1) * PAGE
        addr[name] = cur
        cur = (cur + size + 15) // 16 * 16
    end = (cur + PAGE - 1) // PAGE * PAGE
    d += b'\0' * (end - len(d))
    struct.pack_into('>I', head, 0, struct.unpack_from('>I', tmpl, 0)[0])
    head[8:0x0C] = tmpl[8:0x0C]
    struct.pack_into('>HHf', head, 0x0C, nframes, limit, duration)
    head[0x14:0x18] = tmpl[0x14:0x18]
    struct.pack_into('>IIIHHIHH', head, 0x24, max(len(b) for b in blocks), 1, BASE + addr['list'], nseq, nseq,
                     BASE + addr['bones'], len(bone_ids), len(bone_ids))
    d[addr['anim']:addr['anim'] + 0x40] = head
    for i in range(nseq):
        struct.pack_into('>I', d, addr['list'] + 4 * i, BASE + addr['seq%d' % i])
    d[addr['bones']:addr['bones'] + len(bones)] = bones
    for i, b in enumerate(blocks):
        d[addr['seq%d' % i]:addr['seq%d' % i] + len(b)] = b
    new_pages = (end - len(raw[16:])) // PAGE
    count = (sysflags >> 17) & 0x7F
    if count + new_pages > 0x7F:
        raise ValueError('demasiadas páginas de 8 KB')
    sysflags = (sysflags & ~(0x7F << 17)) | ((count + new_pages) << 17)
    return raw[:8] + struct.pack('>II', sysflags, gfxflags) + bytes(d), BASE + addr['anim']


def set_clip_animations(raw, clip, entries, duration):
    """Cambia las animaciones (inicio, fin, velocidad, puntero) de un clip de lista y su duración."""
    d = bytearray(raw[16:])
    arr, n = struct.unpack_from('>I', d, clip - BASE + 0x28)[0], struct.unpack_from('>H', d, clip - BASE + 0x2C)[0]
    if struct.unpack_from('>I', d, clip - BASE + 8)[0] != 2 or n != len(entries):
        raise ValueError('el clip no es una lista con ese número de animaciones')
    for i, e in enumerate(entries):
        struct.pack_into('>fffI', d, arr - BASE + 16 * i, *e)
    struct.pack_into('>f', d, clip - BASE + 0x30, duration)
    return raw[:16] + bytes(d)


def main():
    path = Path(sys.argv[1])
    dic = Dictionary(path.read_bytes())
    clips = dic.clips()
    names = [sys.argv[2]] if len(sys.argv) > 2 else sorted(clips)
    for name in names:
        print(name)
        for start, end, rate, anim in dic.clip_animations(clips[name]):
            a = dic.animation(anim)
            print(f'  animación 0x{anim:08x}: {a["frames"]} cuadros, {a["duration"]:.3f} s, {len(a["bones"])} pistas,'
                  f' {len(a["sequences"])} secuencias')
            for s in a['sequences']:
                kinds = {}
                for c in s['channels']:
                    kinds[TYPE_NAMES[c.type]] = kinds.get(TYPE_NAMES[c.type], 0) + 1
                print(f'    secuencia {s["frames"]} cuadros, canales {kinds}')
                worst = 0.0
                for bi, (bone, track, fmt) in enumerate(a['bones']):
                    if bi >= len(s['tracks']) or not s['tracks'][bi]:
                        continue
                    if fmt == 1:
                        for f in range(s['frames']):
                            q = evaluate(s['tracks'][bi], f)
                            worst = max(worst, abs(math.sqrt(sum(v * v for v in q)) - 1))
                print(f'    rotaciones: desviación máxima de la norma {worst:.4f}')


if __name__ == '__main__':
    main()
