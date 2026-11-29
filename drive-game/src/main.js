import * as THREE from 'three';
import { World, QUALITY, TIMES, CHUNK } from './world.js';
import { Vehicle, SPEC } from './vehicle.js';
import { CarModel, PAINTS } from './carModel.js';
import { Controls } from './controls.js';
import { CarAudio } from './audio.js';
import { autopilot } from './autopilot.js';
import { road, baseHeight, groundHeight, spawnPoint, SURFACE } from './terrain.js';

const $ = (id) => document.getElementById(id);
const params = new URLSearchParams(location.search);

// ------------------------------------------------------------------ ajustes --
const DEFAULTS = {
  quality: 'medium', steer: 'buttons', invert: 0, gear: 'auto', abs: 1, tcs: 1, sound: 1, auto: 0, paint: 0, time: 1,
};
let settings = { ...DEFAULTS };
try { Object.assign(settings, JSON.parse(localStorage.getItem('openroadsim') || '{}')); } catch (_) {}
if (params.get('q')) settings.quality = params.get('q');
if (params.get('time')) settings.time = Number(params.get('time'));
if (params.get('auto')) settings.auto = Number(params.get('auto'));
if (!QUALITY[settings.quality]) settings.quality = 'medium';
const save = () => { try { localStorage.setItem('openroadsim', JSON.stringify(settings)); } catch (_) {} };

// Calidad inicial según el dispositivo (la primera vez)
if (!localStorage.getItem('openroadsim') && !params.get('q')) {
  const mobile = /Android|iPhone|iPad/i.test(navigator.userAgent);
  const cores = navigator.hardwareConcurrency || 4;
  settings.quality = mobile ? (cores >= 8 ? 'medium' : 'low') : 'high';
}

// ------------------------------------------------------------------ render --
const canvas = $('gl');
const renderer = new THREE.WebGLRenderer({
  canvas, antialias: QUALITY[settings.quality].aa, powerPreference: 'high-performance', alpha: false, stencil: false,
});
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.outputColorSpace = THREE.SRGBColorSpace;
let prTarget = Math.min(window.devicePixelRatio || 1, QUALITY[settings.quality].pr);
let prCur = prTarget;
renderer.setPixelRatio(prCur);
renderer.setSize(innerWidth, innerHeight);

const scene = new THREE.Scene();
scene.fog = new THREE.Fog(0xb4cde6, 100, 600);
const camera = new THREE.PerspectiveCamera(62, innerWidth / innerHeight, 0.25, 7000);

const world = new World(scene, renderer, settings.quality);
const vehicle = new Vehicle();
const car = new CarModel(PAINTS[settings.paint % PAINTS.length].hex);
scene.add(car.group);
const controls = new Controls();
const audio = new CarAudio();
audio.enabled = !!settings.sound;

vehicle.placeOnRoad(0);
vehicle.assist.abs = !!settings.abs;
vehicle.assist.tcs = !!settings.tcs;
vehicle.assist.auto = settings.gear === 'auto';
controls.steerMode = settings.steer;
controls.invertTilt = !!settings.invert;
let autoDrive = !!settings.auto;
world.setTime(settings.time);
car.setLights(TIMES[world.timeIndex].night === 1);

addEventListener('resize', () => {
  renderer.setSize(innerWidth, innerHeight);
  camera.aspect = innerWidth / innerHeight;
  camera.updateProjectionMatrix();
});

// -------------------------------------------------------------------- HUD --
const rpmbar = $('rpmbar');
const SEGS = 26;
for (let i = 0; i < SEGS; i++) {
  const s = document.createElement('i');
  const f = i / SEGS;
  if (f > 0.88) s.className = 'red'; else if (f > 0.74) s.className = 'hot';
  rpmbar.appendChild(s);
}
const segEls = [...rpmbar.children];
const hud = { speed: -1, gear: '', rpmN: -1, assist: '', fps: 0 };

let toastTimer = 0;
function toast(msg) {
  const t = $('toast');
  t.textContent = msg;
  t.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.remove('show'), 1600);
}

controls.bindHold($('btnL'), 'left');
controls.bindHold($('btnR'), 'right');
controls.bindHold($('btnGas'), 'gas');
controls.bindHold($('btnBrake'), 'brake');
controls.bindHold($('btnHand'), 'hand');

const tap = (id, fn) => {
  const el = $(id);
  el.addEventListener('pointerdown', (e) => { e.preventDefault(); fn(); });
};
let camMode = Number(params.get('cam') || 0);
const CAMS = ['Cámara trasera', 'Cámara capó', 'Cámara interior'];
function cycleCam() { camMode = (camMode + 1) % 3; toast(CAMS[camMode]); }
function toggleLights() { car.setLights(!car.lightsOn); toast(car.lightsOn ? 'Luces encendidas' : 'Luces apagadas'); }
function cycleTime() {
  world.setTime(world.timeIndex + 1);
  settings.time = world.timeIndex; save();
  car.setLights(TIMES[world.timeIndex].night === 1);
  toast(TIMES[world.timeIndex].name);
}
function resetCar() { vehicle.resetToNearestRoad(); controls.gas = controls.brake = controls.steer = 0; toast('De vuelta a la carretera'); }
let paused = false;
function openSettings(open) {
  $('settings').hidden = !open;
  paused = open;
  if (open) { syncSettingsUI(); controls.touch.gas = controls.touch.brake = false; }
}
tap('btnCam', cycleCam);
tap('btnLights', toggleLights);
tap('btnTime', cycleTime);
tap('btnReset', resetCar);
tap('btnSettings', () => openSettings(true));
tap('btnShiftUp', () => shift(1));
tap('btnShiftDown', () => shift(-1));
function shift(d) {
  if (vehicle.assist.auto) {
    vehicle.assist.auto = false; settings.gear = 'manual'; save(); toast('Caja manual');
  }
  if (d > 0) vehicle.shiftUp(); else vehicle.shiftDown();
}
controls.onShift = shift;
controls.onKeyAction = (a) => {
  if (!started) return;
  if (a === 'cam') cycleCam();
  else if (a === 'lights') toggleLights();
  else if (a === 'time') cycleTime();
  else if (a === 'reset') resetCar();
  else if (a === 'settings') openSettings($('settings').hidden);
};

// ---- panel de ajustes
function bindSeg(id, getVal, onPick) {
  const el = $(id);
  el.addEventListener('click', (e) => {
    const b = e.target.closest('button');
    if (!b) return;
    onPick(b.dataset.v);
    syncSettingsUI();
    save();
  });
  return () => [...el.children].forEach((b) => b.classList.toggle('sel', String(getVal()) === b.dataset.v));
}
const syncers = [
  bindSeg('segQuality', () => settings.quality, (v) => setQuality(v)),
  bindSeg('segSteer', () => settings.steer, (v) => { settings.steer = v; controls.steerMode = v; document.body.classList.toggle('tilt', v === 'tilt'); }),
  bindSeg('segInvert', () => settings.invert, (v) => { settings.invert = Number(v); controls.invertTilt = !!settings.invert; }),
  bindSeg('segGear', () => settings.gear, (v) => { settings.gear = v; vehicle.assist.auto = v === 'auto'; }),
  bindSeg('segAbs', () => settings.abs, (v) => { settings.abs = Number(v); vehicle.assist.abs = !!settings.abs; }),
  bindSeg('segTcs', () => settings.tcs, (v) => { settings.tcs = Number(v); vehicle.assist.tcs = !!settings.tcs; }),
  bindSeg('segSound', () => settings.sound, (v) => { settings.sound = Number(v); audio.setEnabled(!!settings.sound); }),
  bindSeg('segAuto', () => settings.auto, (v) => { settings.auto = Number(v); autoDrive = !!settings.auto; }),
];
const sw = $('swatches');
PAINTS.forEach((p, i) => {
  const b = document.createElement('button');
  b.style.background = '#' + p.hex.toString(16).padStart(6, '0');
  b.title = p.name;
  b.addEventListener('click', () => { settings.paint = i; car.setPaint(p.hex); syncSettingsUI(); save(); });
  sw.appendChild(b);
});
function syncSettingsUI() {
  syncers.forEach((f) => f());
  [...sw.children].forEach((b, i) => b.classList.toggle('sel', i === settings.paint));
  $('rowInvert').style.display = settings.steer === 'tilt' ? '' : 'none';
}
$('closeSettings').addEventListener('click', () => openSettings(false));
document.body.classList.toggle('tilt', settings.steer === 'tilt');

function setQuality(key) {
  settings.quality = key;
  world.setQuality(key);
  prTarget = Math.min(window.devicePixelRatio || 1, QUALITY[key].pr);
  prCur = prTarget;
  renderer.setPixelRatio(prCur);
  renderer.setSize(innerWidth, innerHeight);
  world.stream(vehicle.p[0], vehicle.p[2], 25);
  toast('Calidad: ' + QUALITY[key].name);
}

// ---------------------------------------------------------------- minimapa --
const mm = $('minimap');
const mctx = mm.getContext('2d');
const MAP_R = 2600;
const base = document.createElement('canvas');
base.width = base.height = mm.width;
(function drawBase() {
  const c = base.getContext('2d');
  const S = base.width, N = 88;
  c.fillStyle = '#10222e'; c.fillRect(0, 0, S, S);
  const cell = S / N;
  for (let j = 0; j < N; j++) {
    for (let i = 0; i < N; i++) {
      const x = ((i + 0.5) / N * 2 - 1) * MAP_R, z = ((j + 0.5) / N * 2 - 1) * MAP_R;
      const h = baseHeight(x, z);
      let col;
      if (h < -2) col = '#12394d'; else if (h < 1.5) col = '#c8bb8d';
      else if (h < 40) col = '#4d7a3a'; else if (h < 85) col = '#6b8a45';
      else if (h < 120) col = '#8c8a7a'; else col = '#e8edf0';
      c.fillStyle = col; c.fillRect(i * cell, j * cell, cell + 0.6, cell + 0.6);
    }
  }
  c.strokeStyle = 'rgba(20,20,20,0.9)'; c.lineWidth = 7; c.lineJoin = 'round';
  const path = () => { c.beginPath(); for (let i = 0; i <= road.n; i += 3) { const k = i % road.n; const px = (road.x[k] / MAP_R * 0.5 + 0.5) * S, pz = (road.z[k] / MAP_R * 0.5 + 0.5) * S; if (i === 0) c.moveTo(px, pz); else c.lineTo(px, pz); } c.closePath(); };
  path(); c.stroke();
  c.strokeStyle = '#ffd34d'; c.lineWidth = 4; path(); c.stroke();
})();
function drawMinimap() {
  const S = mm.width;
  mctx.clearRect(0, 0, S, S);
  mctx.save();
  mctx.beginPath(); mctx.arc(S / 2, S / 2, S / 2 - 2, 0, Math.PI * 2); mctx.clip();
  mctx.drawImage(base, 0, 0);
  const px = (vehicle.p[0] / MAP_R * 0.5 + 0.5) * S, pz = (vehicle.p[2] / MAP_R * 0.5 + 0.5) * S;
  const fx = -vehicle.m[2], fz = -vehicle.m[8];
  const ang = Math.atan2(fz, fx);
  mctx.translate(px, pz); mctx.rotate(ang);
  mctx.fillStyle = '#ff3b30'; mctx.strokeStyle = '#fff'; mctx.lineWidth = 3;
  mctx.beginPath(); mctx.moveTo(14, 0); mctx.lineTo(-9, 9); mctx.lineTo(-5, 0); mctx.lineTo(-9, -9); mctx.closePath();
  mctx.fill(); mctx.stroke();
  mctx.restore();
}

// ------------------------------------------------------------------ cámara --
const camState = { pos: new THREE.Vector3(), dir: new THREE.Vector3(0, 0, -1), init: false, bob: 0 };
const tv = new THREE.Vector3(), tq = new THREE.Quaternion(), tv2 = new THREE.Vector3();
function updateCamera(dt) {
  const m = vehicle.m;
  const speed = vehicle.speed;
  const av = Math.abs(speed);
  const carPos = car.group.position;
  const fwd = tv.set(-m[2], 0, -m[8]);
  if (fwd.lengthSq() < 1e-4) fwd.copy(camState.dir); else fwd.normalize();
  if (!camState.init) { camState.dir.copy(fwd); camState.init = true; }
  const kd = 1 - Math.exp(-dt * (3.2 + Math.min(av, 40) * 0.07));
  camState.dir.lerp(fwd, kd).normalize();
  const fovTarget = camMode === 0 ? 60 + Math.min(av * 0.28, 20) : 66 + Math.min(av * 0.2, 14);
  camera.fov += (fovTarget - camera.fov) * Math.min(1, dt * 4);
  camera.updateProjectionMatrix();
  if (camMode === 3) { // cámara orbital (solo para depuración / capturas)
    const a = window.__orbit || 0.6, r = window.__orbitR || 6.5;
    camera.position.set(carPos.x + Math.cos(a) * r, carPos.y + (window.__orbitH ?? 1.6), carPos.z + Math.sin(a) * r);
    camera.lookAt(carPos.x, carPos.y + 0.2, carPos.z);
    camState.pos.copy(camera.position);
  } else if (camMode === 0) {
    const dist = 5.9 + Math.min(av * 0.018, 1.2);
    const h = 1.85 - Math.min(av * 0.006, 0.35);
    const target = tv2.copy(carPos).addScaledVector(camState.dir, -dist);
    target.y = carPos.y + h;
    const k = 1 - Math.exp(-dt * 11);
    if (camState.pos.lengthSq() === 0) camState.pos.copy(target);
    camState.pos.lerp(target, k);
    camState.pos.y = Math.max(camState.pos.y, groundHeight(camState.pos.x, camState.pos.z) + 0.8);
    camera.position.copy(camState.pos);
    camera.lookAt(carPos.x + camState.dir.x * 3.2, carPos.y + 0.75, carPos.z + camState.dir.z * 3.2);
    car.group.visible = true;
  } else {
    const local = camMode === 1 ? car.hood : car.eye;
    tq.set(vehicle.q[0], vehicle.q[1], vehicle.q[2], vehicle.q[3]);
    tv2.copy(local).applyQuaternion(tq).add(carPos);
    camState.bob += av * dt * 0.8;
    const bump = vehicle.onGround ? Math.sin(camState.bob * 6) * 0.004 * Math.min(1, av / 20) : 0;
    camera.position.set(tv2.x, tv2.y + bump, tv2.z);
    camera.quaternion.copy(tq);
    // inclinar un poco la vista hacia el interior de la curva
    camera.rotateY(-vehicle.input.steer * 0.05 * Math.min(1, av / 15));
    camState.pos.copy(camera.position);
    car.group.visible = true;
  }
}

// ----------------------------------------------------------------- bucle --
let started = false;
let last = performance.now();
let frameAvg = 16;
let slowT = 0, fastT = 0, fpsTimer = 0, frames = 0, mmTimer = 0;

function frame(now) {
  requestAnimationFrame(frame);
  let dt = (now - last) / 1000;
  last = now;
  if (dt > 0.1) dt = 0.1;
  frameAvg += (dt * 1000 - frameAvg) * 0.05;

  if (started && !paused) {
    if (autoDrive) autopilot(vehicle, 100);
    else controls.update(dt, vehicle);
    vehicle.update(dt);
  }
  car.sync(vehicle);
  car.setBrake(started ? Math.max(vehicle.input.brake > 0.05 && vehicle.gear !== -1 ? 1 : 0, vehicle.gear === -1 ? 0.5 : 0) : 0);
  updateCamera(dt);
  world.update(dt, car.group.position, camera);

  // sonido
  audio.update({
    rpm: vehicle.rpm, throttle: vehicle.throttleApplied, speed: vehicle.speed, slip: vehicle.slipAmount,
    limiter: vehicle.limiter, shifting: vehicle.shiftTimer > 0, onGround: vehicle.onGround,
    rough: vehicle.wheels[0].surface !== SURFACE.ASPHALT,
  });

  // HUD
  if (started) updateHud(dt);

  // resolución dinámica: si el móvil no llega a ~45 fps, baja la resolución interna
  if (started && !paused) {
    if (frameAvg > 24) { slowT += dt; fastT = 0; } else if (frameAvg < 15) { fastT += dt; slowT = 0; } else { slowT = fastT = 0; }
    if (slowT > 1.6 && prCur > 0.55) { prCur = Math.max(0.55, prCur - 0.12); renderer.setPixelRatio(prCur); renderer.setSize(innerWidth, innerHeight); slowT = 0; }
    else if (fastT > 6 && prCur < prTarget) { prCur = Math.min(prTarget, prCur + 0.08); renderer.setPixelRatio(prCur); renderer.setSize(innerWidth, innerHeight); fastT = 0; }
  }
  renderer.render(scene, camera);
}

function updateHud(dt) {
  const kmh = Math.round(vehicle.kmh);
  if (kmh !== hud.speed) { hud.speed = kmh; $('speed').textContent = kmh; }
  const g = vehicle.gear === -1 ? 'R' : vehicle.gear === 0 ? 'N' : String(vehicle.gear);
  const gtxt = (vehicle.assist.auto ? 'D' : 'M') + (g === 'R' || g === 'N' ? '' : '') + g;
  const label = g === 'R' || g === 'N' ? g : gtxt;
  if (label !== hud.gear) { hud.gear = label; $('gear').textContent = label; }
  const n = Math.round(Math.min(1, vehicle.rpm / SPEC.redline) * SEGS);
  if (n !== hud.rpmN) { hud.rpmN = n; segEls.forEach((e, i) => e.classList.toggle('on', i < n)); }
  const a = (vehicle.tcsActive ? '<b>TCS</b> ' : '') + (vehicle.absActive ? '<b>ABS</b> ' : '') + (autoDrive ? 'AUTO ' : '');
  if (a !== hud.assist) { hud.assist = a; $('assists').innerHTML = a; }
  frames++; fpsTimer += dt; mmTimer += dt;
  if (fpsTimer > 0.5) {
    const fps = Math.round(frames / fpsTimer);
    $('fps').textContent = fps + ' fps · ×' + prCur.toFixed(2);
    frames = 0; fpsTimer = 0;
  }
  if (mmTimer > 0.08) { mmTimer = 0; drawMinimap(); }
}

// ----------------------------------------------------------------- carga --
async function boot() {
  const sp = spawnPoint(0);
  const bar = $('bar').firstElementChild;
  try {
    await world.prewarm(sp.x, sp.z, (p) => { bar.style.width = Math.round(p * 100) + '%'; });
    // dejar que el coche se asiente sobre la suspensión
    for (let i = 0; i < 90; i++) vehicle.update(1 / 60);
    bar.style.width = '100%';
    $('status').textContent = 'Listo';
    const btn = $('startBtn');
    btn.disabled = false;
    const go = () => {
      started = true;
      audio.start();
      $('loading').hidden = true;
      $('hud').hidden = false;
      if (settings.steer === 'tilt') document.body.classList.add('tilt');
      try { if (document.documentElement.requestFullscreen) document.documentElement.requestFullscreen().catch(() => {}); } catch (_) {}
      try { if (screen.orientation && screen.orientation.lock) screen.orientation.lock('landscape').catch(() => {}); } catch (_) {}
      toast('¡Buen viaje!');
    };
    btn.addEventListener('click', go);
    if (params.get('start')) go();
  } catch (e) {
    $('err').textContent = 'Error al iniciar: ' + (e && e.stack || e);
    console.error(e);
  }
}
window.addEventListener('error', (e) => { const el = $('err'); if (el) el.textContent += '\n' + e.message; });

requestAnimationFrame(frame);
boot();

// Para pruebas
window.__game = { vehicle, world, car, scene, camera, renderer, controls, settings, setCam: (m) => { camMode = m; }, setAuto: (v) => { autoDrive = !!v; }, resetCar };
