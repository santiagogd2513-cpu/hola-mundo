"""Dibuja un .xft leyéndolo con el lector independiente (./xft.py)."""
import sys, struct, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import xft_lector as xft
import numpy as np
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.collections import PolyCollection

COL = {'paint': '#c0392b', 'glass': '#7fb3d5', 'lights': '#f7dc6f', 'mesh': '#555', 'interior': '#a67c52', 'other': '#999'}
def kind(n):
    for k in ('paint', 'glass', 'light', 'interior', 'mesh'):
        if k in n: return 'lights' if k == 'light' else k
    return 'other'

def render(path, out, title):
    r = xft.Res(path)
    d = [o for o in range(0, len(r.sys), 16) if r.u32(o) == 0xECE18900]
    body = max(d, key=lambda o: sum(len(m['geos']) for L in xft.drawable(r, o) for m in L))
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import glb2xft
    shaders = glb2xft.shader_names(r, body)
    L = xft.drawable(r, body)
    m = L[0][0]
    mp = r.ptr(m['addr'] + 0x10)
    fig, axs = plt.subplots(1, 3, figsize=(18, 5))
    views = [('Lado', 1, 2), ('Arriba', 0, 1), ('Frente', 0, 2)]
    for ax, (t, a, b) in zip(axs, views):
        polys, cols = [], []
        for j, g in enumerate(m['geos']):
            P = np.array(g['pos']); I = np.array(g['idx']).reshape(-1, 3)
            if len(I) <= 1: continue
            sh = shaders[r.u16(mp + 2 * j)]
            depth_axis = 3 - a - b
            order = np.argsort(P[I].mean(1)[:, depth_axis] * (-1 if t == 'Lado' else 1))
            for tri in I[order]:
                polys.append(P[tri][:, [a, b]])
                cols.append((P[tri][:, depth_axis].mean(), COL[kind(sh)]))
        idx = np.argsort([c[0] for c in cols])
        if t != 'Arriba': idx = idx[::-1] if t == 'Lado' else idx
        ax.add_collection(PolyCollection([polys[i] for i in idx], facecolors=[cols[i][1] for i in idx],
                                         edgecolors='k', linewidths=0.05))
        ax.autoscale(); ax.set_aspect('equal'); ax.set_title(t)
    # huesos
    bones = xft.skeleton(r, r.ptr(body + 0x0C))
    W = {}
    for bn in bones:
        p = np.array(bn['t']) + (W[bn['parent']] if bn['parent'] >= 0 else 0)
        W[bn['i']] = p
    for ax, (t, a, b) in zip(axs, views):
        for bn in bones:
            if any(k in bn['name'] for k in ('wheel_', 'door_', 'bonnet', 'boot')) and 'mesh' not in bn['name']:
                p = W[bn['i']]; ax.plot(p[a], p[b], 'o', color='lime', ms=4)
    fig.suptitle(title); fig.tight_layout(); fig.savefig(out, dpi=70)

if __name__ == '__main__':
    render(sys.argv[1], sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else sys.argv[1])
