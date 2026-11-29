// Modelo 3D procedural del coche (cupé deportivo). Origen = centro de gravedad.
// Adelante = -Z, derecha = +X, arriba = +Y.
import * as THREE from 'three';
import { SPEC } from './vehicle.js';
import { makeLabelTexture } from './textures.js';

export const PAINTS = [
  { name: 'Rojo', hex: 0xb3121b },
  { name: 'Azul', hex: 0x0d3f8f },
  { name: 'Blanco', hex: 0xe9eaec },
  { name: 'Negro', hex: 0x0d0d10 },
  { name: 'Plata', hex: 0x9ea3a8 },
  { name: 'Naranja', hex: 0xe0620f },
  { name: 'Verde', hex: 0x0b5a3a },
];

function sideProfile() {
  const s = new THREE.Shape();
  s.moveTo(-2.05, -0.17);
  s.lineTo(-2.1, 0.02);
  s.lineTo(-2.06, 0.26);
  s.lineTo(-1.8, 0.38);
  s.lineTo(-1.0, 0.42);
  s.lineTo(0.25, 0.42);
  s.lineTo(0.85, 0.38);
  s.lineTo(1.6, 0.26);
  s.lineTo(1.98, 0.12);
  s.lineTo(2.1, -0.02);
  s.lineTo(2.06, -0.15);
  s.lineTo(1.95, -0.21);
  const yc = -0.22, r = 0.44, a0 = Math.asin(0.01 / r);
  s.lineTo(1.3 + r, -0.21);
  s.absarc(1.3, yc, r, a0, Math.PI - a0, false);
  s.lineTo(-1.3 + r, -0.21);
  s.absarc(-1.3, yc, r, a0, Math.PI - a0, false);
  s.lineTo(-1.95, -0.21);
  s.lineTo(-2.05, -0.17);
  return s;
}

function extrudeSide(shape, width, bevel = 0.05) {
  const depth = Math.max(0.05, width - 2 * bevel);
  const g = new THREE.ExtrudeGeometry(shape, {
    depth, bevelEnabled: true, bevelThickness: bevel * 1.6, bevelSize: bevel, bevelSegments: 4, curveSegments: 18,
  });
  g.rotateY(Math.PI / 2); // x_shape -> -z (delante = -Z)
  g.translate(-depth / 2, 0, 0);
  return g;
}

function poly(points) {
  const s = new THREE.Shape();
  s.moveTo(points[0][0], points[0][1]);
  for (let i = 1; i < points.length; i++) s.lineTo(points[i][0], points[i][1]);
  return s;
}

export class CarModel {
  constructor(paintHex = PAINTS[0].hex) {
    this.group = new THREE.Group();
    this.wheels = [];
    const S = SPEC;

    this.paint = new THREE.MeshPhysicalMaterial({
      color: paintHex, metalness: 0.32, roughness: 0.4, clearcoat: 1, clearcoatRoughness: 0.03, envMapIntensity: 0.75,
    });
    const glass = new THREE.MeshPhysicalMaterial({
      color: 0x04070b, metalness: 0.5, roughness: 0.03, transparent: true, opacity: 0.86,
      clearcoat: 1, envMapIntensity: 1.1,
    });
    const black = new THREE.MeshStandardMaterial({ color: 0x0a0a0b, roughness: 0.6, metalness: 0.2 });
    const trim = new THREE.MeshStandardMaterial({ color: 0x15161a, roughness: 0.45, metalness: 0.5 });
    const interior = new THREE.MeshStandardMaterial({ color: 0x1b1b1e, roughness: 0.9 });
    const chrome = new THREE.MeshStandardMaterial({ color: 0xd8dadd, roughness: 0.15, metalness: 1 });

    // carrocería
    const body = new THREE.Mesh(extrudeSide(sideProfile(), 1.80, 0.06), this.paint);
    body.castShadow = true; body.receiveShadow = true;
    this.group.add(body);

    // habitáculo (cristal) + techo pintado
    const cabin = new THREE.Mesh(
      extrudeSide(poly([[-0.62, 0.40], [-0.14, 0.72], [0.54, 0.735], [1.02, 0.40]]), 1.40, 0.03), glass);
    cabin.renderOrder = 2;
    this.group.add(cabin);
    const roof = new THREE.Mesh(
      extrudeSide(poly([[-0.18, 0.705], [0.5, 0.72], [0.52, 0.765], [-0.16, 0.75]]), 1.38, 0.025), this.paint);
    roof.castShadow = true;
    this.group.add(roof);
    // montantes
    for (const sx of [-1, 1]) {
      const pil = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.4, 0.07), this.paint);
      pil.position.set(sx * 0.68, 0.56, -0.38);
      pil.rotation.x = -0.9;
      this.group.add(pil);
      const rp = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.42, 0.1), this.paint);
      rp.position.set(sx * 0.68, 0.56, 0.5);
      rp.rotation.x = 0.55;
      this.group.add(rp);
    }

    // interior
    const dash = new THREE.Mesh(new THREE.BoxGeometry(1.25, 0.13, 0.42), interior);
    dash.position.set(0, 0.42, -0.72);
    this.group.add(dash);
    for (const sx of [-0.4, 0.4]) {
      const seat = new THREE.Mesh(new THREE.BoxGeometry(0.46, 0.1, 0.5), interior);
      seat.position.set(sx, 0.3, 0.12);
      const back = new THREE.Mesh(new THREE.BoxGeometry(0.46, 0.5, 0.1), interior);
      back.position.set(sx, 0.52, 0.4);
      back.rotation.x = -0.2;
      this.group.add(seat, back);
    }
    this.steeringWheel = new THREE.Group();
    const ring = new THREE.Mesh(new THREE.TorusGeometry(0.17, 0.02, 8, 24), black);
    this.steeringWheel.add(ring);
    const hub = new THREE.Mesh(new THREE.CylinderGeometry(0.04, 0.04, 0.03, 12).rotateX(Math.PI / 2), trim);
    this.steeringWheel.add(hub);
    this.steeringWheel.position.set(-0.4, 0.52, -0.5);
    this.steeringWheel.rotation.x = -0.35;
    this.steeringPivot = new THREE.Group();
    this.steeringPivot.add(this.steeringWheel);
    this.group.add(this.steeringPivot);
    this.steeringWheelHolder = this.steeringWheel;

    // morro, splitter, difusor, alerón, espejos
    const grille = new THREE.Mesh(new THREE.BoxGeometry(0.9, 0.12, 0.06), black);
    grille.position.set(0, -0.02, -2.15);
    const splitter = new THREE.Mesh(new THREE.BoxGeometry(1.72, 0.035, 0.34), black);
    splitter.position.set(0, -0.285, -2.04);
    const diffuser = new THREE.Mesh(new THREE.BoxGeometry(1.4, 0.07, 0.3), black);
    diffuser.position.set(0, -0.26, 2.0);
    const spoilerWing = new THREE.Mesh(new THREE.BoxGeometry(1.62, 0.035, 0.3), this.paint);
    spoilerWing.position.set(0, 0.56, 1.92);
    spoilerWing.castShadow = true;
    this.group.add(grille, splitter, diffuser, spoilerWing);
    for (const sx of [-0.58, 0.58]) {
      const st = new THREE.Mesh(new THREE.BoxGeometry(0.04, 0.17, 0.12), black);
      st.position.set(sx, 0.47, 1.9);
      this.group.add(st);
    }
    for (const sx of [-0.96, 0.96]) {
      const mirror = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.1, 0.1), this.paint);
      mirror.position.set(sx, 0.46, -0.45);
      this.group.add(mirror);
    }

    // faros y pilotos
    this.headMat = new THREE.MeshStandardMaterial({ color: 0xf4f7ff, emissive: 0xffffff, emissiveIntensity: 0.15, roughness: 0.1 });
    this.tailMat = new THREE.MeshStandardMaterial({ color: 0x5a0508, emissive: 0xff1010, emissiveIntensity: 0.35, roughness: 0.2 });
    for (const sx of [-0.64, 0.64]) {
      const hl = new THREE.Mesh(new THREE.BoxGeometry(0.34, 0.07, 0.1), this.headMat);
      hl.position.set(sx, 0.1, -2.04);
      hl.rotation.x = 0.25; hl.rotation.y = sx * 0.12;
      this.group.add(hl);
      const tl = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.06, 0.06), this.tailMat);
      tl.position.set(sx * 0.95, 0.24, 2.1);
      this.group.add(tl);
    }
    const tailBar = new THREE.Mesh(new THREE.BoxGeometry(0.5, 0.025, 0.05), this.tailMat);
    tailBar.position.set(0, 0.26, 2.1);
    this.group.add(tailBar);
    // matrícula
    const plate = new THREE.Mesh(new THREE.PlaneGeometry(0.46, 0.12), new THREE.MeshStandardMaterial({ map: makeLabelTexture('OPEN-ROAD'), roughness: 0.5 }));
    plate.position.set(0, 0.12, 2.12);
    this.group.add(plate);
    // escape
    for (const sx of [-0.35, 0.35]) {
      const ex = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.045, 0.12, 12).rotateX(Math.PI / 2), chrome);
      ex.position.set(sx, -0.2, 2.15);
      this.group.add(ex);
    }

    // luces reales (faros)
    this.headlights = [];
    for (const sx of [-0.62, 0.62]) {
      const sp = new THREE.SpotLight(0xfff2de, 0, 160, 0.62, 0.75, 1.3);
      sp.position.set(sx, 0.1, -2.0);
      sp.target.position.set(sx * 0.6, -1.6, -24);
      sp.castShadow = false;
      this.group.add(sp, sp.target);
      this.headlights.push(sp);
    }
    this.lightsOn = false;

    // ruedas
    const tireProfile = [
      [0.2, -0.12], [0.285, -0.125], [0.322, -0.095], [0.332, -0.045], [0.333, 0.0], [0.332, 0.045],
      [0.322, 0.095], [0.285, 0.125], [0.2, 0.12],
    ].map(([r, y]) => new THREE.Vector2(r, y));
    const tireGeo = new THREE.LatheGeometry(tireProfile, 28).rotateZ(Math.PI / 2);
    const tireMat = new THREE.MeshStandardMaterial({ color: 0x151515, roughness: 0.88, metalness: 0 });
    const rimMat = new THREE.MeshStandardMaterial({ color: 0xc9ccd1, roughness: 0.28, metalness: 1 });
    const rimDark = new THREE.MeshStandardMaterial({ color: 0x2a2c30, roughness: 0.5, metalness: 0.8 });
    const discMat = new THREE.MeshStandardMaterial({ color: 0x6b6d70, roughness: 0.5, metalness: 0.9 });
    const caliperMat = new THREE.MeshStandardMaterial({ color: 0xc8161d, roughness: 0.4, metalness: 0.2 });
    const spokeGeo = new THREE.BoxGeometry(0.03, 0.2, 0.045);
    const barrelGeo = new THREE.CylinderGeometry(0.215, 0.215, 0.22, 24, 1, true).rotateZ(Math.PI / 2);
    const discGeo = new THREE.CylinderGeometry(0.17, 0.17, 0.03, 24).rotateZ(Math.PI / 2);
    const hubGeo = new THREE.CylinderGeometry(0.045, 0.045, 0.05, 12).rotateZ(Math.PI / 2);

    for (let i = 0; i < 4; i++) {
      const mt = S.mounts[i];
      const root = new THREE.Group(); // posición + guiñada (dirección)
      const spin = new THREE.Group(); // giro
      const tire = new THREE.Mesh(tireGeo, tireMat);
      tire.castShadow = true;
      spin.add(tire);
      spin.add(new THREE.Mesh(barrelGeo, rimDark));
      for (const side of [-1, 1]) {
        for (let k = 0; k < 5; k++) {
          const sp = new THREE.Mesh(spokeGeo, rimMat);
          const ang = (k / 5) * Math.PI * 2;
          sp.position.set(side * 0.1, Math.cos(ang) * 0.11, Math.sin(ang) * 0.11);
          sp.rotation.x = -ang;
          spin.add(sp);
        }
        const hub = new THREE.Mesh(hubGeo, rimMat);
        hub.position.x = side * 0.1;
        spin.add(hub);
      }
      root.add(spin);
      // disco y pinza (no giran con la rueda; sí con la dirección)
      const disc = new THREE.Mesh(discGeo, discMat);
      disc.position.x = mt[0] < 0 ? 0.05 : -0.05;
      const caliper = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.1, 0.07), caliperMat);
      caliper.position.set(mt[0] < 0 ? 0.04 : -0.04, 0.0, mt[3] ? -0.14 : 0.14);
      caliper.position.y = 0.12;
      root.add(disc, caliper);
      root.position.set(mt[0], mt[1] - S.susp0, mt[2]);
      this.group.add(root);
      this.wheels.push({ root, spin });
    }

    this.group.traverse((o) => { if (o.isMesh && o.material !== this.paint) o.receiveShadow = true; });
    this.group.traverse((o) => { if (o.isMesh && !o.castShadow && (o.material === this.paint)) o.castShadow = true; });
    // puntos de cámara
    this.eye = new THREE.Vector3(-0.4, 0.66, -0.02);
    this.hood = new THREE.Vector3(0, 0.58, -0.7);
  }

  setPaint(hex) { this.paint.color.set(hex); }

  setLights(on) {
    this.lightsOn = on;
    for (const h of this.headlights) h.intensity = on ? 1600 : 0;
    this.headMat.emissiveIntensity = on ? 3.2 : 0.15;
  }

  setBrake(b) {
    this.tailMat.emissiveIntensity = (this.lightsOn ? 1.2 : 0.35) + b * 3.2;
  }

  // Sincroniza con el estado físico
  sync(veh) {
    const [x, y, z] = veh.p;
    this.group.position.set(x, y, z);
    this.group.quaternion.set(veh.q[0], veh.q[1], veh.q[2], veh.q[3]);
    for (let i = 0; i < 4; i++) {
      const w = veh.wheels[i];
      const vw = this.wheels[i];
      vw.root.position.y = w.my - (SPEC.susp0 - w.comp);
      vw.root.rotation.y = w.steer;
      vw.spin.rotation.x = -w.spin;
    }
    this.steeringPivot.rotation.z = 0;
    this.steeringWheelHolder.rotation.z = veh.steerAngle * 7;
  }
}
