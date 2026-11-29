// Un "piloto" sigue la carretera (pure pursuit). Comprueba que el coche es estable
// a velocidad, se mantiene en la calzada y mide el tiempo de vuelta parcial.
import { Vehicle } from '../src/vehicle.js';
import { road, roadQuery, roadHit, ROAD_HALF } from '../src/terrain.js';

const TARGET_KMH = Number(process.argv[2] || 110);
const SECONDS = Number(process.argv[3] || 120);
const c = new Vehicle(); c.placeOnRoad(0);
let idx = 0, t = 0, maxOff = 0, minUp = 1, maxLat = 0, offTime = 0, maxSlip = 0;
const look = () => 7 + c.kmh * 0.12;
for (let step = 0; step < 60 * SECONDS; step++) {
  roadQuery(c.p[0], c.p[2]); idx = roadHit.i;
  const ahead = Math.round(look() / 6);
  const j = (idx + ahead) % road.n;
  const dx = road.x[j] - c.p[0], dz = road.z[j] - c.p[2];
  // coordenadas locales: derecha = (m0,m3,m6), adelante = (-m2,-m5,-m8)
  const m = c.m;
  const lr = dx * m[0] + dz * m[6], lf = dx * -m[2] + dz * -m[8];
  const err = Math.atan2(lr, lf);
  c.input.steer = Math.max(-1, Math.min(1, err * 2.2));
  // velocidad objetivo según curvatura próxima
  const k = (idx + ahead * 3) % road.n;
  const a1 = Math.atan2(road.tx[idx], road.tz[idx]), a2 = Math.atan2(road.tx[k], road.tz[k]);
  let da = Math.abs(a2 - a1); if (da > Math.PI) da = 2 * Math.PI - da;
  const tgt = Math.min(TARGET_KMH, 190 - da * 260);
  c.input.throttle = c.kmh < tgt ? Math.min(1, (tgt - c.kmh) / 15) : 0;
  c.input.brake = c.kmh > tgt + 6 ? Math.min(1, (c.kmh - tgt) / 30) : 0;
  c.update(1 / 60); t += 1 / 60;
  maxOff = Math.max(maxOff, roadHit.dist);
  if (roadHit.dist > ROAD_HALF) offTime += 1 / 60;
  minUp = Math.min(minUp, c.m[4]);
  maxLat = Math.max(maxLat, Math.abs(c.latG));
  maxSlip = Math.max(maxSlip, c.slipAmount);
  if (step % (60 * 10) === 0) console.log(`${t.toFixed(0)}s  ${c.kmh.toFixed(0)} km/h  G${c.gear}  idx ${idx}/${road.n}  off ${roadHit.dist.toFixed(1)} m  up ${c.m[4].toFixed(2)}`);
}
const dist = (idx / road.n * road.length / 1000).toFixed(2);
console.log(`recorrido ~${dist} km | desvío máx ${maxOff.toFixed(1)} m | fuera de asfalto ${offTime.toFixed(1)} s | up mín ${minUp.toFixed(2)} | latG máx ${maxLat.toFixed(2)} | slip máx ${maxSlip.toFixed(2)}`);
if (minUp < 0.6) { console.error('FALLO: el coche se inclinó demasiado/volcó'); process.exitCode = 1; }
else console.log('OK');
