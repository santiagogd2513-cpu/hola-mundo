// Datos del mundo (sin Three.js): relieve, carretera y tipo de superficie.
// Todo es determinista, así la física y los gráficos ven exactamente lo mismo.
import { Noise2D, fbm, clamp, lerp, smoothstep } from './noise.js';

const N1 = new Noise2D(1337);
const N2 = new Noise2D(7);
const N3 = new Noise2D(99);

export const SEA_LEVEL = 0;
export const ROAD_HALF = 4.6; // semiancho del asfalto (m)
const SHOULDER = 2.5; // franja plana junto al asfalto
const BLEND = 30; // distancia hasta fundirse con el relieve natural
const ROAD_LIFT = 0.04;

export const SURFACE = { ASPHALT: 0, GRASS: 1, SAND: 2, ROCK: 3, GRAVEL: 4 };
// agarre relativo y resistencia a la rodadura por superficie
export const GRIP = [1.0, 0.62, 0.55, 0.8, 0.7];
export const ROLLRES = [1, 3.2, 5.5, 2.2, 3.0];

export function baseHeight(x, z) {
  const r = Math.hypot(x, z);
  const big = fbm(N1, x / 1100, z / 1100, 4, 2.0, 0.5);
  const mid = fbm(N2, x / 260, z / 260, 4, 2.1, 0.5);
  const rg = 1 - Math.abs(fbm(N3, x / 560 + 3.1, z / 560 - 1.7, 3, 2.0, 0.5) * 1.7);
  let h = 30 + big * 55 + mid * 13 + rg * rg * 70 * smoothstep(-0.25, 0.5, big);
  const coast = smoothstep(2050, 3300, r);
  h = lerp(h, -38, coast);
  return h;
}

// ---------- Carretera: lazo cerrado de ~10 km --------------------------------
const SPACING = 6;
export const road = { x: [], z: [], y: [], tx: [], tz: [], n: 0, length: 0 };

(function buildRoad() {
  const CP = 72;
  const ctrl = [];
  for (let i = 0; i < CP; i++) {
    const a = (i / CP) * Math.PI * 2;
    const r =
      1250 + 330 * Math.sin(3 * a + 0.6) + 190 * Math.sin(5 * a + 2.1) +
      95 * Math.sin(9 * a + 4.0) + 45 * Math.sin(14 * a + 1.3);
    ctrl.push([Math.cos(a) * r, Math.sin(a) * r]);
  }
  // Catmull-Rom cerrado, denso
  const dense = [];
  const sub = 24;
  for (let i = 0; i < CP; i++) {
    const p0 = ctrl[(i + CP - 1) % CP], p1 = ctrl[i], p2 = ctrl[(i + 1) % CP], p3 = ctrl[(i + 2) % CP];
    for (let s = 0; s < sub; s++) {
      const t = s / sub, t2 = t * t, t3 = t2 * t;
      const f = (a, b, c, d) =>
        0.5 * (2 * b + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (-a + 3 * b - 3 * c + d) * t3);
      dense.push([f(p0[0], p1[0], p2[0], p3[0]), f(p0[1], p1[1], p2[1], p3[1])]);
    }
  }
  // Re-muestreo uniforme
  let len = 0;
  const cum = [0];
  for (let i = 0; i < dense.length; i++) {
    const a = dense[i], b = dense[(i + 1) % dense.length];
    len += Math.hypot(b[0] - a[0], b[1] - a[1]);
    cum.push(len);
  }
  const n = Math.round(len / SPACING);
  const step = len / n;
  let seg = 0;
  for (let i = 0; i < n; i++) {
    const d = i * step;
    while (cum[seg + 1] < d) seg++;
    const a = dense[seg], b = dense[(seg + 1) % dense.length];
    const t = (d - cum[seg]) / (cum[seg + 1] - cum[seg]);
    road.x.push(lerp(a[0], b[0], t));
    road.z.push(lerp(a[1], b[1], t));
  }
  road.n = n;
  road.length = len;
  // Altura: relieve natural suavizado (pendientes razonables)
  let y = [];
  for (let i = 0; i < n; i++) y.push(Math.max(baseHeight(road.x[i], road.z[i]), 5));
  for (let pass = 0; pass < 3; pass++) {
    const W = 18;
    const out = new Array(n);
    for (let i = 0; i < n; i++) {
      let s = 0;
      for (let k = -W; k <= W; k++) s += y[(i + k + n * 4) % n];
      out[i] = s / (2 * W + 1);
    }
    y = out;
  }
  for (let i = 0; i < n; i++) {
    road.y.push(Math.max(y[i], 4));
    const a = (i + n - 1) % n, b = (i + 1) % n;
    let tx = road.x[b] - road.x[a], tz = road.z[b] - road.z[a];
    const l = Math.hypot(tx, tz) || 1;
    road.tx.push(tx / l);
    road.tz.push(tz / l);
  }
})();

// Rejilla espacial para buscar el punto de carretera más cercano
const CELL = 48;
const grid = new Map();
const key = (cx, cz) => cx * 73856 + cz * 19349 + 1000003 * (cx ^ cz);
(function buildGrid() {
  for (let i = 0; i < road.n; i++) {
    const k = key(Math.floor(road.x[i] / CELL), Math.floor(road.z[i] / CELL));
    let arr = grid.get(k);
    if (!arr) grid.set(k, (arr = []));
    arr.push(i);
  }
})();

export const roadHit = { dist: Infinity, y: 0, i: 0, t: 0, px: 0, pz: 0, side: 0 };

// Punto más cercano de la carretera. Rellena y devuelve roadHit.
export function roadQuery(x, z, out = roadHit) {
  const cx = Math.floor(x / CELL), cz = Math.floor(z / CELL);
  let best = Infinity, bi = -1;
  for (let dx = -1; dx <= 1; dx++) {
    for (let dz = -1; dz <= 1; dz++) {
      const arr = grid.get(key(cx + dx, cz + dz));
      if (!arr) continue;
      for (let q = 0; q < arr.length; q++) {
        const i = arr[q];
        const ex = road.x[i] - x, ez = road.z[i] - z;
        const d2 = ex * ex + ez * ez;
        if (d2 < best) { best = d2; bi = i; }
      }
    }
  }
  if (bi < 0) { out.dist = Infinity; out.i = -1; return out; }
  // proyectar sobre los dos segmentos vecinos
  const n = road.n;
  let bd = Infinity, bt = 0, bseg = bi;
  for (let s = -1; s <= 0; s++) {
    const a = (bi + s + n) % n, b = (a + 1) % n;
    const ax = road.x[a], az = road.z[a];
    const sx = road.x[b] - ax, sz = road.z[b] - az;
    const t = clamp(((x - ax) * sx + (z - az) * sz) / (sx * sx + sz * sz), 0, 1);
    const px = ax + sx * t, pz = az + sz * t;
    const d = Math.hypot(x - px, z - pz);
    if (d < bd) { bd = d; bt = t; bseg = a; }
  }
  const a = bseg, b = (a + 1) % n;
  out.dist = bd;
  out.i = a;
  out.t = bt;
  out.y = lerp(road.y[a], road.y[b], bt);
  out.px = lerp(road.x[a], road.x[b], bt);
  out.pz = lerp(road.z[a], road.z[b], bt);
  // lado: >0 a la derecha de la dirección de marcha
  const tx = lerp(road.tx[a], road.tx[b], bt), tz = lerp(road.tz[a], road.tz[b], bt);
  out.side = (x - out.px) * -tz + (z - out.pz) * tx;
  return out;
}

const tmpRoad = { dist: 0, y: 0, i: 0, t: 0, px: 0, pz: 0, side: 0 };

// Altura del relieve (malla de terreno), sin el levantado del asfalto.
export function terrainHeight(x, z) {
  const base = baseHeight(x, z);
  const rq = roadQuery(x, z, tmpRoad);
  if (rq.dist > ROAD_HALF + SHOULDER + BLEND) return base;
  const w = 1 - smoothstep(ROAD_HALF + SHOULDER, ROAD_HALF + SHOULDER + BLEND, rq.dist);
  return lerp(base, rq.y, w);
}

// Suelo para la física: relieve + leve realce del asfalto (continuo en el borde).
export function groundHeight(x, z) {
  const rq = roadHit;
  const base = baseHeight(x, z);
  roadQuery(x, z, rq);
  if (rq.dist > ROAD_HALF + SHOULDER + BLEND) return base;
  const w = 1 - smoothstep(ROAD_HALF + SHOULDER, ROAD_HALF + SHOULDER + BLEND, rq.dist);
  const lift = ROAD_LIFT * (1 - smoothstep(ROAD_HALF - 0.3, ROAD_HALF + 0.2, rq.dist));
  return lerp(base, rq.y, w) + lift;
}

export const ground = { h: 0, nx: 0, ny: 1, nz: 0, surface: 0 };

// Altura + normal + superficie en un punto
export function groundAt(x, z, out = ground) {
  const e = 0.45;
  const h = groundHeight(x, z);
  const dist = roadHit.dist; // se pierde al consultar los puntos vecinos
  const hx = groundHeight(x + e, z);
  const hz = groundHeight(x, z + e);
  const nx = h - hx, nz = h - hz, ny = e;
  const l = Math.hypot(nx, ny, nz);
  out.h = h;
  out.nx = nx / l; out.ny = ny / l; out.nz = nz / l;
  out.surface = surfaceFrom(dist, h, out.ny);
  return out;
}

export function surfaceFrom(d, h, ny) {
  if (d < ROAD_HALF + 0.3) return SURFACE.ASPHALT;
  if (d < ROAD_HALF + 1.6) return SURFACE.GRAVEL;
  if (h < 1.7) return SURFACE.SAND;
  if (ny < 0.74 || h > 110) return SURFACE.ROCK;
  return SURFACE.GRASS;
}

// Posición de salida: sobre la carretera, mirando en el sentido de la marcha
export function spawnPoint(index = 0) {
  const i = ((index % road.n) + road.n) % road.n;
  const j = (i + 2) % road.n;
  const heading = Math.atan2(road.tx[i], road.tz[i]); // ángulo de la dirección
  return {
    x: road.x[i], z: road.z[i], y: road.y[i],
    dirx: road.tx[j], dirz: road.tz[j],
    heading,
  };
}
