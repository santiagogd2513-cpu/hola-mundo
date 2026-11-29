// Física del coche: cuerpo rígido 6-DOF + 4 suspensiones independientes +
// neumáticos (fórmula tipo "Magic Formula" simplificada con círculo de fricción) +
// motor con curva de par, caja de cambios, diferencial autoblocante, ABS y control de tracción.
// Convención local: +X derecha, +Y arriba, -Z adelante (igual que Three.js).
import { groundAt, ground, GRIP, ROLLRES, roadQuery, roadHit, spawnPoint } from './terrain.js';

const G = 9.81;
const TAU = Math.PI * 2;

export const SPEC = {
  mass: 1250,
  inertia: [2000, 2100, 650], // cabeceo (x), guiñada (y), balanceo (z)
  wheelR: 0.33,
  wheelI: 1.6,
  susp0: 0.38, // longitud máxima de la suspensión (desde el anclaje al centro de la rueda)
  wheelbase: 2.6,
  track: 1.68,
  // [x, y, z, delantera]
  mounts: [
    [-0.84, 0.08, -1.3, true],
    [0.84, 0.08, -1.3, true],
    [-0.84, 0.08, 1.3, false],
    [0.84, 0.08, 1.3, false],
  ],
  springF: 38000, springR: 36000,
  bump: 3600, rebound: 5200,
  arbF: 16000, arbR: 11000,
  // motor
  idle: 900, redline: 7400,
  torqueCurve: [
    [0, 135], [1000, 265], [2000, 340], [3000, 380], [4000, 405], [5000, 418],
    [6000, 428], [6800, 405], [7400, 350], [8000, 0],
  ],
  gears: [3.45, 2.2, 1.6, 1.2, 0.97, 0.8],
  reverse: 3.4,
  finalDrive: 3.7,
  efficiency: 0.9,
  brakeF: 1750, brakeR: 1150, handbrake: 2600,
  cd: 0.34, area: 2.0, downforce: 0.16,
};

function torqueAt(rpm) {
  const c = SPEC.torqueCurve;
  if (rpm <= c[0][0]) return c[0][1];
  for (let i = 1; i < c.length; i++) {
    if (rpm <= c[i][0]) {
      const t = (rpm - c[i - 1][0]) / (c[i][0] - c[i - 1][0]);
      return c[i - 1][1] + (c[i][1] - c[i - 1][1]) * t;
    }
  }
  return 0;
}

const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);

export class Vehicle {
  constructor() {
    this.p = [0, 5, 0];
    this.v = [0, 0, 0];
    this.w = [0, 0, 0];
    this.q = [0, 0, 0, 1];
    this.m = new Float64Array(9); // matriz de rotación (filas)
    this.wheels = SPEC.mounts.map((mt) => ({
      mx: mt[0], my: mt[1], mz: mt[2], front: mt[3],
      omega: 0, spin: 0, comp: 0, contact: false, load: 0,
      kappa: 0, alpha: 0, steer: 0, surface: 0, slip: 0,
      cpx: 0, cpy: 0, cpz: 0, nx: 0, ny: 1, nz: 0,
    }));
    // mandos
    this.input = { throttle: 0, brake: 0, steer: 0, handbrake: false };
    // ayudas
    this.assist = { abs: true, tcs: true, auto: true };
    // transmisión / motor
    this.gear = 1; // -1 marcha atrás, 0 punto muerto, 1..6
    this.rpm = SPEC.idle;
    this.shiftTimer = 0;
    this.limiter = false;
    this.steerAngle = 0;
    this.speed = 0; // m/s con signo (adelante +)
    this.latG = 0;
    this.longG = 0;
    this.slipAmount = 0;
    this.throttleApplied = 0;
    this.tcsActive = false;
    this.tcs = 1;
    this.absActive = false;
    this.lastVel = [0, 0, 0];
    this.acc = 0;
    this.onGround = true;
    this.surface = 0;
    this._updateMatrix();
  }

  // ---- posición/orientación --------------------------------------------------
  placeOnRoad(index = 0) {
    const sp = spawnPoint(index);
    this.p = [sp.x, sp.y + 0.62, sp.z];
    this.v = [0, 0, 0];
    this.w = [0, 0, 0];
    // forward local = -Z debe apuntar a (dirx, dirz) => rotación Y de ángulo yaw
    const yaw = Math.atan2(-sp.dirx, -sp.dirz);
    this.q = [0, Math.sin(yaw / 2), 0, Math.cos(yaw / 2)];
    this._updateMatrix();
    for (const w of this.wheels) { w.omega = 0; w.comp = 0; }
    this.gear = 1;
    this.rpm = SPEC.idle;
  }

  // Recolocar sobre la carretera más cercana, mirando en el sentido de la marcha
  resetToNearestRoad() {
    roadQuery(this.p[0], this.p[2]);
    const idx = roadHit.i >= 0 ? roadHit.i : 0;
    // si el rumbo actual va en contra de la dirección de la carretera, mantenerlo
    this.placeOnRoad(idx);
  }

  _updateMatrix() {
    const [x, y, z, w] = this.q;
    const xx = x * x, yy = y * y, zz = z * z;
    const xy = x * y, xz = x * z, yz = y * z, wx = w * x, wy = w * y, wz = w * z;
    const m = this.m;
    m[0] = 1 - 2 * (yy + zz); m[1] = 2 * (xy - wz); m[2] = 2 * (xz + wy);
    m[3] = 2 * (xy + wz); m[4] = 1 - 2 * (xx + zz); m[5] = 2 * (yz - wx);
    m[6] = 2 * (xz - wy); m[7] = 2 * (yz + wx); m[8] = 1 - 2 * (xx + yy);
  }

  // local -> mundo (solo rotación)
  _rot(lx, ly, lz, o) {
    const m = this.m;
    o[0] = m[0] * lx + m[1] * ly + m[2] * lz;
    o[1] = m[3] * lx + m[4] * ly + m[5] * lz;
    o[2] = m[6] * lx + m[7] * ly + m[8] * lz;
    return o;
  }

  get forwardSpeed() { return this.speed; }
  get kmh() { return Math.abs(this.speed) * 3.6; }

  shiftUp() { if (this.gear >= 0 && this.gear < 6 && this.shiftTimer <= 0) { this.gear++; this.shiftTimer = 0.2; } else if (this.gear === -1) this.gear = 0; else if (this.gear === 0) this.gear = 1; }
  shiftDown() { if (this.gear > 1 && this.shiftTimer <= 0) { this.gear--; this.shiftTimer = 0.2; } else if (this.gear === 1) this.gear = 0; else if (this.gear === 0) this.gear = -1; }

  // ---- paso de simulación --------------------------------------------------
  update(dt) {
    const h = 1 / 180;
    this._acc = (this._acc || 0) + dt;
    let n = 0;
    while (this._acc >= h && n < 12) { this.step(h); this._acc -= h; n++; }
    if (n === 12) this._acc = 0;
  }

  step(h) {
    const S = SPEC;
    const inp = this.input;
    this._updateMatrix();
    const m = this.m;
    const p = this.p, v = this.v, w = this.w;
    // ejes del coche en el mundo
    const rx = m[0], ry = m[3], rz = m[6]; // derecha
    const ux = m[1], uy = m[4], uz = m[7]; // arriba
    const fx = -m[2], fy = -m[5], fz = -m[8]; // adelante

    const speed = v[0] * fx + v[1] * fy + v[2] * fz;
    this.speed = speed;

    // ---------- gestión de pedales / marchas -----------------------------------
    let thr = clamp(inp.throttle, 0, 1);
    let brk = clamp(inp.brake, 0, 1);
    if (this.assist.auto) {
      // parado + freno => marcha atrás ; parado + acelerador => 1ª
      if (this.gear >= 0 && speed < 0.6 && brk > 0.1 && thr < 0.1) this.gear = -1;
      else if (this.gear <= 0 && speed > -0.6 && thr > 0.1 && brk < 0.1) this.gear = 1;
    }
    let driveThr = thr, driveBrk = brk;
    if (this.gear === -1) { // en reversa los pedales se invierten
      driveThr = brk; driveBrk = thr;
    }
    if (this.assist.auto && this.gear === -1 && driveBrk > 0.05 && speed < -0.6) { /* frena la marcha atrás */ }
    // freno de retención al estar casi parado sin acelerar
    let hold = 0;
    if (driveThr < 0.02 && driveBrk < 0.02 && Math.abs(speed) < 1.0) hold = 0.35;

    // ---------- dirección ------------------------------------------------------
    const av = Math.abs(speed);
    const maxSteer = 0.55 / (1 + (av / 10) * (av / 10)) + 0.02;
    const target = -inp.steer * maxSteer; // + = giro a la izquierda
    const rate = 2.6 + 3 / (1 + av / 10);
    this.steerAngle += clamp(target - this.steerAngle, -rate * h, rate * h);
    const sa = this.steerAngle;
    // Ackermann
    let dL = sa, dR = sa;
    if (Math.abs(sa) > 1e-4) {
      const L = S.wheelbase, T = S.track * 0.5, t = Math.tan(Math.abs(sa));
      const inner = Math.atan(L / (L / t - T)), outer = Math.atan(L / (L / t + T));
      if (sa > 0) { dL = inner; dR = outer; } else { dL = -outer; dR = -inner; }
    }
    this.wheels[0].steer = dL; this.wheels[1].steer = dR;

    // ---------- motor y transmisión -------------------------------------------
    const rw = this.wheels[2], rr = this.wheels[3];
    const wAvg = (rw.omega + rr.omega) * 0.5;
    const gearRatio = this.gear === -1 ? -S.reverse : this.gear === 0 ? 0 : S.gears[this.gear - 1];
    const ratio = gearRatio * S.finalDrive;
    const rpmWheels = Math.abs(wAvg * ratio) * 60 / TAU;
    let rpmEng = Math.max(S.idle, rpmWheels);
    if (this.gear !== 0 && rpmWheels < 3200 && driveThr > 0.05) {
      // embrague patinando al arrancar
      rpmEng = Math.max(rpmEng, S.idle + (3600 - S.idle) * Math.min(1, driveThr * 1.2));
    }
    if (this.gear === 0) rpmEng = S.idle + (S.redline - S.idle) * driveThr * 0.9;
    this.rpm += (rpmEng - this.rpm) * Math.min(1, h / 0.045);
    if (this.rpm > S.redline) this.limiter = true; else if (this.rpm < S.redline - 250) this.limiter = false;

    if (this.shiftTimer > 0) this.shiftTimer -= h;

    // caja automática
    if (this.assist.auto && this.gear >= 1 && this.shiftTimer <= 0) {
      const upRpm = 3000 + driveThr * 3900;
      const downRpm = 1300 + driveThr * 700;
      if (rpmWheels > upRpm && this.gear < 6) { this.gear++; this.shiftTimer = 0.22; }
      else if (driveThr > 0.85 && rpmWheels < 2300 && this.gear > 1) { this.gear--; this.shiftTimer = 0.22; }
      else if (rpmWheels < downRpm && this.gear > 1) { this.gear--; this.shiftTimer = 0.22; }
    }

    // control de tracción: limita el patinaje (en m/s) de las ruedas motrices, con suavizado
    let thrEff = driveThr;
    this.tcsActive = false;
    if (this.assist.tcs) {
      const svMax = Math.max(rw.sv || 0, rr.sv || 0);
      const excess = svMax - (1.4 + 0.16 * Math.abs(speed));
      const target = excess > 0 ? Math.max(0.18, 1 - excess * 0.35) : 1;
      this.tcs += (target - this.tcs) * Math.min(1, h / (target < this.tcs ? 0.03 : 0.12));
      if (this.tcs < 0.97) { thrEff *= this.tcs; this.tcsActive = driveThr > 0.1; }
    } else this.tcs = 1;
    this.throttleApplied = thrEff;

    let engT;
    if (this.shiftTimer > 0 || this.limiter || this.gear === 0 || (this.gear === -1 && speed < -9)) engT = 0;
    else {
      const full = torqueAt(this.rpm);
      const dir = clamp((wAvg * ratio) / 20, -1, 1); // el freno motor siempre se opone al giro
      engT = full * thrEff - (1 - thrEff) * (22 + this.rpm * 0.011) * dir;
    }
    let wheelT = engT * ratio * S.efficiency; // par total en el eje trasero (con signo)
    // diferencial autoblocante (reparto de par según diferencia de velocidad)
    const lsd = clamp(60 * (rw.omega - rr.omega), -500, 500);
    const driveTorque = [0, 0, wheelT * 0.5 - lsd, wheelT * 0.5 + lsd];

    // ---------- fuerzas -------------------------------------------------------
    let Fx = 0, Fy = -S.mass * G, Fz = 0; // fuerza total (mundo)
    let Tx = 0, Ty = 0, Tz = 0; // par total (mundo)
    const tmp = [0, 0, 0];
    this.onGround = false;
    let slipMax = 0;
    this.absActive = false;

    // 1ª pasada: compresiones
    for (let i = 0; i < 4; i++) {
      const wh = this.wheels[i];
      this._rot(wh.mx, wh.my, wh.mz, tmp);
      const mx = p[0] + tmp[0], my = p[1] + tmp[1], mz = p[2] + tmp[2];
      wh.mxw = mx; wh.myw = my; wh.mzw = mz;
      wh.rx = tmp[0]; wh.ry = tmp[1]; wh.rz = tmp[2];
      groundAt(mx, mz, ground);
      const nx = ground.nx, ny = ground.ny, nz = ground.nz;
      const upDotN = ux * nx + uy * ny + uz * nz;
      wh.contact = false;
      wh.nx = nx; wh.ny = ny; wh.nz = nz;
      wh.surface = ground.surface;
      if (upDotN > 0.2) {
        const gx = mx, gy = ground.h, gz = mz;
        const t = ((gx - mx) * nx + (gy - my) * ny + (gz - mz) * nz) / -upDotN;
        const comp = S.susp0 + S.wheelR - t;
        if (comp > 0) {
          wh.contact = true;
          wh.t = t;
          wh.comp = Math.min(comp, S.susp0 + 0.05);
          wh.over = Math.max(0, comp - (S.susp0 - 0.02));
        } else wh.comp += (0 - wh.comp) * 0.3;
      } else wh.comp += (0 - wh.comp) * 0.3;
    }

    const arbF = (this.wheels[0].comp - this.wheels[1].comp) * S.arbF;
    const arbR = (this.wheels[2].comp - this.wheels[3].comp) * S.arbR;
    const arb = [arbF, -arbF, arbR, -arbR];

    const R = S.wheelR;
    for (let i = 0; i < 4; i++) {
      const wh = this.wheels[i];
      const front = wh.front;
      let Tb = 0;
      const brakeMax = front ? S.brakeF : S.brakeR;
      Tb = brakeMax * Math.max(driveBrk, hold);
      if (!front && inp.handbrake) Tb = Math.max(Tb, S.handbrake);

      if (!wh.contact) {
        wh.load = 0; wh.kappa = 0; wh.alpha = 0; wh.slip = 0;
        // rueda en el aire: gira libre
        wh.omega += h * driveTorque[i] / S.wheelI;
        wh.omega *= 1 - 0.4 * h;
        if (Tb > 0) wh.omega = this._applyBrake(wh.omega, Tb, h);
        wh.spin += wh.omega * h;
        continue;
      }
      this.onGround = true;
      // velocidad del punto de contacto
      const mxw = wh.mxw, myw = wh.myw, mzw = wh.mzw;
      const nx = wh.nx, ny = wh.ny, nz = wh.nz;
      const cpx = mxw - ux * wh.t, cpy = myw - uy * wh.t, cpz = mzw - uz * wh.t;
      wh.cpx = cpx; wh.cpy = cpy; wh.cpz = cpz;
      const rx0 = cpx - p[0], ry0 = cpy - p[1], rz0 = cpz - p[2];
      const vcx = v[0] + (w[1] * rz0 - w[2] * ry0);
      const vcy = v[1] + (w[2] * rx0 - w[0] * rz0);
      const vcz = v[2] + (w[0] * ry0 - w[1] * rx0);

      // ---- suspensión
      const rmx = wh.rx, rmy = wh.ry, rmz = wh.rz;
      const vmx = v[0] + (w[1] * rmz - w[2] * rmy);
      const vmy = v[1] + (w[2] * rmx - w[0] * rmz);
      const vmz = v[2] + (w[0] * rmy - w[1] * rmx);
      const compVel = -(vmx * nx + vmy * ny + vmz * nz);
      const k = front ? S.springF : S.springR;
      let Fn = k * wh.comp + (compVel > 0 ? S.bump : S.rebound) * compVel + arb[i];
      if (wh.over > 0) Fn += 140000 * wh.over;
      if (Fn < 0) Fn = 0;
      wh.load = Fn;

      // ---- base del neumático
      const sx = Math.cos(wh.steer), sy = Math.sin(wh.steer);
      let fx0 = fx * sx - rx * sy, fy0 = fy * sx - ry * sy, fz0 = fz * sx - rz * sy;
      const fdn = fx0 * nx + fy0 * ny + fz0 * nz;
      fx0 -= nx * fdn; fy0 -= ny * fdn; fz0 -= nz * fdn;
      const fl = Math.hypot(fx0, fy0, fz0) || 1;
      fx0 /= fl; fy0 /= fl; fz0 /= fl;
      // lateral = forward × normal
      const lx = fy0 * nz - fz0 * ny, ly = fz0 * nx - fx0 * nz, lz = fx0 * ny - fy0 * nx;

      const vlong = vcx * fx0 + vcy * fy0 + vcz * fz0;
      const vlat = vcx * lx + vcy * ly + vcz * lz;

      const grip = GRIP[wh.surface] * 1.12 * (1 - 0.00003 * (Fn - 3000));
      const muFz = Math.max(grip * Fn, 1);

      const Vw = wh.omega * R;
      const sv = Vw - vlong;
      const kappa = sv / Math.max(1.0, Math.abs(vlong));
      const aSlip = vlat / (Math.abs(vlong) + 1.5);
      let fxT = Math.sin(1.55 * Math.atan(10 * kappa));
      let fyT = -Math.sin(1.5 * Math.atan(9.5 * aSlip));
      // círculo de fricción
      const mag = Math.hypot(fxT, fyT);
      if (mag > 1) { fxT /= mag; fyT /= mag; }
      let Ftx = fxT * muFz;
      const Fty = fyT * muFz;
      // límite de estabilidad numérica (no invertir el deslizamiento en un paso)
      const lim = (S.wheelI / (R * R)) * Math.abs(sv) / h + 20;
      if (Math.abs(Ftx) > lim) Ftx = Math.sign(Ftx) * lim;

      wh.kappa = kappa; wh.alpha = aSlip; wh.sv = sv;
      wh.slip = Math.min(2, Math.hypot(kappa * 1.5, aSlip * 4));
      if (wh.slip > slipMax) slipMax = wh.slip;

      // resistencia a la rodadura
      const roll = -ROLLRES[wh.surface] * 0.011 * Fn * (vlong / (Math.abs(vlong) + 0.6));

      // ---- dinámica de la rueda
      let om = wh.omega + h * (driveTorque[i] - Ftx * R) / S.wheelI;
      let Tbe = Tb;
      if (Tbe > 0 && this.assist.abs && kappa < -0.2 && Math.abs(vlong) > 3) { Tbe *= 0.3; this.absActive = true; }
      if (Tbe > 0) om = this._applyBrake(om, Tbe, h);
      wh.omega = om;
      wh.spin += om * h;

      // ---- fuerza total sobre el coche
      const Fa = Ftx + roll;
      const fxw = Fn * nx + Fa * fx0 + Fty * lx;
      const fyw = Fn * ny + Fa * fy0 + Fty * ly;
      const fzw = Fn * nz + Fa * fz0 + Fty * lz;
      Fx += fxw; Fy += fyw; Fz += fzw;
      Tx += ry0 * fzw - rz0 * fyw;
      Ty += rz0 * fxw - rx0 * fzw;
      Tz += rx0 * fyw - ry0 * fxw;
    }
    this.slipAmount = slipMax;

    // ---------- aerodinámica ---------------------------------------------------
    const vsp = Math.hypot(v[0], v[1], v[2]);
    const dragK = 0.5 * 1.2 * S.cd * S.area;
    Fx -= dragK * vsp * v[0]; Fy -= dragK * vsp * v[1]; Fz -= dragK * vsp * v[2];
    const down = 0.5 * 1.2 * S.downforce * S.area * speed * Math.abs(speed) * 0.5;
    Fx -= ux * down; Fy -= uy * down; Fz -= uz * down;

    // ---------- chasis contra el suelo (bajos, techo) ---------------------------
    const pts = CHASSIS_PTS;
    for (let k = 0; k < pts.length; k++) {
      this._rot(pts[k][0], pts[k][1], pts[k][2], tmp);
      const px = p[0] + tmp[0], py = p[1] + tmp[1], pz = p[2] + tmp[2];
      groundAt(px, pz, ground);
      const depth = ground.h - py;
      if (depth > 0) {
        const nx = ground.nx, ny = ground.ny, nz = ground.nz;
        const vx = v[0] + (w[1] * tmp[2] - w[2] * tmp[1]);
        const vy = v[1] + (w[2] * tmp[0] - w[0] * tmp[2]);
        const vz = v[2] + (w[0] * tmp[1] - w[1] * tmp[0]);
        const vn = vx * nx + vy * ny + vz * nz;
        let Fn = 160000 * depth - 7000 * vn;
        if (Fn < 0) Fn = 0;
        const tvx = vx - nx * vn, tvy = vy - ny * vn, tvz = vz - nz * vn;
        const tv = Math.hypot(tvx, tvy, tvz);
        const ft = Math.min(0.6 * Fn, 6000) / (tv + 0.2);
        const fxw = Fn * nx - ft * tvx, fyw = Fn * ny - ft * tvy, fzw = Fn * nz - ft * tvz;
        Fx += fxw; Fy += fyw; Fz += fzw;
        Tx += tmp[1] * fzw - tmp[2] * fyw;
        Ty += tmp[2] * fxw - tmp[0] * fzw;
        Tz += tmp[0] * fyw - tmp[1] * fxw;
      }
    }

    // ---------- integración ----------------------------------------------------
    const im = 1 / S.mass;
    v[0] += Fx * im * h; v[1] += Fy * im * h; v[2] += Fz * im * h;
    // par al sistema local, ecuación de Euler, de vuelta al mundo
    const tbx = m[0] * Tx + m[3] * Ty + m[6] * Tz;
    const tby = m[1] * Tx + m[4] * Ty + m[7] * Tz;
    const tbz = m[2] * Tx + m[5] * Ty + m[8] * Tz;
    let wbx = m[0] * w[0] + m[3] * w[1] + m[6] * w[2];
    let wby = m[1] * w[0] + m[4] * w[1] + m[7] * w[2];
    let wbz = m[2] * w[0] + m[5] * w[1] + m[8] * w[2];
    const [Ia, Ib, Ic] = S.inertia;
    const gx = (tbx - (wby * Ic * wbz - wbz * Ib * wby)) / Ia;
    const gy = (tby - (wbz * Ia * wbx - wbx * Ic * wbz)) / Ib;
    const gz = (tbz - (wbx * Ib * wby - wby * Ia * wbx)) / Ic;
    wbx += gx * h; wby += gy * h; wbz += gz * h;
    const damp = 1 - 0.25 * h;
    wbx *= damp; wby *= damp; wbz *= damp;
    w[0] = m[0] * wbx + m[1] * wby + m[2] * wbz;
    w[1] = m[3] * wbx + m[4] * wby + m[5] * wbz;
    w[2] = m[6] * wbx + m[7] * wby + m[8] * wbz;

    p[0] += v[0] * h; p[1] += v[1] * h; p[2] += v[2] * h;
    const q = this.q;
    const hx = w[0] * 0.5 * h, hy = w[1] * 0.5 * h, hz = w[2] * 0.5 * h;
    const qx = q[0], qy = q[1], qz = q[2], qw = q[3];
    q[0] = qx + (hx * qw + hy * qz - hz * qy);
    q[1] = qy + (hy * qw + hz * qx - hx * qz);
    q[2] = qz + (hz * qw + hx * qy - hy * qx);
    q[3] = qw - (hx * qx + hy * qy + hz * qz);
    const ql = Math.hypot(q[0], q[1], q[2], q[3]);
    q[0] /= ql; q[1] /= ql; q[2] /= ql; q[3] /= ql;

    // G laterales/longitudinales (suavizado) para cámara y sonido
    const ax = (v[0] - this.lastVel[0]) / h, ay = (v[1] - this.lastVel[1]) / h, az = (v[2] - this.lastVel[2]) / h;
    this.lastVel = [v[0], v[1], v[2]];
    const lg = (ax * rx + ay * ry + az * rz) / G, ng = (ax * fx + ay * fy + az * fz) / G;
    this.latG += (lg - this.latG) * 0.02;
    this.longG += (ng - this.longG) * 0.02;

    if (!(isFinite(p[0] + p[1] + p[2] + q[0] + q[1] + q[2] + q[3])) || p[1] < -6) this.resetToNearestRoad();
  }

  _applyBrake(om, Tb, h) {
    const dw = (Tb * h) / SPEC.wheelI;
    if (Math.abs(om) <= dw) return 0;
    return om - Math.sign(om) * dw;
  }
}

const CHASSIS_PTS = [
  [-0.8, -0.32, -1.95], [0.8, -0.32, -1.95], [-0.8, -0.32, 1.9], [0.8, -0.32, 1.9],
  [0, -0.32, 0],
  [-0.68, 0.7, -0.5], [0.68, 0.7, -0.5], [-0.68, 0.7, 0.7], [0.68, 0.7, 0.7],
];
