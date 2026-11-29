// Sonido sintetizado con WebAudio: motor (según RPM/carga), viento y chirrido de neumáticos.
export class CarAudio {
  constructor() {
    this.ctx = null;
    this.enabled = true;
    this.started = false;
  }

  start() {
    if (this.started) { if (this.ctx && this.ctx.state === 'suspended') this.ctx.resume(); return; }
    const AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return;
    const ctx = (this.ctx = new AC());
    this.master = ctx.createGain();
    this.master.gain.value = this.enabled ? 0.8 : 0;
    this.master.connect(ctx.destination);

    // --- motor
    this.engineGain = ctx.createGain();
    this.engineGain.gain.value = 0;
    this.filter = ctx.createBiquadFilter();
    this.filter.type = 'lowpass';
    this.filter.Q.value = 2.5;
    const shaper = ctx.createWaveShaper();
    const curve = new Float32Array(512);
    for (let i = 0; i < 512; i++) { const x = (i / 511) * 2 - 1; curve[i] = Math.tanh(x * 2.2); }
    shaper.curve = curve;
    this.oscs = [
      this._osc('sawtooth', 1, 0.5), this._osc('square', 0.5, 0.35),
      this._osc('sawtooth', 2.01, 0.22), this._osc('triangle', 3, 0.12),
    ];
    for (const o of this.oscs) o.g.connect(shaper);
    shaper.connect(this.filter);
    this.filter.connect(this.engineGain);
    this.engineGain.connect(this.master);

    // --- ruido (viento, rodadura, chirrido)
    const buf = ctx.createBuffer(1, ctx.sampleRate * 2, ctx.sampleRate);
    const d = buf.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    const mkNoise = (type, freq, q) => {
      const src = ctx.createBufferSource();
      src.buffer = buf; src.loop = true;
      const f = ctx.createBiquadFilter(); f.type = type; f.frequency.value = freq; f.Q.value = q;
      const g = ctx.createGain(); g.gain.value = 0;
      src.connect(f); f.connect(g); g.connect(this.master);
      src.start();
      return { f, g };
    };
    this.wind = mkNoise('lowpass', 700, 0.5);
    this.road = mkNoise('bandpass', 250, 0.7);
    this.skid = mkNoise('bandpass', 1600, 3.5);
    this.started = true;
  }

  _osc(type, mult, level) {
    const o = this.ctx.createOscillator();
    o.type = type; o.frequency.value = 50;
    const g = this.ctx.createGain(); g.gain.value = level;
    o.connect(g); o.start();
    return { o, g, mult, level };
  }

  setEnabled(on) {
    this.enabled = on;
    if (this.master) this.master.gain.setTargetAtTime(on ? 0.8 : 0, this.ctx.currentTime, 0.05);
  }

  update(s) {
    if (!this.started || !this.enabled) return;
    const t = this.ctx.currentTime;
    const f = (s.rpm / 60) * 3; // 6 cilindros, 4 tiempos
    for (const o of this.oscs) o.o.frequency.setTargetAtTime(f * o.mult, t, 0.025);
    this.filter.frequency.setTargetAtTime(380 + s.rpm * 0.45 + s.throttle * 1700, t, 0.04);
    let vol = 0.1 + s.throttle * 0.24 + (s.rpm / 8000) * 0.1;
    if (s.limiter) vol *= 0.55 + 0.45 * Math.sin(t * 110);
    if (s.shifting) vol *= 0.25;
    this.engineGain.gain.setTargetAtTime(vol, t, 0.03);
    const sp = Math.min(1, Math.abs(s.speed) / 60);
    this.wind.g.gain.setTargetAtTime(sp * sp * 0.34, t, 0.1);
    this.wind.f.frequency.setTargetAtTime(500 + sp * 1500, t, 0.1);
    const roll = s.onGround ? Math.min(1, Math.abs(s.speed) / 25) : 0;
    this.road.g.gain.setTargetAtTime(roll * (s.rough ? 0.2 : 0.07), t, 0.1);
    this.road.f.frequency.setTargetAtTime(160 + roll * 380, t, 0.1);
    const sk = s.onGround ? Math.max(0, Math.min(1, (s.slip - 0.45) * 1.4)) : 0;
    this.skid.g.gain.setTargetAtTime(sk * (s.rough ? 0.1 : 0.2), t, 0.05);
    this.skid.f.frequency.setTargetAtTime(1200 + sk * 900, t, 0.05);
  }
}
