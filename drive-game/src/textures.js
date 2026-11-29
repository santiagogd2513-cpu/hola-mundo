// Texturas procedurales (canvas): no hay archivos de imagen que descargar.
import * as THREE from 'three';

function rng(seed) {
  let s = seed >>> 0 || 1;
  return () => ((s = (Math.imul(s, 1664525) + 1013904223) >>> 0) / 4294967296);
}

// Ruido de valor periódico (tileable) en [0,1]
function periodicNoise(size, cell, rnd) {
  const n = Math.ceil(size / cell);
  const g = new Float32Array(n * n);
  for (let i = 0; i < g.length; i++) g[i] = rnd();
  const out = new Float32Array(size * size);
  const sm = (t) => t * t * (3 - 2 * t);
  for (let y = 0; y < size; y++) {
    const fy = y / cell, y0 = Math.floor(fy) % n, y1 = (y0 + 1) % n, ty = sm(fy - Math.floor(fy));
    for (let x = 0; x < size; x++) {
      const fx = x / cell, x0 = Math.floor(fx) % n, x1 = (x0 + 1) % n, tx = sm(fx - Math.floor(fx));
      const a = g[y0 * n + x0], b = g[y0 * n + x1], c = g[y1 * n + x0], d = g[y1 * n + x1];
      out[y * size + x] = a + (b - a) * tx + (c - a) * ty + (a - b - c + d) * tx * ty;
    }
  }
  return out;
}

function fbmTile(size, seed, cells = [64, 32, 16, 8, 4], weights = [0.4, 0.28, 0.18, 0.1, 0.04]) {
  const rnd = rng(seed);
  const out = new Float32Array(size * size);
  for (let k = 0; k < cells.length; k++) {
    const n = periodicNoise(size, cells[k], rnd);
    for (let i = 0; i < out.length; i++) out[i] += n[i] * weights[k];
  }
  return out;
}

function toTexture(canvas, { repeat = true, srgb = true, aniso = 8 } = {}) {
  const t = new THREE.CanvasTexture(canvas);
  if (repeat) t.wrapS = t.wrapT = THREE.RepeatWrapping;
  if (srgb) t.colorSpace = THREE.SRGBColorSpace;
  t.anisotropy = aniso;
  t.generateMipmaps = true;
  t.minFilter = THREE.LinearMipmapLinearFilter;
  return t;
}

// Detalle de suelo (multiplica el color por vértice). Valores 0.62..1.0
export function makeGroundDetail(size = 256) {
  const n = fbmTile(size, 11);
  const n2 = fbmTile(size, 23, [32, 16, 8, 4, 2], [0.3, 0.3, 0.2, 0.15, 0.05]);
  const c = document.createElement('canvas');
  c.width = c.height = size;
  const ctx = c.getContext('2d');
  const img = ctx.createImageData(size, size);
  for (let i = 0; i < size * size; i++) {
    const v = 0.66 + 0.34 * Math.min(1, Math.max(0, (n[i] - 0.25) * 1.6 + (n2[i] - 0.5) * 0.5));
    const g = Math.round(v * 255);
    img.data[i * 4] = g; img.data[i * 4 + 1] = g; img.data[i * 4 + 2] = g; img.data[i * 4 + 3] = 255;
  }
  ctx.putImageData(img, 0, 0);
  return toTexture(c);
}

// Asfalto con marcas viales. u (X) cruza la calzada, v (Y) va a lo largo; 1 repetición = 12 m.
export function makeAsphalt() {
  const W = 512, H = 512;
  const c = document.createElement('canvas');
  c.width = W; c.height = H;
  const ctx = c.getContext('2d');
  const n = fbmTile(256, 5, [32, 16, 8, 4, 2], [0.2, 0.25, 0.25, 0.2, 0.1]);
  const rnd = rng(99);
  const img = ctx.createImageData(W, H);
  for (let y = 0; y < H; y++) {
    for (let x = 0; x < W; x++) {
      const nv = n[((y >> 1) % 256) * 256 + ((x >> 1) % 256)];
      const u = x / W;
      // rodadas de neumáticos algo más oscuras/pulidas
      const wheel = Math.exp(-Math.pow((u - 0.3) / 0.07, 2)) + Math.exp(-Math.pow((u - 0.7) / 0.07, 2));
      let g = 52 + nv * 38 - wheel * 7 + (rnd() - 0.5) * 16;
      img.data[(y * W + x) * 4] = g;
      img.data[(y * W + x) * 4 + 1] = g;
      img.data[(y * W + x) * 4 + 2] = g * 1.02;
      img.data[(y * W + x) * 4 + 3] = 255;
    }
  }
  ctx.putImageData(img, 0, 0);
  // líneas de borde (continuas)
  ctx.fillStyle = 'rgba(226,226,220,0.92)';
  ctx.fillRect(W * 0.055, 0, W * 0.012, H);
  ctx.fillRect(W * 0.933, 0, W * 0.012, H);
  // línea central discontinua (3 m de raya, 9 m de hueco en 12 m)
  ctx.fillStyle = 'rgba(232,232,226,0.95)';
  ctx.fillRect(W * 0.494, H * 0.0, W * 0.012, H * 0.25);
  // grietas sueltas
  ctx.strokeStyle = 'rgba(15,15,15,0.35)';
  ctx.lineWidth = 1;
  for (let i = 0; i < 14; i++) {
    let x = rnd() * W, y = rnd() * H;
    ctx.beginPath(); ctx.moveTo(x, y);
    for (let k = 0; k < 6; k++) { x += (rnd() - 0.5) * 40; y += rnd() * 30; ctx.lineTo(x, y); }
    ctx.stroke();
  }
  return toTexture(c, { aniso: 16 });
}

// Normal map de olas (tileable) para el agua
export function makeWaterNormal(size = 256) {
  const h = fbmTile(size, 71, [32, 16, 8, 4], [0.45, 0.3, 0.17, 0.08]);
  const c = document.createElement('canvas');
  c.width = c.height = size;
  const ctx = c.getContext('2d');
  const img = ctx.createImageData(size, size);
  const at = (x, y) => h[((y + size) % size) * size + ((x + size) % size)];
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const dx = (at(x + 1, y) - at(x - 1, y)) * 10;
      const dy = (at(x, y + 1) - at(x, y - 1)) * 10;
      const l = Math.hypot(dx, dy, 1);
      const i = (y * size + x) * 4;
      img.data[i] = (-dx / l * 0.5 + 0.5) * 255;
      img.data[i + 1] = (-dy / l * 0.5 + 0.5) * 255;
      img.data[i + 2] = (1 / l * 0.5 + 0.5) * 255;
      img.data[i + 3] = 255;
    }
  }
  ctx.putImageData(img, 0, 0);
  return toTexture(c, { srgb: false, aniso: 4 });
}

// Matrícula/otros detalles sencillos: etiqueta de texto en textura
export function makeLabelTexture(text, w = 256, h = 64) {
  const c = document.createElement('canvas');
  c.width = w; c.height = h;
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#f2f2ee'; ctx.fillRect(0, 0, w, h);
  ctx.strokeStyle = '#222'; ctx.lineWidth = 4; ctx.strokeRect(2, 2, w - 4, h - 4);
  ctx.fillStyle = '#111'; ctx.font = 'bold 40px monospace'; ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
  ctx.fillText(text, w / 2, h / 2 + 2);
  const t = new THREE.CanvasTexture(c);
  t.colorSpace = THREE.SRGBColorSpace;
  return t;
}
