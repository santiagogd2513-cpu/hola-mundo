"""Caminar zombi para Franklin, hecho sobre su caminar original de la Xbox 360.

No usa archivos de Rockstar del repositorio: lee el diccionario original (move_p_m_one.xcd) y un modelo de peatón
con el esqueleto estándar (por ejemplo ig_abigail.xdd), los dos extraídos por el autor de su propia copia.

    python3 animations/make_zombie_walk.py move_p_m_one.xcd ig_abigail.xdd salida.xcd [vista.png]

Cómo se arma (todo en el espacio de huesos del juego, así no hay ejes cruzados):
- Base: los 4 pasos del clip walk (cuadros 0-126), estirados a 190 cuadros (6,3 s, 1,5 veces más lento).
- Piernas: menos zancada (la derecha casi rígida, arrastrada) y el desplazamiento del personaje reducido igual.
- Columna encorvada e inclinada a la derecha, cabeza ladeada y colgando, brazos al frente con las manos caídas.
"""

import math
import struct
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'tools'))
import ycd360 as Y  # noqa: E402

WALK_ANIM_FRAMES = 126          # el clip walk usa los cuadros 0-126 de la animación compartida
CYCLE = 31.5                    # cuadros por ciclo (dos pasos)
OUT_FRAMES = 190                # 3 secuencias de 64 cuadros (límite 63)
SEQ_LIMIT = 63
STRIDE = 0.75                   # desplazamiento por ciclo, comparado con el original

# En el espacio de la animación el personaje mira hacia +Y y su izquierda es -X (el esqueleto en reposo
# mira al revés: la raíz del caminar quita ese giro de 180°).
FWD = np.array([0.0, 1.0, 0.0])
DOWN = np.array([0.0, 0.0, -1.0])
LEFT = np.array([-1.0, 0.0, 0.0])
PITCH = np.array([-1.0, 0.0, 0.0])      # arriba -> adelante
ROLL_RIGHT = np.array([0.0, 1.0, 0.0])  # arriba -> derecha del personaje


# ---------------------------------------------------------------- esqueleto y cuaterniones

def read_skeleton(path):
    d = Path(path).read_bytes()[16:]
    base = Y.BASE
    # los huesos empiezan después de la cabecera del esqueleto; se buscan por el nombre SKEL_ROOT
    root_name = d.index(b'SKEL_ROOT\0')
    tail = d.index(struct.pack('>I', base + root_name))
    o = tail - 0x34
    bones = []
    while True:
        q = struct.unpack_from('>4f', d, o)
        t = struct.unpack_from('>3f', d, o + 16)
        _, parent, name, _, idx, tag, _ = struct.unpack_from('>hhIHHHH', d, o + 48)
        if not (base <= name < base + len(d)) or idx != len(bones):
            break
        s = name - base
        bones.append({'name': d[s:d.index(b'\0', s)].decode(), 'tag': tag, 'parent': parent, 'rot': q, 'pos': t})
        o += 0x40
    return bones


def qmul(a, b):
    ax, ay, az, aw = a
    bx, by, bz, bw = b
    return np.array([aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx,
                     aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz])


def qinv(q):
    return np.array([-q[0], -q[1], -q[2], q[3]])


def qaxis(axis, deg):
    a = math.radians(deg) / 2
    axis = np.asarray(axis, float) / np.linalg.norm(axis)
    return np.array([*(axis * math.sin(a)), math.cos(a)])


def qrot(q, v):
    return qmul(qmul(q, np.array([*v, 0.0])), qinv(q))[:3]


def qnorm(q):
    return np.asarray(q, float) / np.linalg.norm(q)


def nlerp(a, b, t):
    a, b = np.asarray(a, float), np.asarray(b, float)
    if np.dot(a, b) < 0:
        b = -b
    return qnorm(a * (1 - t) + b * t)


def qpow(q, k):
    """Escala el ángulo de giro de q por k."""
    q = qnorm(q)
    if q[3] < 0:
        q = -q
    ang = 2 * math.acos(min(1.0, q[3]))
    if ang < 1e-9:
        return np.array([0.0, 0.0, 0.0, 1.0])
    axis = q[:3] / math.sin(ang / 2)
    return qaxis(axis, math.degrees(ang * k))


def arc(v, target):
    """Cuaternión más corto que lleva v a target."""
    v = v / np.linalg.norm(v)
    target = target / np.linalg.norm(target)
    c = np.cross(v, target)
    q = np.array([*c, 1 + np.dot(v, target)])
    return qnorm(q)


# ---------------------------------------------------------------- pose base

class Base:
    def __init__(self, dic, anim):
        self.a = dic.animation(anim)
        self.s = self.a['sequences'][0]

    def raw(self, i, f):
        return Y.evaluate(self.s['tracks'][i], f)

    def at(self, i, t):
        f0 = int(math.floor(t))
        f1 = min(f0 + 1, WALK_ANIM_FRAMES)
        k = t - f0
        v0, v1 = self.raw(i, f0), self.raw(i, f1)
        if self.a['bones'][i][2] in (1, 6):
            return nlerp(v0, v1, k)
        return np.array(v0) * (1 - k) + np.array(v1) * k


def mean_quat(qs):
    ref = qs[0]
    acc = np.zeros(4)
    for q in qs:
        acc += q if np.dot(q, ref) >= 0 else -q
    return qnorm(acc)


# ---------------------------------------------------------------- la pose zombi

LEG_SCALE = {0xE39F: 0.85, 0xF9BB: 0.9, 0xCA72: 0.6, 0x9000: 0.5}  # muslo/pantorrilla izq., der.


def zombie_pose(skel, base, means, t):
    phase = 2 * math.pi * t / CYCLE
    local = {}
    for i, (bone, _, trk) in enumerate(base.a['bones']):
        if trk == 1:
            q = base.at(i, t)
            if bone in LEG_SCALE:
                m = means[bone]
                q = qmul(m, qpow(qmul(qinv(m), q), LEG_SCALE[bone]))
            local[bone] = q
    world = {}
    out = {}
    by_tag = {b['tag']: b for b in skel}
    parent_tag = {b['tag']: (skel[b['parent']]['tag'] if b['parent'] >= 0 else None) for b in skel}
    for b in skel:
        tag = b['tag']
        lq = local.get(tag, qnorm(b['rot']))
        p = parent_tag[tag]
        pw = world[p] if p is not None else np.array([0.0, 0.0, 0.0, 1.0])
        w = qmul(pw, lq)
        name = b['name']
        extra = None
        if name == 'SKEL_Spine0':
            extra = qmul(qaxis(PITCH, 9), qaxis(ROLL_RIGHT, 4))
        elif name == 'SKEL_Spine1':
            extra = qmul(qaxis(PITCH, 6), qaxis(ROLL_RIGHT, 3 * math.sin(phase)))
        elif name in ('SKEL_Spine2', 'SKEL_Spine3'):
            extra = qaxis(PITCH, 5)
        elif name == 'SKEL_Neck_1':
            extra = qaxis(PITCH, 12)
        elif name == 'SKEL_Head':
            extra = qmul(qaxis(ROLL_RIGHT, 20 + 3 * math.sin(phase)), qaxis(PITCH, 10 + 4 * math.sin(2 * phase)))
        elif name in ('SKEL_L_UpperArm', 'SKEL_R_UpperArm'):
            side = LEFT if '_L_' in name else -LEFT
            low = 0.12 if '_L_' in name else 0.3
            target = FWD + DOWN * (low + 0.08 * math.sin(phase + (0 if '_L_' in name else math.pi))) + side * 0.12
            extra = arc(qrot(w, [1, 0, 0]), target)
        elif name in ('SKEL_L_Forearm', 'SKEL_R_Forearm'):
            low = 0.05 if '_L_' in name else 0.25
            extra = arc(qrot(w, [1, 0, 0]), FWD + DOWN * low)
        elif name in ('SKEL_L_Hand', 'SKEL_R_Hand'):
            extra = arc(qrot(w, [1, 0, 0]), FWD + DOWN * 0.7)
        if extra is not None:
            w = qmul(extra, w)
        world[tag] = w
        if tag in local or extra is not None:
            out[tag] = qmul(qinv(pw), w)
    return out


def main():
    src, skel_path, dst = sys.argv[1:4]
    preview = sys.argv[4] if len(sys.argv) > 4 else None
    raw = Path(src).read_bytes()
    dic = Y.Dictionary(raw)
    clip = dic.clips()['pack:/walk.clip']
    (s0, e0, r0, body), (s1, e1, r1, fingers) = dic.clip_animations(clip)
    base = Base(dic, body)
    skel = read_skeleton(skel_path)
    bones = base.a['bones']
    means = {}
    for i, (bone, _, trk) in enumerate(bones):
        if trk == 1 and bone in LEG_SCALE:
            means[bone] = mean_quat([np.array(base.raw(i, f)) for f in range(WALK_ANIM_FRAMES)])

    scale_t = WALK_ANIM_FRAMES / (OUT_FRAMES - 1)
    poses = [zombie_pose(skel, base, means, f * scale_t) for f in range(OUT_FRAMES)]
    tracks = []
    for i, (bone, fmt, trk) in enumerate(bones):
        rows = [base.at(i, f * scale_t) for f in range(OUT_FRAMES)]
        if trk == 1:
            tracks.append(Y.quat_track([list(p.get(bone, rows[k])) for k, p in enumerate(poses)]))
        elif trk == 5:
            # desplazamiento acumulado: x e y con la zancada reducida
            rows = [[r[0] * STRIDE, r[1] * STRIDE, r[2]] for r in rows]
            tracks.append([Y.quantize_channel([r[c] for r in rows], 2e-4) for c in range(3)])
        elif trk == 6:
            q = list(qnorm(rows[0]))
            qi = max(range(4), key=lambda c: abs(q[c]))
            if q[qi] < 0:
                q = [-v for v in q]
            tracks.append([('sf', q[c]) for c in range(4) if c != qi] + [('cq1', qi)])
        elif trk == 0 and bone == 0:
            mean = np.mean([r[2] for r in rows])
            rows = [[r[0], r[1], mean + (r[2] - mean) * 0.6 - 0.03] for r in rows]
            tracks.append(Y.float_tracks(rows))
        else:
            tracks.append(Y.float_tracks([list(np.atleast_1d(r)) for r in rows]))
    duration = (OUT_FRAMES - 1) / 30.0
    out, anim = Y.append_animation(raw, body, bones, tracks, OUT_FRAMES, duration, SEQ_LIMIT)
    out = Y.set_clip_animations(out, clip, [(0.0, duration, 1.0, anim),
                                            (s1, e1, (e1 - s1) / duration, fingers)], duration)
    Path(dst).write_bytes(out)
    print(f'{dst}: {len(out)} bytes, animación 0x{anim:08x}, {OUT_FRAMES} cuadros, {duration:.2f} s')
    if preview:
        draw_preview(skel, Y.Dictionary(out), preview)


def draw_preview(skel, dic, path):
    import matplotlib
    matplotlib.use('Agg')
    import matplotlib.pyplot as plt
    clip = dic.clips()['pack:/walk.clip']
    anim_ptr = dic.clip_animations(clip)[0][3]
    a = dic.animation(anim_ptr)
    limit = struct.unpack_from('>H', dic.d, anim_ptr - Y.BASE + 0x0E)[0]
    frames = [0, 12, 24, 36, 48, 95, 150]
    fig, ax = plt.subplots(2, len(frames), figsize=(2.2 * len(frames), 6))
    for k, f in enumerate(frames):
        s = a['sequences'][f // limit]
        rots, poss = {}, {}
        for i, (bone, _, trk) in enumerate(a['bones']):
            v = Y.evaluate(s['tracks'][i], f % limit)
            if trk == 1:
                rots[bone] = v
            elif trk == 0:
                poss[bone] = v
        world, pos = [], []
        for b in skel:
            q = qnorm(rots.get(b['tag'], b['rot']))
            t = np.array(poss.get(b['tag'], b['pos']))
            if b['parent'] < 0:
                world.append(q)
                pos.append(t)
            else:
                world.append(qmul(world[b['parent']], q))
                pos.append(pos[b['parent']] + qrot(world[b['parent']], t))
        for v, (a0, a1) in enumerate([(0, 2), (1, 2)]):
            A = ax[v][k]
            for i, b in enumerate(skel):
                if b['parent'] < 0 or b['name'].split('_')[0] in ('FACIAL', 'IK', 'PH', 'MH', 'RB'):
                    continue
                part = b['name'].split('_')[1]
                c = 'r' if part == 'L' else ('b' if part == 'R' else 'k')
                j = b['parent']
                A.plot([pos[i][a0], pos[j][a0]], [pos[i][a1], pos[j][a1]], c + '-', lw=2)
            A.set_aspect('equal')
            A.set_xlim(-0.9, 0.9)
            A.set_ylim(-1.1, 0.9)
            A.set_xticks([])
            A.set_yticks([])
            if v == 0:
                A.set_title(f'cuadro {f}', fontsize=9)
    ax[0][0].set_ylabel('de frente (izq. roja)')
    ax[1][0].set_ylabel('de lado (mira a la der.)')
    plt.tight_layout()
    plt.savefig(path, dpi=80)


if __name__ == '__main__':
    main()
