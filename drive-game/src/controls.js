// Entrada: botones táctiles, inclinación del móvil, teclado y mando -> vehicle.input
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);

export class Controls {
  constructor() {
    this.keys = new Set();
    this.touch = { left: false, right: false, gas: false, brake: false, hand: false };
    this.steerMode = 'buttons'; // 'buttons' | 'tilt'
    this.invertTilt = false;
    this.tilt = 0;
    this.hasTilt = false;
    this.steer = 0;
    this.gas = 0;
    this.brake = 0;
    this.onKeyAction = null; // (accion) => void  (cámara, luces, hora, reiniciar)
    this.onShift = null;
    this._padPrev = {};

    window.addEventListener('keydown', (e) => {
      if (e.repeat) return;
      const k = e.key.toLowerCase();
      this.keys.add(k);
      if (k === 'c') this._act('cam');
      else if (k === 'l') this._act('lights');
      else if (k === 't') this._act('time');
      else if (k === 'r') this._act('reset');
      else if (k === 'e' && this.onShift) this.onShift(1);
      else if (k === 'q' && this.onShift) this.onShift(-1);
      else if (k === 'escape') this._act('settings');
      if (['arrowup', 'arrowdown', 'arrowleft', 'arrowright', ' '].includes(k)) e.preventDefault();
    });
    window.addEventListener('keyup', (e) => this.keys.delete(e.key.toLowerCase()));
    window.addEventListener('blur', () => this.keys.clear());

    // inclinación: ángulo del "volante" a partir de la gravedad vista por el sensor
    window.addEventListener('devicemotion', (e) => {
      const a = e.accelerationIncludingGravity;
      if (!a || a.x == null || a.y == null) return;
      const ang = (screen.orientation && screen.orientation.angle) || window.orientation || 0;
      // componentes en el sistema de la pantalla (x derecha, y arriba)
      let sx, sy;
      switch (((ang % 360) + 360) % 360) {
        case 90: sx = -a.y; sy = a.x; break;
        case 270: sx = a.y; sy = -a.x; break;
        case 180: sx = -a.x; sy = -a.y; break;
        default: sx = a.x; sy = a.y;
      }
      // El sensor mide la reacción a la gravedad: girar el móvil en sentido horario (como un volante
      // hacia la derecha) deja sx < 0. Por eso se invierte el signo. Si en tu móvil va al revés, hay un ajuste.
      const roll = Math.atan2(sx, Math.hypot(sy, a.z || 0.001));
      this.tilt = clamp(-roll / 0.6, -1, 1); // ~35° = giro completo
      this.hasTilt = true;
    });
  }

  _act(name) { if (this.onKeyAction) this.onKeyAction(name); }

  bindHold(el, name) {
    const set = (v) => { this.touch[name] = v; el.classList.toggle('pressed', v); };
    el.addEventListener('pointerdown', (e) => { e.preventDefault(); try { el.setPointerCapture(e.pointerId); } catch (_) {} set(true); });
    const up = (e) => { e.preventDefault(); set(false); };
    el.addEventListener('pointerup', up);
    el.addEventListener('pointercancel', up);
    el.addEventListener('lostpointercapture', () => set(false));
    el.addEventListener('contextmenu', (e) => e.preventDefault());
  }

  _pad() {
    const pads = navigator.getGamepads ? navigator.getGamepads() : [];
    for (const p of pads) {
      if (!p || !p.connected) continue;
      const ax = p.axes[0] || 0;
      const rt = p.buttons[7] ? p.buttons[7].value : 0;
      const lt = p.buttons[6] ? p.buttons[6].value : 0;
      const press = (i) => !!(p.buttons[i] && p.buttons[i].pressed);
      const edge = (i, fn) => { const k = p.index + ':' + i; const now = press(i); if (now && !this._padPrev[k]) fn(); this._padPrev[k] = now; };
      edge(3, () => this._act('cam'));
      edge(2, () => this._act('lights'));
      edge(9, () => this._act('settings'));
      edge(5, () => this.onShift && this.onShift(1));
      edge(4, () => this.onShift && this.onShift(-1));
      return { steer: Math.abs(ax) > 0.08 ? ax : 0, gas: rt, brake: lt, hand: press(0) || press(1) };
    }
    return null;
  }

  update(dt, veh) {
    const k = this.keys;
    const pad = this._pad();
    let tSteer = 0;
    if (k.has('arrowleft') || k.has('a') || this.touch.left) tSteer -= 1;
    if (k.has('arrowright') || k.has('d') || this.touch.right) tSteer += 1;
    let analog = false;
    if (this.steerMode === 'tilt' && this.hasTilt) {
      tSteer = (this.invertTilt ? -1 : 1) * this.tilt;
      const dead = 0.04;
      tSteer = Math.abs(tSteer) < dead ? 0 : tSteer - Math.sign(tSteer) * dead;
      if (k.has('arrowleft') || k.has('a')) tSteer = -1;
      if (k.has('arrowright') || k.has('d')) tSteer = 1;
      analog = true;
    }
    if (pad && Math.abs(pad.steer) > 0) { tSteer = pad.steer; analog = true; }
    const rateSteer = analog ? 12 : tSteer === 0 ? 6 : Math.sign(tSteer) !== Math.sign(this.steer) && this.steer !== 0 ? 9 : 3.4;
    this.steer += clamp(tSteer - this.steer, -rateSteer * dt, rateSteer * dt);

    let tGas = (k.has('arrowup') || k.has('w') || this.touch.gas) ? 1 : 0;
    let tBrake = (k.has('arrowdown') || k.has('s') || this.touch.brake) ? 1 : 0;
    if (pad) { tGas = Math.max(tGas, pad.gas); tBrake = Math.max(tBrake, pad.brake); }
    this.gas += clamp(tGas - this.gas, -9 * dt, 4.2 * dt);
    this.brake += clamp(tBrake - this.brake, -10 * dt, 6 * dt);

    const inp = veh.input;
    inp.steer = this.steer;
    inp.throttle = this.gas;
    inp.brake = this.brake;
    inp.handbrake = k.has(' ') || this.touch.hand || !!(pad && pad.hand);
  }
}
