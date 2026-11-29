// Piloto automático sencillo (persecución de punto): sigue la carretera.
// Sirve como modo de paseo relajado y para probar la física sin tocar nada.
import { road, roadQuery, roadHit } from './terrain.js';

export function autopilot(veh, targetKmh = 105) {
  roadQuery(veh.p[0], veh.p[2]);
  const idx = roadHit.i;
  if (idx < 0) return;
  const look = 7 + veh.kmh * 0.12;
  const ahead = Math.max(2, Math.round(look / 6));
  const j = (idx + ahead) % road.n;
  const m = veh.m;
  const dx = road.x[j] - veh.p[0], dz = road.z[j] - veh.p[2];
  const lr = dx * m[0] + dz * m[6], lf = dx * -m[2] + dz * -m[8];
  const err = Math.atan2(lr, lf);
  veh.input.steer = Math.max(-1, Math.min(1, err * 2.2));
  // velocidad según la curva más cercana
  const k = (idx + ahead * 3) % road.n;
  const a1 = Math.atan2(road.tx[idx], road.tz[idx]), a2 = Math.atan2(road.tx[k], road.tz[k]);
  let da = Math.abs(a2 - a1);
  if (da > Math.PI) da = 2 * Math.PI - da;
  const tgt = Math.min(targetKmh, 190 - da * 260);
  veh.input.throttle = veh.kmh < tgt ? Math.min(1, (tgt - veh.kmh) / 15) : 0;
  veh.input.brake = veh.kmh > tgt + 6 ? Math.min(1, (veh.kmh - tgt) / 30) : 0;
  veh.input.handbrake = false;
}
