"""Mete un carro hecho en Blender (.glb) dentro del .xft de un carro donante.

Uso: python3 -I glb2xft.py donante.xft carro.glb salida.xft [--sin-huesos]

- Cada pieza del glb se amarra al hueso del donante con el mismo nombre
  (door_dside_f, bonnet...). Si el donante no lo tiene, se usa REEMPLAZO.
- Cada material va a la geometría del donante con el shader parecido.
- Los huesos del donante se mueven a los pivotes del glb (bisagras, ruedas).
- Las ruedas del donante se quedan (por ahora).
"""
import json, struct, sys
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
        s.name, s.parent, s.t, s.rl = [], [], [], []
        for k in range(s.n):
            o = s.bones + 0x40 * k
            sib, par, nm = struct.unpack_from('>hhI', r.sys, o + 0x30)
            e = r.sys.index(b'\0', nm & 0xFFFFFFF)
            s.name.append(r.sys[nm & 0xFFFFFFF:e].decode())
            s.parent.append(par)
            s.t.append(np.array(struct.unpack_from('>3f', r.sys, o + 16)))
            # V2 (bus): huesos girados permitidos; rl = giro local (convención columna)
            s.rl.append(quat_mat(struct.unpack_from('>4f', r.sys, o)))
        s.index = {n: i for i, n in enumerate(s.name)}

    def rot(s, i):
        """Giro del hueso i respecto al carro."""
        R = np.eye(3)
        while i >= 0:
            R = s.rl[i] @ R
            i = s.parent[i]
        return R

    def world(s, i):
        par = s.parent[i]
        if par < 0:
            return s.t[i].copy()
        return s.world(par) + s.rot(par) @ s.t[i]

    def move(s, i, wpos, carry=False):
        """Pone el hueso i en wpos (del carro). Los hijos se quedan donde estaban,
        o se van con él si carry (piezas de una puerta)."""
        old = [s.world(k) for k in range(s.n)]
        par = s.parent[i]
        if par >= 0:
            s.t[i] = s.rot(par).T @ (wpos - s.world(par))
        else:
            s.t[i] = np.array(wpos, dtype=float)
        if not carry:
            Ri = s.rot(i)
            for k in range(s.n):
                if s.parent[k] == i:
                    s.t[k] = Ri.T @ (old[k] - wpos)

    def write(s):
        r = s.r
        for k in range(s.n):
            struct.pack_into('>3f', r.sys, s.bones + 0x40 * k + 16, *s.t[k])
            w = s.world(k)
            R = s.rot(k)
            struct.pack_into('>3f', r.sys, s.inv + 0x40 * k + 0x30, *(-(R.T @ w)))
            struct.pack_into('>3f', r.sys, s.loc + 0x40 * k + 0x30, *s.t[k])


# ---------------------------------------------------------------- armado
class SysAlloc:
    """Páginas nuevas de 8K al final de la parte de sistema (no mueve nada)."""

    def __init__(s, r):
        s.r = r
        s.pl = xftw.pages(r.sf)
        # páginas de mayor a menor: las nuevas van al final con el tamaño menor
        assert s.pl == sorted(s.pl, reverse=True), 'páginas de sistema desordenadas'
        assert sum(s.pl) == len(r.sys), 'tamaño de sistema inesperado'
        s.page = s.pl[-1]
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


def shell_only(p, lo, hi):
    """Quita los triángulos que quedan del todo dentro de la caja (el interior del bus)."""
    T = p['I'].reshape(-1, 3)
    inside = ((p['P'][T] > lo) & (p['P'][T] < hi)).all(2).all(1)
    T = T[~inside]
    if len(T) == 0:
        return None
    used, inv = np.unique(T, return_inverse=True)
    q = dict(p)
    for k in ('P', 'N', 'UV'):
        q[k] = p[k][used]
    q['I'] = inv.reshape(-1)
    return q


def find_composites(r):
    """Colisión compuesta (phBoundComposite, tipo 10): (dir, n, matrices actuales, anteriores)."""
    out = []
    for o in range(0, len(r.sys) - 0x80, 16):
        if r.sys[o + 8] != 10:
            continue
        arr, m1, m2, bx = (r.ptr(o + k) for k in (0x60, 0x64, 0x68, 0x6C))
        n = r.u16(o + 0x78)
        if None in (arr, m1, bx) or not n or n > 256 or max(arr + 4 * n, m1 + 0x40 * n, bx + 0x20 * n) > len(r.sys):
            continue
        bs = [r.ptr(arr + 4 * i) for i in range(n)]
        if any(b is None or b + 0x90 > len(r.sys) or r.sys[b + 8] not in (0, 1, 3, 4, 8, 12, 13, 15) for b in bs):
            continue
        out.append((o, n, m1, m2))
    return out


def fit_collision(r, comps0, A_lo, A_hi, B_lo, B_hi, wheel_k=None, log=print, targets=None, moves=None):
    """Lleva la colisión del donante al tamaño del carro nuevo: la caja A (donante, sin ruedas)
    pasa a la caja B (carro nuevo), eje por eje. Cada pieza sigue en su hueso (traslación actual).
    phBoundGeometry (tipo 4): punto = entero*quantum(+0x70) + offset(+0x80): se cambian
    quantum y offset, no los puntos. Caja (tipo 3): sus límites. Ruedas (tipo 12): escala wheel_k."""
    A_lo, A_hi, B_lo, B_hi = map(np.asarray, (A_lo, A_hi, B_lo, B_hi))
    S0 = (B_hi - B_lo) / (A_hi - A_lo)
    rf = lambda o: np.array(struct.unpack_from('>3f', r.sys, o))
    wf = lambda o, v: struct.pack_into('>3f', r.sys, o, *[float(x) for x in v])
    for co, n, m1, m2 in find_composites(r):
        t0 = comps0[co]
        arr, boxes = r.ptr(co + 0x60), r.ptr(co + 0x6C)
        world = []
        # moves: {pieza: posición nueva} (ruedas que no quedaron con su hueso)
        for c, pos in (moves or {}).items():
            for mm in {m1, m2}:
                if mm is not None:
                    wf(mm + 0x40 * c + 0x30, pos)
        for c in range(n):
            b = r.ptr(arr + 4 * c)
            tn = rf(m1 + 0x40 * c + 0x30)
            typ = r.sys[b + 8]
            if typ == 1:
                # cápsula (el piloto del submarino): se queda igual, donde estaba
                world.append((rf(boxes + 0x20 * c) + tn, rf(boxes + 0x20 * c + 0x10) + tn))
                continue
            S, a_lo, b_lo = S0, A_lo, B_lo
            if targets and c in targets:
                # esta pieza va a una caja propia (en el mundo del carro nuevo)
                o_lo, o_hi = rf(b + 0x20) + t0[c], rf(b + 0x10) + t0[c]
                lo, hi = map(np.asarray, targets[c])
                S = np.where(o_hi - o_lo > 1e-3, (hi - lo) / np.maximum(o_hi - o_lo, 1e-3), 1.0)
                a_lo, b_lo = o_lo, lo
            if typ == 12:
                k = wheel_k or 1.0
                if isinstance(k, tuple):
                    # ('radio', R): todas las ruedas con radio R (el Titan tiene dos tamaños)
                    k = k[1] / struct.unpack_from('>f', r.sys, b + 0x0C)[0]
                f = lambda p: p * k
                rad = struct.unpack_from('>f', r.sys, b + 0x0C)[0] * k
                struct.pack_into('>f', r.sys, b + 0x0C, rad)
                struct.pack_into('>f', r.sys, b + 0x1C, struct.unpack_from('>f', r.sys, b + 0x1C)[0] * k)
            else:
                D = b_lo + (t0[c] - a_lo) * S - tn
                f = lambda p, D=D, S=S: S * p + D
                if typ in (4, 8):
                    wf(b + 0x70, rf(b + 0x70) * S)
                    wf(b + 0x80, f(rf(b + 0x80)))
                    wf(b + 0x30, f(rf(b + 0x30)))
                    wf(b + 0x40, f(rf(b + 0x40)))
                    if typ == 4:
                        vol = struct.unpack_from('>f', r.sys, b + 0x5C)[0]
                        struct.pack_into('>f', r.sys, b + 0x5C, vol * float(np.prod(S)))
                    else:
                        # BVH (+0xD0): mín, máx, centro, 1/quantum, quantum; los nodos son relativos
                        bvh = r.ptr(b + 0xD0)
                        for o in (0x10, 0x20, 0x30):
                            wf(bvh + o, f(rf(bvh + o)))
                        wf(bvh + 0x40, rf(bvh + 0x40) / S)
                        wf(bvh + 0x50, rf(bvh + 0x50) * S)
                elif typ != 3:
                    raise ValueError('colisión tipo %d sin soporte' % typ)
                rad = struct.unpack_from('>f', r.sys, b + 0x0C)[0] * float(S.max())
                struct.pack_into('>f', r.sys, b + 0x0C, rad)
            mx, mn = f(rf(b + 0x10)), f(rf(b + 0x20))
            wf(b + 0x10, mx)
            wf(b + 0x20, mn)
            bmn, bmx = f(rf(boxes + 0x20 * c)), f(rf(boxes + 0x20 * c + 0x10))
            wf(boxes + 0x20 * c, bmn)
            wf(boxes + 0x20 * c + 0x10, bmx)
            world.append((bmn + tn, bmx + tn))
        lo = np.min([w[0] for w in world], 0)
        hi = np.max([w[1] for w in world], 0)
        wf(co + 0x10, hi)
        wf(co + 0x20, lo)
        wf(co + 0x30, (lo + hi) / 2)
        struct.pack_into('>f', r.sys, co + 0x0C, float(np.linalg.norm(hi - lo) / 2))
        log('Colisión %#x ajustada al carro: escala x%.3f y%.3f z%.3f; caja %s .. %s' %
            ((co,) + tuple(S0) + (np.round(lo, 2), np.round(hi, 2))))


def simplify(p, cell):
    """LOD de lejos: junta los vértices que caen en la misma celda (cubo de lado cell, en m)."""
    key = np.floor(p['P'] / cell).astype(np.int64)
    _, rep, inv = np.unique(key, axis=0, return_index=True, return_inverse=True)
    inv = inv.reshape(-1)
    T = inv[p['I'].reshape(-1, 3)]
    T = T[(T[:, 0] != T[:, 1]) & (T[:, 1] != T[:, 2]) & (T[:, 0] != T[:, 2])]
    if len(T) == 0:
        return None
    T = np.unique(np.sort(T, 1), axis=0, return_index=True)[1]
    T = inv[p['I'].reshape(-1, 3)][(lambda A: (A[:, 0] != A[:, 1]) & (A[:, 1] != A[:, 2]) & (A[:, 0] != A[:, 2]))(inv[p['I'].reshape(-1, 3)])][np.sort(T)]
    used = np.unique(T)
    remap = np.full(len(rep), -1)
    remap[used] = np.arange(len(used))
    q = dict(p)
    sums = np.zeros((len(rep), 3))
    np.add.at(sums, inv, p['P'])
    cnt = np.bincount(inv, minlength=len(rep))[:, None]
    q['P'] = (sums / cnt)[used]
    q['N'] = p['N'][rep][used]
    q['UV'] = p['UV'][rep][used]
    q['I'] = remap[T].reshape(-1)
    return q


def donor_wheel_radius(frag, body):
    for d in frag.tree:
        if d != body:
            geo = frag.tree[d][0][0][1][0]
            P = np.array([struct.unpack_from('>3f', geo.vdata, v * geo.stride) for v in range(geo.vcount)])
            return float(np.hypot(P[:, 1], P[:, 2]).max())


def put_own_wheel(r, frag, body, wparts_all, log=print):
    """F1: la rueda del glb en el drawable de la rueda del donante (todas sus LOD).
    wparts_all: lista de piezas (la misma rueda en todos los drawables) o {'front': piezas, 'rear': piezas}
    (bus: la rueda doble de atrás va en el drawable ancho del donante). Si las piezas traen 'UVA', esa es
    la UV que se escribe (textura propia); si no, la del vértice del donante más cercano."""

    def norm(Q):
        lo, hi = Q[:, 0].min(), Q[:, 0].max()
        R = np.hypot(Q[:, 1], Q[:, 2]).max()
        return np.c_[(Q[:, 0] - lo) / (hi - lo), Q[:, 1] / R, Q[:, 2] / R], R
    for d in frag.tree:
        if d == body:
            continue
        ref = frag.tree[d][0][0][1][0]
        lay, st = decl_layout(r, ref.decl)
        DP = np.array([struct.unpack_from('>3f', ref.vdata, v * st) for v in range(ref.vcount)])
        if isinstance(wparts_all, dict) and 'elegir' in wparts_all:
            which = wparts_all['elegir'](DP)
            wparts = wparts_all[which]
        elif isinstance(wparts_all, dict):
            which = 'rear' if DP[:, 0].max() - DP[:, 0].min() > 0.4 else 'front'
            wparts = wparts_all[which]
        else:
            which, wparts = '', wparts_all
        P = np.vstack([p['P'] for p in wparts])
        N = np.vstack([p['N'] for p in wparts])
        tire = np.concatenate([np.full(len(p['P']), p['mat'] in ('tires', 'trim')) for p in wparts])
        own_uv = np.vstack([p['UVA'] for p in wparts]) if all('UVA' in p for p in wparts) else None
        I, base = [], 0
        for p in wparts:
            I.append(p['I'] + base)
            base += len(p['P'])
        I = np.concatenate(I)
        nP, Rn = norm(P)
        nD, Rd = norm(DP)
        dtire = np.hypot(DP[:, 1], DP[:, 2]) > 0.76 * Rd
        pick = np.empty(len(P), dtype=int)
        for zone in (True, False):
            v = np.where(tire == zone)[0]
            c = np.where(dtire == zone)[0]
            if not len(v):
                continue
            if not len(c):
                c = np.arange(len(DP))
            for i in v:
                pick[i] = c[np.argmin(((nD[c] - nP[i]) ** 2).sum(1))]
        mn, mx = P.min(0), P.max(0)
        rad = float(np.linalg.norm(P - (mn + mx) / 2, axis=1).max())
        refv = [bytes(ref.vdata[v * st:(v + 1) * st]) for v in range(ref.vcount)]
        uv = own_uv
        if uv is None:
            uv = np.array([struct.unpack_from('>2e', refv[i], lay[6][0]) for i in pick], dtype=float)
        T, ts = tangents(P, N, uv, I)
        for L in frag.tree[d]:
            for m, geos in L:
                for geo in geos:
                    la, s2 = decl_layout(r, geo.decl)
                    out = bytearray(s2 * len(P))
                    for v in range(len(P)):
                        b = v * s2
                        if s2 == st:
                            out[b:b + s2] = refv[pick[v]]
                        struct.pack_into('>3f', out, b + la[0][0], *P[v])
                        if 3 in la:
                            struct.pack_into('>I', out, b + la[3][0], dec3n(N[v]))
                        if 14 in la:
                            struct.pack_into('>I', out, b + la[14][0], dec3n(T[v], ts[v]))
                        for c in (6, 7):
                            if c in la and (own_uv is not None or s2 != st):
                                struct.pack_into('>2e', out, b + la[c][0], float(uv[v][0]), float(uv[v][1]))
                    geo.set_mesh(out, struct.pack('>%dH' % len(I), *[int(x) for x in I]))
                bb = r.ptr(m + 0x0C)
                for e in range(1 if len(geos) == 1 else len(geos) + 1):
                    struct.pack_into('>8f', r.sys, bb + 32 * e, mn[0], mn[1], mn[2], mn[0], mx[0], mx[1], mx[2], mx[0])
        cc = (mn + mx) / 2
        struct.pack_into('>4f', r.sys, d + 0x10, cc[0], cc[1], cc[2], rad)
        struct.pack_into('>3f', r.sys, d + 0x20, *mn)
        struct.pack_into('>3f', r.sys, d + 0x30, *mx)
        log('Rueda propia %s: %d vért, %d triáng, radio %.3f (donante %.3f), ancho %.3f (donante %.3f)' %
            (which, len(P), len(I) // 3, Rn, Rd, mx[0] - mn[0], DP[:, 0].max() - DP[:, 0].min()))


def build(donor_path, glb_path, out_path, move_bones=True, log=print,
          rename=None, wheel_align=False, carry=(), lod_materials=None, cull_box=None, keep_height=(),
          prefs=None, retarget=None, atlas=None, no_scale=(), tex_redirect=None,
          extra_pivots=None, wheel_scale=None, collision_fit=False, own_wheel=None, lod_cell=None, z_shift=None):
    """rename: {nombre en glb: nombre del donante}. wheel_align: alinear por la altura
    de las ruedas del donante (para buses) y mover las ruedas solo a lo largo.
    carry: huesos cuyos hijos se mueven con ellos (puertas con piezas colgadas).
    prefs: reemplaza MATERIAL (material -> shaders preferidos).
    retarget: lista de (shader origen, shader destino, n.º de aparición del destino): las geometrías
           del origen pasan a usar el destino. Las que caen en el primer destino de la lista
           (y ese destino) llevan el atlas.
    atlas: {material: (u0, v0, u1, v1) o ('caja', u0, v0, u1, v1)} para las geometrías del
           shader destino (diseño fijo): la UV del glb se mete en ese cuadro del atlas.
    no_scale: materiales cuya UV se deja tal cual (textura propia).
    tex_redirect: {shader: nombre de textura}: el primer parámetro de textura de ese
           shader pasa a pedir otra textura (por nombre) del diccionario.
    extra_pivots: {hueso: (x, y, z) en coordenadas del glb}: pone/cambia pivotes (sillas).
    wheel_scale: escala la rueda del donante (drawable aparte), p. ej. radio nuevo / radio viejo.
    own_wheel: (piezas de la rueda en coordenadas de la rueda, radio) -> reemplaza la geometría
           de la rueda del donante (F1). UV y color de cada vértice: los del vértice del donante
           más cercano (caucho con caucho, rin con rin) en coordenadas normalizadas."""
    raw = open(donor_path, 'rb').read()
    frag = xftw.Fragment(raw)
    r = frag.r
    body = max(frag.tree, key=lambda d: sum(len(gs) for L in frag.tree[d] for m, gs in L))
    sk = Skeleton(r, r.ptr(body + 0x0C))
    shaders = shader_names(r, body)
    # antes de tocar nada: traslaciones de la colisión y caja visible del donante (sin ruedas)
    comps0 = {co: [np.array(struct.unpack_from('>3f', r.sys, m1 + 0x40 * c + 0x30)) for c in range(n)]
              for co, n, m1, m2 in find_composites(r)}
    _dp = []
    for m, geos in frag.tree[body][0]:
        for geo in geos:
            _dp += [struct.unpack_from('>3f', geo.vdata, v * geo.stride) for v in range(geo.vcount)]
    donor_lo, donor_hi = np.min(_dp, 0), np.max(_dp, 0)
    alloc = SysAlloc(r)
    parts, pivots = load_glb(glb_path)
    if rename:
        for p in parts:
            p['name'] = rename.get(p['name'], p['name'])
        pivots = {rename.get(k, k): v for k, v in pivots.items()}
    for k, v in (extra_pivots or {}).items():
        pivots[k] = np.array(v, dtype=float)
    old_world = [sk.world(k) for k in range(sk.n)]

    # colocar el carro: centro de la caja en z = 0 (o ruedas a la altura de las del donante)
    allP = np.vstack([p['P'] for p in parts if p['name'] not in WHEELS])
    lo, hi = allP.min(0), allP.max(0)
    shift = np.array([0, 0, -(lo[2] + hi[2]) / 2])
    if wheel_align:
        dz = [old_world[sk.index[w]][2] for w in WHEELS if w in sk.index]
        gz = [pivots[w][2] for w in WHEELS if w in pivots]
        shift = np.array([0, 0, float(np.mean(dz) - np.mean(gz))])
        log('Alineado por ruedas: z %+.3f m' % shift[2])
    if z_shift is not None:
        # aviones: el piso del glb (z = 0) queda a esta altura del donante
        shift = np.array([0, 0, float(z_shift)])
    for p in parts:
        p['P'] = p['P'] + shift
    for k in pivots:
        pivots[k] = pivots[k] + shift
    log('Carro: ancho %.2f largo %.2f alto %.2f m' % tuple(hi - lo))
    lod_mats = lod_materials or LOD_MATERIALS
    if cull_box is not None:
        cull_box = (np.array(cull_box[0]) + shift, np.array(cull_box[1]) + shift)

    # huesos -> pivotes del glb
    def bone_for(part):
        for cand in [part] + REEMPLAZO.get(part, []) + ['bodyshell', 'chassis']:
            if cand in sk.index:
                return sk.index[cand]
        return 0

    moved = []
    if move_bones:
        if wheel_align:
            # ruedas: solo a lo largo (Y); ancho y altura del donante (sus llantas se quedan)
            for w in WHEELS:
                if w in pivots and w in sk.index:
                    q = old_world[sk.index[w]].copy()
                    q[1] = pivots[w][1]
                    pivots[w] = q
        # bisagras que giran en Z: la altura no importa; se deja la del donante
        # (así su caja de colisión no queda bajo el piso)
        for nm in keep_height:
            if nm in pivots and nm in sk.index:
                q = pivots[nm].copy()
                q[2] = old_world[sk.index[nm]][2]
                pivots[nm] = q
        # primero los que arrastran a sus hijos (puertas); después los demás (ventanas)
        for name, pos in sorted(pivots.items(), key=lambda kv: kv[0] not in carry):
            if name in sk.index and name not in ('chassis', 'bodyshell'):
                sk.move(sk.index[name], pos, carry=name in carry)
                moved.append(name)
        for w in WHEELS:
            if w in pivots:
                side, end = w[-2], w[-1]
                for extra in ('hub_' + side + end, 'suspension_' + side + end):
                    if extra in sk.index:
                        sk.move(sk.index[extra], pivots[w])
                        moved.append(extra)
        sk.write()
        # colisión: cada pieza va con el hueso que estaba en su mismo sitio
        new_world = [sk.world(k) for k in range(sk.n)]
        for co, n, m1, m2 in find_composites(r):
            fixed = 0
            for c in range(n):
                t = np.array(struct.unpack_from('>3f', r.sys, m1 + 0x40 * c + 0x30))
                hit = [k for k in range(sk.n) if np.allclose(old_world[k], t, atol=2e-3)]
                movedk = [k for k in hit if not np.allclose(new_world[k], old_world[k], atol=1e-5)]
                if not movedk:
                    continue
                nt = new_world[movedk[0]]
                for mm in {m1, m2}:
                    if mm is not None:
                        struct.pack_into('>3f', r.sys, mm + 0x40 * c + 0x30, *nt)
                fixed += 1
            log('Colisión %#x: %d de %d piezas movidas con su hueso' % (co, fixed, n))
    log('Huesos movidos:', len(moved))

    # materiales -> índice de shader del donante
    used_shader = {}
    for mat, plist in (prefs or MATERIAL).items():
        for pref in plist:
            if pref in shaders:
                used_shader[mat] = shaders.index(pref)
                break
    if 'chrome' in used_shader and shaders.count('vehicle_mesh') > 1:
        idx = [i for i, n in enumerate(shaders) if n == 'vehicle_mesh']
        used_shader['chrome'] = idx[1]
    log('Materiales -> shader:', {k: shaders[v] for k, v in used_shader.items()})
    remap = {}
    atlas_shaders = set()
    for k, (src, dst, nth) in enumerate(retarget or []):
        di = [i for i, nm in enumerate(shaders) if nm == dst][nth]
        for si in [i for i, nm in enumerate(shaders) if nm == src]:
            remap[si] = di
        if k == 0 or di in atlas_shaders:
            atlas_shaders |= {di} | {i for i, nm in enumerate(shaders) if nm == src}

    matbox = {}
    for p in parts:
        lo_, hi_ = p['UV'].min(0), p['UV'].max(0)
        if p['mat'] in matbox:
            lo_, hi_ = np.minimum(lo_, matbox[p['mat']][0]), np.maximum(hi_, matbox[p['mat']][1])
        matbox[p['mat']] = (lo_, hi_)

    def atlas_uv(mat, UVm):
        a = atlas[mat]
        if a[0] == 'caja':
            u0, v0, u1, v1 = a[1:]
            lo, hi = matbox[mat]
            t = (UVm - lo) / np.maximum(hi - lo, 1e-6)
        elif a[0] == 'caja_u':
            # textura con franjas horizontales: u se mete en la caja (la
            # textura es igual a lo ancho y el glb la repite), v se respeta tal cual
            u0, v0, u1, v1 = a[1:]
            lo, hi = matbox[mat]
            t = np.stack([(UVm[:, 0] - lo[0]) / max(hi[0] - lo[0], 1e-6), np.clip(UVm[:, 1], 0, 1)], 1)
        else:
            u0, v0, u1, v1 = a
            t = np.clip(UVm, 0, 1)
        return np.stack([u0 + t[:, 0] * (u1 - u0), v0 + t[:, 1] * (v1 - v0)], 1)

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
                # material sin geometría propia en este LOD (vidrio de lejos) -> va con trim
                if 'trim' in mats and lod_mats[li] is not None:
                    mats += [k for k in lod_mats[li] if k in used_shader and used_shader[k] not in sh_of]
                # si dos geometrías comparten shader, la primera se lleva el material
                first = sh_of.index(sh_of[gi]) == gi
                sel = [p for p in parts if p['mat'] in mats and first and p['name'] not in WHEELS
                       and (lod_mats[li] is None or p['mat'] in lod_mats[li])
                       and p['name'] not in LOD_SKIP_PARTS[li]]
                if cull_box is not None and li >= 1:
                    sel = [q for q in (shell_only(p, *cull_box) for p in sel) if q is not None]
                if lod_cell and lod_cell.get(li):
                    sel = [q for q in (simplify(p, lod_cell[li]) for p in sel) if q is not None]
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
                is_atlas = bool(atlas) and sh_of[gi] in atlas_shaders
                keep_uv = np.concatenate([np.full(len(p['P']), is_atlas or p['mat'] in no_scale) for p in sel])
                if is_atlas:
                    UV = np.vstack([atlas_uv(p['mat'], p['UV']) if p['mat'] in atlas else p['UV'] for p in sel])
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
                            out[b + o:b + o + 4] = (b'\xff' * 4 if (is_atlas or sh_of[gi] in remap) else
                                                    colors.get(sk.name[bones_v[v]], common))
                        elif c in (6, 7):
                            k = 1.0 if keep_uv[v] else (dens.get(c, own) / own if own > 0 else 1.0)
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
            for gi in range(len(geos)):
                if sh_of[gi] in remap:
                    r.w16(mp + 2 * gi, remap[sh_of[gi]])
            # cajas: [todo] + una por geometría
            bb = r.ptr(m + 0x0C)
            real = [b for b in boxes if (b[1] - b[0]).any()] or boxes
            allmin = np.min([b[0] for b in real], 0)
            allmax = np.max([b[1] for b in real], 0)
            for i, (mn, mx) in enumerate([(allmin, allmax)] + boxes):
                struct.pack_into('>8f', r.sys, bb + 32 * i, mn[0], mn[1], mn[2], mn[0], mx[0], mx[1], mx[2], mx[0])
    if collision_fit:
        newP = np.vstack([p['P'] for p in parts if p['name'] not in WHEELS])
        wk = wheel_scale or (('radio', own_wheel[1]) if own_wheel and isinstance(own_wheel[0], dict)
                             and 'elegir' in own_wheel[0] else
                             own_wheel[1] / donor_wheel_radius(frag, body) if own_wheel else None)
        cf = collision_fit if isinstance(collision_fit, dict) else {}
        fit_collision(r, comps0, donor_lo, donor_hi, newP.min(0), newP.max(0), wk, log,
                      cf.get('targets'), cf.get('moves'))
    if wheel_scale:
        k = float(wheel_scale)
        for d in frag.tree:
            if d == body:
                continue
            for L in frag.tree[d]:
                for m, geos in L:
                    for geo in geos:
                        v = bytearray(geo.vdata)
                        for i in range(geo.vcount):
                            x, y, z = struct.unpack_from('>3f', v, i * geo.stride)
                            struct.pack_into('>3f', v, i * geo.stride, x * k, y * k, z * k)
                        geo.set_mesh(v, bytes(geo.idata))
                    bb = r.ptr(m + 0x0C)
                    # con una sola geometría hay una sola caja (la de todo)
                    for e in range(1 if len(geos) == 1 else len(geos) + 1):
                        f = struct.unpack_from('>8f', r.sys, bb + 32 * e)
                        struct.pack_into('>8f', r.sys, bb + 32 * e, *[q * k for q in f])
            # esfera (centro, radio) + mín + máx; +0x2C y +0x3C son marcas, no números
            for o in (0x10, 0x14, 0x18, 0x1C, 0x20, 0x24, 0x28, 0x30, 0x34, 0x38):
                struct.pack_into('>f', r.sys, d + o, struct.unpack_from('>f', r.sys, d + o)[0] * k)
        log('Rueda del donante escalada x%.3f' % k)
    if own_wheel:
        put_own_wheel(r, frag, body, own_wheel[0], log)
    for shn, tex in (tex_redirect or {}).items():
        si = shaders.index(shn)
        sh = r.ptr(r.ptr(r.ptr(body + 8) + 8) + 4 * si)
        pp = r.ptr(sh)
        ref = next(r.u32(pp + 8 * j + 4) & 0x0FFFFFFF for j in range(r.sys[sh + 8])
                   if r.sys[pp + 8 * j] == 0 and r.u32(pp + 8 * j + 4))
        key = tex.encode() + b'\0'
        at = -1
        while True:
            at = bytes(r.sys).find(key, at + 1)
            if at < 0 or r.sys[at - 1] == 0:
                break
        if at < 0:
            raise ValueError('no está el nombre ' + tex)
        old = r.ptr(ref + 0x20)
        r.w32(ref + 0x20, 0x50000000 | at)
        log('Shader %d %s: textura %s -> %s' % (si, shn, bytes(r.sys[old:r.sys.index(0, old)]).decode(), tex))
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
    if len(sys.argv) != 4:
        sys.exit('Uso: python3 -I glb2xft.py donante.xft carro.glb salida.xft')
    build(*sys.argv[1:4])
