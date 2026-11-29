// Mundo visual: cielo, luz, terreno por trozos, carretera, árboles, rocas, agua.
import * as THREE from 'three';
import { Sky } from 'three/examples/jsm/objects/Sky.js';
import { mergeGeometries } from 'three/examples/jsm/utils/BufferGeometryUtils.js';
import { terrainHeight, groundHeight, roadQuery, roadHit, road, ROAD_HALF, baseHeight } from './terrain.js';
import { Noise2D, smoothstep, hash2, clamp } from './noise.js';
import { makeGroundDetail, makeAsphalt, makeWaterNormal } from './textures.js';

export const CHUNK = 200;

export const QUALITY = {
  low: { name: 'Bajo', radius: 2, treeRing: 1, shadow: 0, pr: 1.0, aa: false, treeStep: 13 },
  medium: { name: 'Medio', radius: 3, treeRing: 2, shadow: 1024, pr: 1.25, aa: false, treeStep: 10 },
  high: { name: 'Alto', radius: 4, treeRing: 2, shadow: 2048, pr: 1.75, aa: true, treeStep: 8 },
};

// Momentos del día
export const TIMES = [
  {
    name: 'Mañana', elev: 17, azim: 105, turb: 3, ray: 2.4, mie: 0.004, mieG: 0.8,
    sun: 0xffe2bf, sunI: 3.0, hemiSky: 0xbcd4ee, hemiGnd: 0x5a5a48, hemiI: 0.9,
    fog: 0xbdcbd6, exposure: 0.62, env: 1.0, night: 0,
  },
  {
    name: 'Mediodía', elev: 56, azim: 180, turb: 2.6, ray: 2.6, mie: 0.003, mieG: 0.8,
    sun: 0xfff4e6, sunI: 4.4, hemiSky: 0xa9c8ee, hemiGnd: 0x56563f, hemiI: 1.1,
    fog: 0xa7c4e4, exposure: 0.5, env: 0.9, night: 0,
  },
  {
    name: 'Atardecer', elev: 4.2, azim: 262, turb: 8, ray: 2.6, mie: 0.006, mieG: 0.88,
    sun: 0xff9a55, sunI: 4.2, hemiSky: 0xe3a98a, hemiGnd: 0x4a3d30, hemiI: 1.15,
    fog: 0xdca98a, exposure: 0.85, env: 1.0, night: 0,
  },
  {
    name: 'Noche', elev: -24, azim: 30, turb: 2, ray: 0.3, mie: 0.001, mieG: 0.7,
    sun: 0x6f86c4, sunI: 0.35, hemiSky: 0x1b2a4a, hemiGnd: 0x07090d, hemiI: 0.45,
    fog: 0x070c16, exposure: 0.7, env: 0.3, night: 1, moonElev: 38, moonAzim: 200,
  },
];

const C = (hex) => new THREE.Color(hex);
const COL = {
  sand: C(0xcbbd92), grass1: C(0x4a6a28), grass2: C(0x7b8d3a), grass3: C(0x30451d),
  dry: C(0xa09a55), rock: C(0x7c766c), rock2: C(0x5f5a54), snow: C(0xe6edf1),
  gravel: C(0x6a665e), mud: C(0x5c4a33), forest: C(0x2c4019),
};

export class World {
  constructor(scene, renderer, quality = 'medium') {
    this.scene = scene;
    this.renderer = renderer;
    this.q = QUALITY[quality];
    this.chunks = new Map();
    this.queue = [];
    this.noise = new Noise2D(2024);
    this.timeIndex = 1;
    this.t = 0;

    this.detail = makeGroundDetail(256);
    this.detail.anisotropy = Math.min(8, renderer.capabilities.getMaxAnisotropy());

    this.terrainMat = new THREE.MeshStandardMaterial({
      vertexColors: true, map: this.detail, bumpMap: this.detail, bumpScale: 2.2, roughness: 0.97, metalness: 0,
    });
    this.terrainMat.map.repeat.set(1, 1);

    this._buildSky();
    this._buildLights();
    this._buildRoad();
    this._buildPosts();
    this._buildWater();
    this._buildTreeGeometries();
    this.setQuality(quality);
    this.setTime(this.timeIndex);
  }

  // ---------------------------------------------------------------- cielo ----
  _buildSky() {
    this.sky = new Sky();
    this.sky.scale.setScalar(6000);
    this.scene.add(this.sky);
    const u = this.sky.material.uniforms;
    u.turbidity.value = 5; u.rayleigh.value = 1.8; u.mieCoefficient.value = 0.004; u.mieDirectionalG.value = 0.8;
    this.skyScene = new THREE.Scene();
    this.skyEnv = new Sky();
    this.skyEnv.scale.setScalar(100);
    this.skyScene.add(this.skyEnv);
    this.pmrem = new THREE.PMREMGenerator(this.renderer);
    this.envRT = null;

    // estrellas
    const N = 1600;
    const pos = new Float32Array(N * 3);
    const rnd = (s) => { s = Math.sin(s * 127.1) * 43758.5453; return s - Math.floor(s); };
    for (let i = 0; i < N; i++) {
      const th = rnd(i + 1) * Math.PI * 2, ph = Math.acos(rnd(i + 77) * 0.96 + 0.04);
      pos[i * 3] = Math.sin(ph) * Math.cos(th) * 4000;
      pos[i * 3 + 1] = Math.cos(ph) * 4000;
      pos[i * 3 + 2] = Math.sin(ph) * Math.sin(th) * 4000;
    }
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(pos, 3));
    this.stars = new THREE.Points(g, new THREE.PointsMaterial({
      color: 0xffffff, size: 1.8, sizeAttenuation: false, transparent: true, opacity: 0, fog: false, depthWrite: false,
    }));
    this.stars.frustumCulled = false;
    this.scene.add(this.stars);

    // luna
    this.moon = new THREE.Mesh(
      new THREE.SphereGeometry(110, 24, 16),
      new THREE.MeshBasicMaterial({ color: 0xeef2ff, fog: false, toneMapped: false })
    );
    this.moon.visible = false;
    this.scene.add(this.moon);
  }

  _buildLights() {
    this.sunLight = new THREE.DirectionalLight(0xffffff, 3);
    this.sunLight.castShadow = false;
    this.sunLight.shadow.camera.left = -75; this.sunLight.shadow.camera.right = 75;
    this.sunLight.shadow.camera.top = 75; this.sunLight.shadow.camera.bottom = -75;
    this.sunLight.shadow.camera.near = 1; this.sunLight.shadow.camera.far = 600;
    this.sunLight.shadow.bias = -0.0004;
    this.sunLight.shadow.normalBias = 0.35;
    this.scene.add(this.sunLight, this.sunLight.target);
    this.hemi = new THREE.HemisphereLight(0xbcd4ee, 0x555544, 0.9);
    this.scene.add(this.hemi);
    this.sunDir = new THREE.Vector3(0, 1, 0);
  }

  setTime(i) {
    this.timeIndex = ((i % TIMES.length) + TIMES.length) % TIMES.length;
    const T = TIMES[this.timeIndex];
    const dir = new THREE.Vector3();
    const phi = THREE.MathUtils.degToRad(90 - T.elev), theta = THREE.MathUtils.degToRad(T.azim);
    dir.setFromSphericalCoords(1, phi, theta);
    this.sunDir.copy(dir);
    for (const s of [this.sky, this.skyEnv]) {
      const u = s.material.uniforms;
      u.sunPosition.value.copy(dir);
      u.turbidity.value = T.turb; u.rayleigh.value = T.ray;
      u.mieCoefficient.value = T.mie; u.mieDirectionalG.value = T.mieG;
    }
    this.sunLight.color.set(T.sun);
    this.sunLight.intensity = T.sunI;
    this.hemi.color.set(T.hemiSky); this.hemi.groundColor.set(T.hemiGnd); this.hemi.intensity = T.hemiI;
    this.fogColor = C(T.fog);
    this.scene.fog.color.copy(this.fogColor);
    this.renderer.toneMappingExposure = T.exposure;
    this.stars.material.opacity = T.night ? 0.95 : 0;
    this.nightFactor = T.night;
    // luz de luna: la luz direccional pasa a ser la luna
    if (T.night) {
      const md = new THREE.Vector3().setFromSphericalCoords(1, THREE.MathUtils.degToRad(90 - T.moonElev), THREE.MathUtils.degToRad(T.moonAzim));
      this.lightDir = md;
      this.moon.visible = true;
      this.moonDir = md;
    } else {
      this.lightDir = dir;
      this.moon.visible = false;
    }
    // entorno para reflejos de la carrocería
    if (this.envRT) this.envRT.dispose();
    this.envRT = this.pmrem.fromScene(this.skyScene, 0.0, 1, 2000);
    this.scene.environment = this.envRT.texture;
    this.scene.environmentIntensity = T.env;
    this.scene.background = null;
    this._applyFog();
  }

  _applyFog() {
    const far = (this.q.radius + 0.4) * CHUNK;
    this.scene.fog.near = far * 0.18;
    this.scene.fog.far = far * 0.98;
    if (this.water) this.water.material.color.copy(this._waterColor());
  }

  _waterColor() {
    const T = TIMES[this.timeIndex];
    return T.night ? C(0x050c14) : C(0x103e52);
  }

  // ------------------------------------------------------------- calidad ----
  setQuality(key) {
    this.qualityKey = key;
    this.q = QUALITY[key];
    const sl = this.sunLight;
    if (this.q.shadow) {
      sl.castShadow = true;
      sl.shadow.mapSize.set(this.q.shadow, this.q.shadow);
      if (sl.shadow.map) { sl.shadow.map.dispose(); sl.shadow.map = null; }
    } else sl.castShadow = false;
    this.renderer.shadowMap.enabled = !!this.q.shadow;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    this.scene.traverse((o) => { if (o.material) o.material.needsUpdate = true; });
    // reconstruir trozos
    for (const ch of this.chunks.values()) this._disposeChunk(ch);
    this.chunks.clear();
    this.queue.length = 0;
    this.lastCx = this.lastCz = 1e9;
    this._applyFog();
  }

  // -------------------------------------------------------------- carretera
  _buildRoad() {
    const n = road.n;
    const pos = new Float32Array((n + 1) * 2 * 3);
    const nor = new Float32Array((n + 1) * 2 * 3);
    const uv = new Float32Array((n + 1) * 2 * 2);
    let dist = 0;
    for (let i = 0; i <= n; i++) {
      const a = i % n, b = (i + 1) % n;
      const tx = road.tx[a], tz = road.tz[a];
      // derecha = (−tz, tx) en el plano XZ visto con z hacia delante... usamos producto con up
      const rx = -tz, rz = tx; // perpendicular a la derecha de la marcha (x,z)
      const y = road.y[a] + 0.045;
      const hx = rx * ROAD_HALF, hz = rz * ROAD_HALF;
      pos.set([road.x[a] - hx, y, road.z[a] - hz, road.x[a] + hx, y, road.z[a] + hz], i * 6);
      nor.set([0, 1, 0, 0, 1, 0], i * 6);
      uv.set([0, dist / 12, 1, dist / 12], i * 4);
      dist += Math.hypot(road.x[b] - road.x[a], road.z[b] - road.z[a]);
    }
    const idx = [];
    for (let i = 0; i < n; i++) {
      const a = i * 2, b = i * 2 + 1, c = (i + 1) * 2, d = (i + 1) * 2 + 1;
      idx.push(a, c, b, b, c, d);
    }
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(pos, 3));
    g.setAttribute('normal', new THREE.BufferAttribute(nor, 3));
    g.setAttribute('uv', new THREE.BufferAttribute(uv, 2));
    g.setIndex(idx);
    g.computeBoundingSphere();
    this.asphalt = makeAsphalt();
    this.asphalt.anisotropy = Math.min(16, this.renderer.capabilities.getMaxAnisotropy());
    const mat = new THREE.MeshStandardMaterial({
      map: this.asphalt, roughness: 0.88, metalness: 0,
      polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -2, side: THREE.DoubleSide,
    });
    this.roadMesh = new THREE.Mesh(g, mat);
    this.roadMesh.receiveShadow = true;
    this.roadMesh.frustumCulled = false;
    this.scene.add(this.roadMesh);
  }

  // Postes delineadores a ambos lados de la carretera
  _buildPosts() {
    const step = 7; // cada ~42 m
    const count = Math.floor(road.n / step) * 2;
    const geo = new THREE.BoxGeometry(0.13, 0.95, 0.13);
    geo.translate(0, 0.475, 0);
    const mat = new THREE.MeshStandardMaterial({ color: 0xe8e8e2, roughness: 0.6 });
    const reflect = new THREE.MeshStandardMaterial({ color: 0xaa1111, roughness: 0.4, emissive: 0x330000 });
    const rgeo = new THREE.BoxGeometry(0.15, 0.16, 0.14);
    rgeo.translate(0, 0.78, 0);
    const posts = new THREE.InstancedMesh(geo, mat, count);
    const refl = new THREE.InstancedMesh(rgeo, reflect, count);
    const m = new THREE.Matrix4();
    let k = 0;
    for (let i = 0; i < road.n; i += step) {
      for (const side of [-1, 1]) {
        const x = road.x[i] + -road.tz[i] * (ROAD_HALF + 1.4) * side;
        const z = road.z[i] + road.tx[i] * (ROAD_HALF + 1.4) * side;
        const y = groundHeight(x, z);
        m.makeTranslation(x, y, z);
        posts.setMatrixAt(k, m); refl.setMatrixAt(k, m); k++;
      }
    }
    posts.count = refl.count = k;
    posts.frustumCulled = refl.frustumCulled = false;
    posts.castShadow = true;
    this.scene.add(posts, refl);
  }

  // ------------------------------------------------------------------ agua --
  _buildWater() {
    const normal = makeWaterNormal(256);
    normal.repeat.set(600, 600);
    this.waterNormal = normal;
    const mat = new THREE.MeshPhysicalMaterial({
      color: 0x103e52, roughness: 0.06, metalness: 0.0, transparent: true, opacity: 0.88,
      normalMap: normal, normalScale: new THREE.Vector2(0.35, 0.35), envMapIntensity: 1.4,
      clearcoat: 0.6, clearcoatRoughness: 0.1,
    });
    this.water = new THREE.Mesh(new THREE.PlaneGeometry(12000, 12000), mat);
    this.water.rotation.x = -Math.PI / 2;
    this.water.position.y = 0;
    this.scene.add(this.water);
  }

  // ---------------------------------------------------------------- árboles --
  _buildTreeGeometries() {
    const paint = (g, color) => {
      const c = new THREE.Color(color);
      const n = g.attributes.position.count;
      const arr = new Float32Array(n * 3);
      g.computeBoundingBox();
      const y0 = g.boundingBox.min.y, y1 = g.boundingBox.max.y;
      for (let i = 0; i < n; i++) {
        const t = (g.attributes.position.getY(i) - y0) / Math.max(0.01, y1 - y0);
        const k = 0.55 + 0.6 * t; // más oscuro abajo, más claro arriba
        arr[i * 3] = c.r * k; arr[i * 3 + 1] = c.g * k; arr[i * 3 + 2] = c.b * k;
      }
      g.setAttribute('color', new THREE.BufferAttribute(arr, 3));
      return g;
    };
    const jitter = (g, amt, seed) => {
      const p = g.attributes.position;
      for (let i = 0; i < p.count; i++) {
        const s = Math.sin((p.getX(i) * 12.9898 + p.getY(i) * 78.233 + p.getZ(i) * 37.719 + seed) * 43758.5453);
        const f = (s - Math.floor(s) - 0.5) * amt;
        p.setXYZ(i, p.getX(i) + f, p.getY(i) + f * 0.6, p.getZ(i) - f);
      }
      g.computeVertexNormals();
      return g;
    };
    // Pino
    const trunk = paint(new THREE.CylinderGeometry(0.18, 0.28, 3.0, 6).translate(0, 1.5, 0), 0x4a3524);
    const cones = [];
    const layers = [[3.1, 1.9, 2.2], [4.6, 1.55, 2.0], [6.0, 1.15, 1.8], [7.3, 0.75, 1.6]];
    for (const [y, r, h] of layers) cones.push(paint(jitter(new THREE.ConeGeometry(r, h, 7).translate(0, y + h / 2 - 0.2, 0), 0.18, y), 0x2f5a2c));
    this.pineGeo = mergeGeometries([trunk, ...cones]);
    // Frondoso
    const trunk2 = paint(new THREE.CylinderGeometry(0.2, 0.34, 2.6, 6).translate(0, 1.3, 0), 0x5b4630);
    const blobs = [
      paint(jitter(new THREE.IcosahedronGeometry(2.1, 1).translate(0, 4.1, 0), 0.5, 1), 0x4f7a2e),
      paint(jitter(new THREE.IcosahedronGeometry(1.5, 1).translate(1.2, 3.5, 0.4), 0.4, 2), 0x5c8a34),
      paint(jitter(new THREE.IcosahedronGeometry(1.4, 1).translate(-1.0, 3.7, -0.5), 0.4, 3), 0x467132),
    ];
    this.broadGeo = mergeGeometries([trunk2.toNonIndexed(), ...blobs]);
    // Roca
    this.rockGeo = jitter(new THREE.IcosahedronGeometry(1, 1), 0.45, 9);
    this.treeMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.9, flatShading: true });
    this.rockMat = new THREE.MeshStandardMaterial({ color: 0x7d776d, roughness: 0.95, flatShading: true });
  }

  // ----------------------------------------------------------------- trozos --
  _chunkKey(cx, cz) { return cx + ',' + cz; }

  _resFor(ring) { return ring <= 1 ? 48 : ring === 2 ? 24 : 12; }

  _buildTerrain(cx, cz, seg) {
    const step = CHUNK / seg;
    const x0 = cx * CHUNK, z0 = cz * CHUNK;
    const n1 = seg + 3;
    const H = new Float32Array(n1 * n1);
    for (let j = -1; j <= seg + 1; j++) {
      for (let i = -1; i <= seg + 1; i++) H[(j + 1) * n1 + (i + 1)] = terrainHeight(x0 + i * step, z0 + j * step);
    }
    const vx = seg + 1;
    const nGrid = vx * vx;
    const nSkirt = vx * 4;
    const pos = new Float32Array((nGrid + nSkirt) * 3);
    const nor = new Float32Array((nGrid + nSkirt) * 3);
    const col = new Float32Array((nGrid + nSkirt) * 3);
    const uv = new Float32Array((nGrid + nSkirt) * 2);
    const tmp = new THREE.Color();
    const SK = 7;
    for (let j = 0; j <= seg; j++) {
      for (let i = 0; i <= seg; i++) {
        const k = j * vx + i;
        const x = x0 + i * step, z = z0 + j * step;
        const hc = H[(j + 1) * n1 + (i + 1)];
        const hl = H[(j + 1) * n1 + i], hr = H[(j + 1) * n1 + (i + 2)];
        const hd = H[j * n1 + (i + 1)], hu = H[(j + 2) * n1 + (i + 1)];
        let nx = (hl - hr), nz = (hd - hu), ny = 2 * step;
        const l = Math.hypot(nx, ny, nz);
        nx /= l; ny /= l; nz /= l;
        pos[k * 3] = x; pos[k * 3 + 1] = hc; pos[k * 3 + 2] = z;
        nor[k * 3] = nx; nor[k * 3 + 1] = ny; nor[k * 3 + 2] = nz;
        uv[k * 2] = x / 9; uv[k * 2 + 1] = z / 9;
        this._terrainColor(x, z, hc, ny, tmp);
        col[k * 3] = tmp.r; col[k * 3 + 1] = tmp.g; col[k * 3 + 2] = tmp.b;
      }
    }
    // faldones para tapar grietas entre resoluciones distintas
    const edges = [
      (t) => [t, 0], (t) => [t, seg], (t) => [0, t], (t) => [seg, t],
    ];
    for (let e = 0; e < 4; e++) {
      for (let t = 0; t <= seg; t++) {
        const [i, j] = edges[e](t);
        const src = j * vx + i, dst = nGrid + e * vx + t;
        pos[dst * 3] = pos[src * 3]; pos[dst * 3 + 1] = pos[src * 3 + 1] - SK; pos[dst * 3 + 2] = pos[src * 3 + 2];
        nor[dst * 3] = nor[src * 3]; nor[dst * 3 + 1] = nor[src * 3 + 1]; nor[dst * 3 + 2] = nor[src * 3 + 2];
        col[dst * 3] = col[src * 3]; col[dst * 3 + 1] = col[src * 3 + 1]; col[dst * 3 + 2] = col[src * 3 + 2];
        uv[dst * 2] = uv[src * 2]; uv[dst * 2 + 1] = uv[src * 2 + 1];
      }
    }
    const idx = [];
    for (let j = 0; j < seg; j++) {
      for (let i = 0; i < seg; i++) {
        const a = j * vx + i, b = a + 1, c = a + vx, d = c + 1;
        idx.push(a, c, b, b, c, d);
      }
    }
    for (let e = 0; e < 4; e++) {
      for (let t = 0; t < seg; t++) {
        const [i0, j0] = edges[e](t), [i1, j1] = edges[e](t + 1);
        const a = j0 * vx + i0, b = j1 * vx + i1;
        const c = nGrid + e * vx + t, d = nGrid + e * vx + t + 1;
        idx.push(a, b, c, b, d, c, a, c, b, b, c, d); // ambos sentidos (se ve desde fuera sea cual sea el borde)
      }
    }
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(pos, 3));
    g.setAttribute('normal', new THREE.BufferAttribute(nor, 3));
    g.setAttribute('color', new THREE.BufferAttribute(col, 3));
    g.setAttribute('uv', new THREE.BufferAttribute(uv, 2));
    g.setIndex(idx);
    g.boundingSphere = new THREE.Sphere(new THREE.Vector3(x0 + CHUNK / 2, 40, z0 + CHUNK / 2), CHUNK * 0.9 + 120);
    g.boundingBox = null;
    const mesh = new THREE.Mesh(g, this.terrainMat);
    mesh.receiveShadow = true;
    return mesh;
  }

  _terrainColor(x, z, h, ny, out) {
    roadQuery(x, z);
    const d = roadHit.dist;
    const nv = this.noise.get(x / 38, z / 38) * 0.5 + this.noise.get(x / 9, z / 9) * 0.25;
    // base según altura
    if (h < 1.9) out.copy(COL.sand).multiplyScalar(0.92 + nv * 0.15);
    else {
      out.copy(COL.grass1).lerp(COL.grass2, clamp(nv * 1.5 + 0.5, 0, 1));
      out.lerp(COL.grass3, smoothstep(30, 95, h) * 0.7);
      out.lerp(COL.dry, clamp(this.noise.get(x / 140 + 9, z / 140) * 1.2 + 0.15, 0, 1) * 0.65);
      out.lerp(COL.forest, clamp(this.noise.get(x / 70 - 30, z / 70 + 12) * 1.4, 0, 1) * 0.55);
      out.multiplyScalar(0.86 + this.noise.get(x / 4.5, z / 4.5) * 0.12);
      out.lerp(COL.sand, 1 - smoothstep(1.9, 3.6, h));
    }
    // pendiente -> roca
    const rock = smoothstep(0.86, 0.66, ny);
    if (rock > 0) out.lerp(nv > 0.05 ? COL.rock : COL.rock2, rock);
    out.lerp(COL.rock, smoothstep(95, 120, h) * 0.6);
    out.lerp(COL.snow, smoothstep(128 + nv * 14, 142 + nv * 14, h) * (0.35 + 0.65 * ny));
    // cuneta/gravilla junto al asfalto
    if (d < ROAD_HALF + 2.6) out.lerp(COL.gravel, (1 - smoothstep(ROAD_HALF + 0.3, ROAD_HALF + 2.6, d)) * 0.85);
    return out;
  }

  _buildTrees(cx, cz, ring) {
    const group = new THREE.Group();
    const stepM = this.q.treeStep;
    const x0 = cx * CHUNK, z0 = cz * CHUNK;
    const nCell = Math.floor(CHUNK / stepM);
    const cell = CHUNK / nCell;
    const pines = [], broads = [], rocks = [];
    for (let j = 0; j < nCell; j++) {
      for (let i = 0; i < nCell; i++) {
        const gi = cx * nCell + i, gj = cz * nCell + j;
        const x = x0 + (i + hash2(gi, gj, 1) * 0.9 + 0.05) * cell;
        const z = z0 + (j + hash2(gi, gj, 2) * 0.9 + 0.05) * cell;
        const h = terrainHeight(x, z);
        if (h < 2.4 || h > 108) continue;
        roadQuery(x, z);
        const d = roadHit.dist;
        if (d < ROAD_HALF + 7) continue;
        const e = 1.5;
        const sx = terrainHeight(x + e, z) - h, sz = terrainHeight(x, z + e) - h;
        const slope = Math.hypot(sx, sz) / e;
        const dens = this.noise.get(x / 190 + 40, z / 190 - 20) * 0.5 + 0.5 + this.noise.get(x / 45, z / 45) * 0.12;
        const r = hash2(gi, gj, 3);
        // rocas en pendientes
        if (slope > 0.55 && r < 0.45) rocks.push([x, h - 0.2, z, 0.8 + hash2(gi, gj, 4) * 2.2, hash2(gi, gj, 5)]);
        if (slope > 0.62) continue;
        if (dens < 0.5 || r > (dens - 0.4) * 1.5) continue;
        const pineBias = smoothstep(25, 75, h) + (this.noise.get(x / 120, z / 120) * 0.4);
        const s = 0.75 + hash2(gi, gj, 6) * 0.95;
        const arr = hash2(gi, gj, 7) < pineBias ? pines : broads;
        arr.push([x, h - 0.15, z, s, hash2(gi, gj, 8)]);
      }
    }
    const make = (geo, mat, list, shadow) => {
      if (!list.length) return;
      const im = new THREE.InstancedMesh(geo, mat, list.length);
      const m = new THREE.Matrix4(), q = new THREE.Quaternion(), s = new THREE.Vector3(), p = new THREE.Vector3();
      const c = new THREE.Color();
      for (let k = 0; k < list.length; k++) {
        const [x, y, z, sc, r] = list[k];
        q.setFromAxisAngle(THREE.Object3D.DEFAULT_UP, r * 6.283);
        s.set(sc * (0.9 + r * 0.25), sc * (0.9 + (1 - r) * 0.3), sc * (0.9 + r * 0.25));
        p.set(x, y, z);
        m.compose(p, q, s);
        im.setMatrixAt(k, m);
        c.setHSL(0.26 + (r - 0.5) * 0.06, 0.45 + r * 0.2, 0.62 + (1 - r) * 0.5 * 0.4);
        im.setColorAt(k, c);
      }
      im.castShadow = shadow;
      im.receiveShadow = true;
      im.instanceMatrix.needsUpdate = true;
      group.add(im);
    };
    make(this.pineGeo, this.treeMat, pines, ring <= 1);
    make(this.broadGeo, this.treeMat, broads, ring <= 1);
    // rocas
    if (rocks.length) {
      const im = new THREE.InstancedMesh(this.rockGeo, this.rockMat, rocks.length);
      const m = new THREE.Matrix4(), q = new THREE.Quaternion(), s = new THREE.Vector3(), p = new THREE.Vector3();
      const c = new THREE.Color();
      for (let k = 0; k < rocks.length; k++) {
        const [x, y, z, sc, r] = rocks[k];
        q.setFromEuler(new THREE.Euler(r * 3, r * 9, r * 5));
        s.set(sc * 1.3, sc * 0.9, sc);
        p.set(x, y + sc * 0.25, z);
        m.compose(p, q, s);
        im.setMatrixAt(k, m);
        c.setHSL(0.08, 0.06, 0.28 + r * 0.22);
        im.setColorAt(k, c);
      }
      im.castShadow = ring <= 1; im.receiveShadow = true;
      group.add(im);
    }
    return group;
  }

  _makeChunk(cx, cz, ring) {
    const seg = this._resFor(ring);
    const terrain = this._buildTerrain(cx, cz, seg);
    const ch = { cx, cz, seg, ring, terrain, trees: null };
    this.scene.add(terrain);
    if (ring <= this.q.treeRing) {
      ch.trees = this._buildTrees(cx, cz, ring);
      this.scene.add(ch.trees);
    }
    return ch;
  }

  _disposeChunk(ch) {
    this.scene.remove(ch.terrain);
    ch.terrain.geometry.dispose();
    if (ch.trees) {
      this.scene.remove(ch.trees);
      ch.trees.traverse((o) => { if (o.isInstancedMesh) o.dispose(); });
    }
  }

  _desired(cx0, cz0) {
    const R = this.q.radius;
    const want = [];
    for (let dz = -R; dz <= R; dz++) {
      for (let dx = -R; dx <= R; dx++) {
        if (Math.hypot(dx, dz) > R + 0.5) continue;
        const ring = Math.max(Math.abs(dx), Math.abs(dz));
        want.push({ cx: cx0 + dx, cz: cz0 + dz, ring, d: dx * dx + dz * dz });
      }
    }
    want.sort((a, b) => a.d - b.d);
    return want;
  }

  // Construye lo necesario alrededor de (x,z). budgetMs limita el trabajo por llamada.
  stream(x, z, budgetMs = 6) {
    const cx0 = Math.floor(x / CHUNK), cz0 = Math.floor(z / CHUNK);
    const want = this._desired(cx0, cz0);
    const wantKeys = new Set(want.map((w) => this._chunkKey(w.cx, w.cz)));
    for (const [k, ch] of this.chunks) {
      if (!wantKeys.has(k)) { this._disposeChunk(ch); this.chunks.delete(k); }
    }
    const t0 = performance.now();
    let built = 0;
    for (const w of want) {
      const k = this._chunkKey(w.cx, w.cz);
      const cur = this.chunks.get(k);
      const needsTrees = w.ring <= this.q.treeRing;
      if (cur) {
        const seg = this._resFor(w.ring);
        const hasTrees = !!cur.trees;
        if (cur.seg === seg && hasTrees === needsTrees) continue;
      }
      if (built > 0 && performance.now() - t0 > budgetMs) break;
      if (cur) { this._disposeChunk(cur); }
      this.chunks.set(k, this._makeChunk(w.cx, w.cz, w.ring));
      built++;
    }
    return built;
  }

  pending(x, z) {
    const cx0 = Math.floor(x / CHUNK), cz0 = Math.floor(z / CHUNK);
    let n = 0;
    for (const w of this._desired(cx0, cz0)) {
      const cur = this.chunks.get(this._chunkKey(w.cx, w.cz));
      if (!cur || cur.seg !== this._resFor(w.ring) || !!cur.trees !== (w.ring <= this.q.treeRing)) n++;
    }
    return n;
  }

  // Todo cerca del jugador (carga inicial, con barra de progreso)
  async prewarm(x, z, onProgress) {
    const total = this.pending(x, z);
    let guard = 0;
    while (this.pending(x, z) > 0 && guard++ < 400) {
      this.stream(x, z, 40);
      if (onProgress) onProgress(1 - this.pending(x, z) / Math.max(1, total));
      await new Promise((r) => setTimeout(r, 0));
    }
  }

  // ------------------------------------------------------------ cada frame --
  update(dt, carPos, camera) {
    this.t += dt;
    // cielo y estrellas siguen a la cámara
    this.sky.position.copy(camera.position);
    this.stars.position.copy(camera.position);
    if (this.moon.visible) {
      this.moon.position.copy(camera.position).addScaledVector(this.moonDir, 3600);
      this.moon.lookAt(camera.position);
    }
    // sol/luna: la sombra sigue al coche
    const ld = this.lightDir;
    this.sunLight.target.position.set(carPos.x, carPos.y, carPos.z);
    this.sunLight.position.set(carPos.x + ld.x * 250, carPos.y + ld.y * 250, carPos.z + ld.z * 250);
    this.sunLight.target.updateMatrixWorld();
    // agua: sigue a la cámara con paso discreto para que las olas no "naden"
    const snap = 20 / 1;
    this.water.position.x = Math.round(camera.position.x / snap) * snap;
    this.water.position.z = Math.round(camera.position.z / snap) * snap;
    this.waterNormal.offset.set(this.t * 0.012, this.t * 0.008);
    this.stream(carPos.x, carPos.z, 5);
  }
}
