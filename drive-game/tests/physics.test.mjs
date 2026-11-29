// Prueba de la física sin gráficos: reposo, aceleración, frenada, giro, marcha atrás.
import { Vehicle } from '../src/vehicle.js';
import { road } from '../src/terrain.js';

const log = (...a) => console.log(...a);
const fail = (m) => { console.error('FALLO:', m); process.exitCode = 1; };

log('carretera:', road.n, 'puntos,', (road.length / 1000).toFixed(2), 'km');

// 1) Reposo: el coche parado debe quedarse quieto
{
  const c = new Vehicle(); c.placeOnRoad(10);
  for (let i = 0; i < 60 * 6; i++) c.update(1 / 60);
  const v = Math.hypot(...c.v);
  log('reposo: v=', v.toFixed(4), 'm/s  y=', c.p[1].toFixed(3), 'comp=', c.wheels.map((w) => w.comp.toFixed(3)).join(','));
  if (v > 0.1) fail('el coche parado se mueve');
}
// 2) Aceleración (sobre terreno real: orientativo)
{
  const c = new Vehicle(); c.placeOnRoad(10);
  c.input.throttle = 1;
  let t = 0, t100 = null, vmax = 0;
  const gl = [];
  for (let i = 0; i < 60 * 25; i++) {
    c.update(1 / 60); t += 1 / 60;
    if (t100 === null && c.kmh >= 100) t100 = t;
    vmax = Math.max(vmax, c.kmh);
    if (i % 120 === 0) gl.push(`${t.toFixed(0)}s:${c.kmh.toFixed(0)}km/h G${c.gear} ${c.rpm.toFixed(0)}rpm`);
    if (!isFinite(c.p[0])) { fail('NaN'); break; }
  }
  log('0-100:', t100 ? t100.toFixed(1) + 's' : 'no alcanzado', ' vmax:', vmax.toFixed(0), 'km/h');
  log(gl.join(' | '));
  if (!t100 || t100 > 9 || t100 < 2.5) fail('0-100 fuera de rango razonable: ' + t100);
}
// 3) Frenada desde 100
{
  const c = new Vehicle(); c.placeOnRoad(10);
  c.input.throttle = 1;
  for (let i = 0; i < 60 * 20 && c.kmh < 100; i++) c.update(1 / 60);
  const x0 = [...c.p]; c.input.throttle = 0; c.input.brake = 1;
  let t = 0;
  while (c.kmh > 3 && t < 12) { c.update(1 / 60); t += 1 / 60; }
  const d = Math.hypot(c.p[0] - x0[0], c.p[2] - x0[2]);
  log('frenada 100->0:', t.toFixed(2), 's,', d.toFixed(1), 'm');
  if (d < 25 || d > 70) fail('distancia de frenada rara: ' + d);
}
// 4) Giro a velocidad media: debe virar sin volcar ni NaN
{
  const c = new Vehicle(); c.placeOnRoad(10);
  c.input.throttle = 0.6;
  for (let i = 0; i < 60 * 12; i++) c.update(1 / 60);
  const speed = c.kmh;
  c.input.steer = 1;
  let maxLat = 0, up = 1;
  for (let i = 0; i < 60 * 4; i++) { c.update(1 / 60); maxLat = Math.max(maxLat, Math.abs(c.latG)); up = c.m[4]; }
  log('giro a', speed.toFixed(0), 'km/h -> latG máx', maxLat.toFixed(2), ' up.y=', up.toFixed(2), ' ahora', c.kmh.toFixed(0), 'km/h');
  if (up < 0.5) fail('volcó en un giro normal');
}
// 5) Marcha atrás con el freno estando parado
{
  const c = new Vehicle(); c.placeOnRoad(10);
  for (let i = 0; i < 60 * 2; i++) c.update(1 / 60);
  c.input.brake = 1;
  for (let i = 0; i < 60 * 4; i++) c.update(1 / 60);
  log('marcha atrás: gear', c.gear, 'speed', c.speed.toFixed(1), 'm/s');
  if (c.speed > -2) fail('no va marcha atrás');
}
log(process.exitCode ? 'HAY FALLOS' : 'todo OK');
