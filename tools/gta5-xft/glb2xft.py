"""Mete un carro hecho en Blender (.glb) dentro del .xft de un carro donante.

Uso: python3 -I glb2xft.py donante.xft carro.glb salida.xft [--sin-huesos]

- Cada pieza del glb se amarra al hueso del donante con el mismo nombre
  (door_dside_f, bonnet...). Si el donante no lo tiene, se usa REEMPLAZO.
- Cada material va a la geometría del donante con el shader parecido.
- Los huesos del donante se mueven a los pivotes del glb (bisagras, ruedas).
- Las ruedas del donante se quedan (por ahora).
"""
import json, math, struct, sys
from collections import Counter, defaultdict
import numpy as np

sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import xftw  # noqa: E402


def joaat(s):
    h = 0
    for c in s.lower().encode():
        h = (h + c) & 0xFFFFFFFF
        h = (h + (h << 10)) & 0xFFFFFFFF
        h ^= h >> 6
    h = (h + (h << 3)) & 0xFFFFFFFF
    h ^= h >> 11
    return (h + (h << 15)) & 0xFFFFFFFF


SHADERS = ('vehicle_paint1 vehicle_paint2 vehicle_paint3 vehicle_paint4 vehicle_paint5_enveff '
           'vehicle_paint6 vehicle_paint7 vehicle_paint8 vehicle_paint9 vehicle_paint1_enveff '
           'vehicle_paint2_enveff vehicle_paint3_enveff vehicle_mesh vehicle_mesh_enveff '
           'vehicle_mesh2_enveff vehicle_shuts vehicle_tire vehicle_vehglass vehicle_vehglass_inner '
           'vehicle_lights vehicle_lightsemissive vehicle_badges vehicle_interior vehicle_interior2 '
           'vehicle_decal vehicle_decal2 vehicle_detail vehicle_detail2 vehicle_dash_emissive '
           'vehicle_dash_emissive_opaque vehicle_licenseplate vehicle_emissive_opaque '
           'vehicle_emissive_alpha vehicle_basic vehicle_generic vehicle_cutout vehicle_mesh_alpha').split()
SHADER_BY_HASH = {joaat(n): n for n in SHADERS}

# material del glb -> shaders del donante, en orden de preferencia
MATERIAL = {
    'paint': ['vehicle_paint1', 'vehicle_paint1_enveff', 'vehicle_paint2', 'vehicle_paint3'],
    'interior': ['vehicle_interior2', 'vehicle_interior', 'vehicle_mesh'],
    'trim': ['vehicle_mesh', 'vehicle_mesh_enveff', 'vehicle_mesh2_enveff'],
    'glass': ['vehicle_vehglass'],
    'badges': ['vehicle_badges', 'vehicle_decal'],
    'lights': ['vehicle_lightsemissive', 'vehicle_lights'],
    'chrome': ['vehicle_mesh', 'vehicle_mesh_enveff'],
}
# en qué niveles de detalle va cada material (0 = cerca)
LOD_MATERIALS = [None, {'paint', 'trim', 'glass', 'lights', 'chrome'}, {'paint', 'glass', 'lights'}]
LOD_SKIP_PARTS = [set(), {'seat_dside_f', 'seat_pside_f', 'seat_r', 'steeringwheel', 'dashboard',
                          'exhaust', 'petrolcap', 'platelight', 'plate'},
                  {'seat_dside_f', 'seat_pside_f', 'seat_r', 'steeringwheel', 'dashboard',
                   'exhaust', 'petrolcap', 'platelight', 'plate', 'indicator_lf', 'indicator_rf',
                   'indicator_lr', 'indicator_rr'}]
# pieza del glb sin hueso en el donante -> hueso a usar (en orden)
REEMPLAZO = {
    'door_dside_r': ['door_dside_r', 'bodyshell'], 'door_pside_r': ['door_pside_r', 'bodyshell'],
    'window_lr': ['window_lr', 'bodyshell'], 'window_rr': ['window_rr', 'bodyshell'],
    'boot': ['boot', 'bodyshell'], 'bumper_r': ['bumper_r', 'bodyshell'],
    'windscreen_r': ['windscreen_r', 'bodyshell'], 'plate': ['boot', 'bodyshell'],
    'platelight': ['boot', 'bodyshell'], 'indicator_lr': ['indicator_lr', 'indicator_lf', 'taillight_l'],
    'indicator_rr': ['indicator_rr', 'indicator_rf', 'taillight_r'], 'petrolcap': ['petrolcap', 'bodyshell'],
    'dashboard': ['chassis'], 'seat_r': ['seat_r', 'chassis'], 'steeringwheel': ['steeringwheel', 'chassis'],
    'exhaust': ['exhaust', 'chassis'],
}
WHEELS = {'wheel_lf', 'wheel_rf', 'wheel_lr', 'wheel_rr'}


# ---------------------------------------------------------------- glb
def quat_mat(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def load_glb(path):
    d = open(path, 'rb').read()
    n = struct.unpack('<I', d[12:16])[0]
    j = json.loads(d[20:20 + n])
    bin_ = d[20 + n + 8:]

    def acc(i):
        a = j['accessors'][i]
        bv = j['bufferViews'][a['bufferView']]
        comp = {5126: 'f', 5125: 'I', 5123: 'H', 5121: 'B'}[a['componentType']]
        k = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4}[a['type']]
        size = struct.calcsize('<' + comp) * k
        stride = bv.get('byteStride', size)
        base = bv.get('byteOffset', 0) + a.get('byteOffset', 0)
        out = [struct.unpack_from('<%d%s' % (k, comp), bin_, base + stride * e) for e in range(a['count'])]
        return np.array(out, dtype=float if comp == 'f' else np.int64)

    world = {}

    def walk(i, parent):
        nd = j['nodes'][i]
        M = np.eye(4)
        if 'matrix' in nd:
            M = np.array(nd['matrix']).reshape(4, 4).T
        else:
            R = quat_mat(nd.get('rotation', [0, 0, 0, 1]))
            S = np.diag(nd.get('scale', [1, 1, 1]))
            M[:3, :3] = R @ S
            M[:3, 3] = nd.get('translation', [0, 0, 0])
        W = parent @ M
        world[i] = W
        for c in nd.get('children', []):
            walk(c, W)

    roots = j['scenes'][j.get('scene', 0)]['nodes']
    for r in roots:
        walk(r, np.eye(4))
    mats = [m['name'] for m in j['materials']]
    parts = []
    for i, nd in enumerate(j['nodes']):
        if 'mesh' not in nd or i not in world:
            continue
        W = world[i]
        N = np.linalg.inv(W[:3, :3]).T
        for p in j['meshes'][nd['mesh']]['primitives']:
            P = acc(p['attributes']['POSITION'])
            Nn = acc(p['attributes']['NORMAL'])
            UV = acc(p['attributes']['TEXCOORD_0']) if 'TEXCOORD_0' in p['attributes'] else np.zeros((len(P), 2))
            I = acc(p['indices']).reshape(-1)
            P = (W[:3, :3] @ P.T).T + W[:3, 3]
            Nn = (N @ Nn.T).T
            Nn /= np.maximum(np.linalg.norm(Nn, axis=1, keepdims=True), 1e-9)
            # glTF (Y arriba, -Z adelante) -> GTA (Z arriba, Y adelante)
            P = np.c_[P[:, 0], -P[:, 2], P[:, 1]]
            Nn = np.c_[Nn[:, 0], -Nn[:, 2], Nn[:, 1]]
            parts.append(dict(name=nd.get('name', 'mesh%d' % i), mat=mats[p.get('material', 0)],
                              P=P, N=Nn, UV=UV, I=I))
    pivots = {}
    for i, nd in enumerate(j['nodes']):
        if i in world:
            t = world[i][:3, 3]
            pivots[nd.get('name')] = np.array([t[0], -t[2], t[1]])
    return parts, pivots


# ---------------------------------------------------------------- empaque de vértices
TYPE_SIZE = {6: 12, 1: 4, 9: 4, 10: 4}


def decl_layout(r, decl):
    fl = r.u32(decl)
    ty = (r.u32(decl + 8) << 32) | r.u32(decl + 12)
    out, o = {}, 0
    for c in range(16):
        if fl >> c & 1:
            t = (ty >> (4 * c)) & 0xF
            if t not in TYPE_SIZE:
                raise ValueError('tipo de vértice desconocido %d' % t)
            out[c] = (o, t)
            o += TYPE_SIZE[t]
    return out, o


def dec3n(v, w=0):
    u = 0
    for i in range(3):
        x = int(round(max(-1.0, min(1.0, float(v[i]))) * 511)) & 0x3FF
        u |= x << (10 * i)
    return u | ((w & 3) << 30)


def tangents(P, N, UV, I):
    T = np.zeros_like(P)
    B = np.zeros_like(P)
    for a, b, c in I.reshape(-1, 3):
        e1, e2 = P[b] - P[a], P[c] - P[a]
        d1, d2 = UV[b] - UV[a], UV[c] - UV[a]
        den = d1[0] * d2[1] - d2[0] * d1[1]
        if abs(den) < 1e-12:
            continue
        f = 1.0 / den
        t = (e1 * d2[1] - e2 * d1[1]) * f
        bt = (e2 * d1[0] - e1 * d2[0]) * f
        for k in (a, b, c):
            T[k] += t
            B[k] += bt
    T = T - N * (N * T).sum(1, keepdims=True)
    ln = np.linalg.norm(T, axis=1, keepdims=True)
    bad = ln[:, 0] < 1e-9
    T[bad] = np.cross(N[bad], [0, 0, 1]) + 1e-6
    T /= np.maximum(np.linalg.norm(T, axis=1, keepdims=True), 1e-9)
    sign = np.where((np.cross(N, T) * B).sum(1) < 0, 3, 1)
    return T, sign


def uv_density(P, UV, I):
    tri = I.reshape(-1, 3)
    dp = np.linalg.norm(P[tri[:, 1]] - P[tri[:, 0]], axis=1)
    du = np.linalg.norm(UV[tri[:, 1]] - UV[tri[:, 0]], axis=1)
    ok = dp > 1e-6
    return float(np.median(du[ok] / dp[ok])) if ok.any() else 1.0


# ---------------------------------------------------------------- esqueleto
class Skeleton:
    def __init__(s, r, sk):
        s.r, s.sk = r, sk
        s.bones = r.ptr(sk + 0x14)
        s.inv = r.ptr(sk + 0x18)
        s.loc = r.ptr(sk + 0x1C)
        s.n = r.u16(sk + 0x3A)
        s.name, s.parent, s.t = [], [], []
        for k in range(s.n):
            o = s.bones + 0x40 * k
            sib, par, nm = struct.unpack_from('>hhI', r.sys, o + 0x30)
            e = r.sys.index(b'\0', nm & 0xFFFFFFF)
            s.name.append(r.sys[nm & 0xFFFFFFF:e].decode())
            s.parent.append(par)
            s.t.append(np.array(struct.unpack_from('>3f', r.sys, o + 16)))
            q = struct.unpack_from('>4f', r.sys, o)
            assert max(abs(a - b) for a, b in zip(q, (0, 0, 0, 1))) < 1e-5, 'hueso con rotación: %s' % s.name[-1]
        s.index = {n: i for i, n in enumerate(s.name)}

    def world(s, i):
        p = np.zeros(3)
        while i >= 0:
            p = p + s.t[i]
            i = s.parent[i]
        return p

    def move(s, i, wpos):
        """Pone el hueso i en la posición wpos (del carro); los hijos se quedan donde estaban."""
        old = [s.world(k) for k in range(s.n)]
        par = s.parent[i]
        s.t[i] = wpos - (s.world(par) if par >= 0 else 0)
        for k in range(s.n):
            if s.parent[k] == i:
                s.t[k] = old[k] - wpos

    def write(s):
        r = s.r
        for k in range(s.n):
            struct.pack_into('>3f', r.sys, s.bones + 0x40 * k + 16, *s.t[k])
            w = s.world(k)
            struct.pack_into('>3f', r.sys, s.inv + 0x40 * k + 0x30, *(-w))
            struct.pack_into('>3f', r.sys, s.loc + 0x40 * k + 0x30, *s.t[k])


# ---------------------------------------------------------------- armado
class SysAlloc:
    """Páginas nuevas de 8K al final de la parte de sistema (no mueve nada)."""

    def __init__(s, r):
        s.r = r
        s.pl = xftw.pages(r.sf)
        assert len(set(s.pl)) == 1, 'páginas de sistema de varios tamaños'
        s.page = s.pl[0]
        s.cur = None

    def alloc(s, n):
        n = (n + 15) & ~15
        assert n <= s.page
        if s.cur is None or s.cur + n > len(s.r.sys):
            s.cur = len(s.r.sys)
            s.r.sys += bytes(s.page)
            s.pl.append(s.page)
            f = xftw.encode(s.pl, s.r.sf & 0xF0000000)
            assert f is not None, 'no se pudo codificar páginas de sistema'
            s.r.sf = f
        o = s.cur
        s.cur += n
        return o


def shader_names(r, d):
    sg = r.ptr(d + 8)
    arr = r.ptr(sg + 8)
    return [SHADER_BY_HASH.get(r.u32(r.ptr(arr + 4 * i) + 4), '?') for i in range(r.u16(sg + 0xC))]


def learn_colors(r, geo, sk, lay):
    """Color de vértice más común del donante, por hueso (las luces lo necesitan)."""
    bl = bone_list(r, geo.g)
    by_bone = defaultdict(Counter)
    allc = Counter()
    o4 = lay[4][0] if 4 in lay else None
    for v in range(geo.vcount):
        b = geo.vdata[v * geo.stride:(v + 1) * geo.stride]
        c = b[o4:o4 + 4] if o4 is not None else b''
        allc[c] += 1
        if 2 in lay:
            li = b[lay[2][0] + 1]
            if li < len(bl):
                by_bone[sk.name[bl[li]]][c] += 1
    common = allc.most_common(1)[0][0] if allc else bytes(4)
    return {k: v.most_common(1)[0][0] for k, v in by_bone.items()}, common


def bone_list(r, g):
    p = r.ptr(g + 0x38)
    return [r.u16(p + 2 * i) for i in range(r.sys[g + 0x3F])] if p is not None else []


def build(donor_path, glb_path, out_path, move_bones=True, log=print):
    raw = open(donor_path, 'rb').read()
    frag = xftw.Fragment(raw)
    r = frag.r
    body = max(frag.tree, key=lambda d: sum(len(gs) for L in frag.tree[d] for m, gs in L))
    sk = Skeleton(r, r.ptr(body + 0x0C))
    shaders = shader_names(r, body)
    alloc = SysAlloc(r)
    parts, pivots = load_glb(glb_path)

    # colocar el carro: centro de la caja en z = 0
    allP = np.vstack([p['P'] for p in parts if p['name'] not in WHEELS])
    lo, hi = allP.min(0), allP.max(0)
    shift = np.array([0, 0, -(lo[2] + hi[2]) / 2])
    for p in parts:
        p['P'] = p['P'] + shift
    for k in pivots:
        pivots[k] = pivots[k] + shift
    log('Carro: ancho %.2f largo %.2f alto %.2f m' % tuple(hi - lo))

    # huesos -> pivotes del glb
    def bone_for(part):
        for cand in [part] + REEMPLAZO.get(part, []) + ['bodyshell', 'chassis']:
            if cand in sk.index:
                return sk.index[cand]
        return 0

    moved = []
    if move_bones:
        for name, pos in pivots.items():
            if name in sk.index and name not in ('chassis', 'bodyshell'):
                sk.move(sk.index[name], pos)
                moved.append(name)
        for w in WHEELS:
            if w in pivots:
                side, end = w[-2], w[-1]
                for extra in ('hub_' + side + end, 'suspension_' + side + end):
                    if extra in sk.index:
                        sk.move(sk.index[extra], pivots[w])
                        moved.append(extra)
        sk.write()
    log('Huesos movidos:', len(moved))

    # materiales -> índice de shader del donante
    used_shader = {}
    for mat, prefs in MATERIAL.items():
        for pref in prefs:
            if pref in shaders:
                used_shader[mat] = shaders.index(pref)
                break
    if 'chrome' in used_shader and shaders.count('vehicle_mesh') > 1:
        idx = [i for i, n in enumerate(shaders) if n == 'vehicle_mesh']
        used_shader['chrome'] = idx[1]
    log('Materiales -> shader:', {k: shaders[v] for k, v in used_shader.items()})

    dropped = Counter()
    report = []
    for li, L in enumerate(frag.tree[body]):
        if li >= len(LOD_MATERIALS):
            break
        for m, geos in L:
            mp = r.ptr(m + 0x10)
            sh_of = [r.u16(mp + 2 * j) for j in range(len(geos))]
            boxes = []
            for gi, geo in enumerate(geos):
                lay, stride = decl_layout(r, geo.decl)
                assert stride == geo.stride
                mats = [k for k, v in used_shader.items() if v == sh_of[gi]]
                # si dos geometrías comparten shader, la primera se lleva el material
                first = sh_of.index(sh_of[gi]) == gi
                sel = [p for p in parts if p['mat'] in mats and first and p['name'] not in WHEELS
                       and (LOD_MATERIALS[li] is None or p['mat'] in LOD_MATERIALS[li])
                       and p['name'] not in LOD_SKIP_PARTS[li]]
                colors, common = learn_colors(r, geo, sk, lay)
                # densidad de UV del donante (para escalar)
                dens = {}
                if geo.vcount > 2:
                    DP = np.array([struct.unpack_from('>3f', geo.vdata, v * stride) for v in range(geo.vcount)])
                    DI = np.array(struct.unpack('>%dH' % geo.icount, geo.idata))
                    for c in (6, 7):
                        if c in lay:
                            DU = np.array([struct.unpack_from('>2e', geo.vdata, v * stride + lay[c][0])
                                           for v in range(geo.vcount)], dtype=float)
                            dens[c] = uv_density(DP, DU, DI)
                if not sel:
                    v = bytearray(stride * 3)
                    for k in range(3):
                        b = k * stride
                        if 1 in lay:
                            v[b + lay[1][0] + 1] = 255
                    geo.set_mesh(v, struct.pack('>3H', 0, 1, 2))
                    boxes.append((np.zeros(3), np.zeros(3)))
                    continue
                P = np.vstack([p['P'] for p in sel])
                N = np.vstack([p['N'] for p in sel])
                UV = np.vstack([p['UV'] for p in sel])
                I, base, bones_v = [], 0, []
                for p in sel:
                    I.append(p['I'] + base)
                    base += len(p['P'])
                    bones_v += [bone_for(p['name'])] * len(p['P'])
                I = np.concatenate(I)
                if len(P) > 0xFFFF:
                    raise ValueError('demasiados vértices en una geometría')
                own = uv_density(P, UV, I)
                T, tsign = tangents(P, N, UV, I) if 14 in lay else (None, None)
                # lista de huesos de la geometría (nueva, en página nueva si hace falta)
                need = sorted(set(bones_v))
                old = bone_list(r, geo.g)
                if set(need) <= set(old):
                    blist = old
                else:
                    blist = need
                    if len(blist) > len(old):
                        p = alloc.alloc(2 * len(blist))
                        r.w32(geo.g + 0x38, 0x50000000 | p)
                    else:
                        p = r.ptr(geo.g + 0x38)
                    for i, b in enumerate(blist):
                        r.w16(p + 2 * i, b)
                    r.sys[geo.g + 0x3F] = len(blist)
                local = {b: i for i, b in enumerate(blist)}
                out = bytearray(stride * len(P))
                for v in range(len(P)):
                    b = v * stride
                    for c, (o, t) in lay.items():
                        if c == 0:
                            struct.pack_into('>3f', out, b + o, *P[v])
                        elif c == 1:
                            out[b + o:b + o + 4] = bytes((0, 255, 0, 0))
                        elif c == 2:
                            out[b + o:b + o + 4] = bytes((0, local[bones_v[v]], 0, 0))
                        elif c == 3:
                            struct.pack_into('>I', out, b + o, dec3n(N[v]))
                        elif c == 4:
                            out[b + o:b + o + 4] = colors.get(sk.name[bones_v[v]], common)
                        elif c in (6, 7):
                            k = dens.get(c, own) / own if own > 0 else 1.0
                            u, w = UV[v] * k
                            struct.pack_into('>2e', out, b + o, float(np.clip(u, -60000, 60000)),
                                             float(np.clip(w, -60000, 60000)))
                        elif c == 14:
                            struct.pack_into('>I', out, b + o, dec3n(T[v], tsign[v]))
                        else:
                            raise ValueError('componente %d sin soporte' % c)
                geo.set_mesh(out, struct.pack('>%dH' % len(I), *[int(x) for x in I]))
                boxes.append((P.min(0), P.max(0)))
                report.append((li, gi, shaders[sh_of[gi]], len(P), len(I) // 3, [p['name'] for p in sel]))
            # cajas: [todo] + una por geometría
            bb = r.ptr(m + 0x0C)
            real = [b for b in boxes if (b[1] - b[0]).any()] or boxes
            allmin = np.min([b[0] for b in real], 0)
            allmax = np.max([b[1] for b in real], 0)
            for i, (mn, mx) in enumerate([(allmin, allmax)] + boxes):
                struct.pack_into('>8f', r.sys, bb + 32 * i, mn[0], mn[1], mn[2], mn[0], mx[0], mx[1], mx[2], mx[0])
    # caja y esfera del drawable
    P = np.vstack([p['P'] for p in parts if p['name'] not in WHEELS])
    mn, mx = P.min(0), P.max(0)
    c = (mn + mx) / 2
    rad = float(np.linalg.norm(P - c, axis=1).max())
    struct.pack_into('>4f', r.sys, body + 0x10, c[0], c[1], c[2], rad)
    struct.pack_into('>3f', r.sys, body + 0x20, *mn)
    struct.pack_into('>3f', r.sys, body + 0x30, *mx)
    data = frag.build()
    open(out_path, 'wb').write(data)
    for line in report:
        log('  LOD%d geo%-2d %-24s %5d vért %5d triáng  %s' % (line[0], line[1], line[2], line[3], line[4],
                                                                ', '.join(sorted(set(line[5])))))
    log('Escrito', out_path, len(data), 'bytes (donante', len(raw), ')')
    return data


if __name__ == '__main__':
    a = [x for x in sys.argv[1:] if not x.startswith('--')]
    build(a[0], a[1], a[2], move_bones='--sin-huesos' not in sys.argv)
