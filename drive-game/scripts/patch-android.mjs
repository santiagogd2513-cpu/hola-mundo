// Personaliza el proyecto Android que genera Capacitor (`npx cap add android`):
//  - orientación horizontal por sensor, pantalla completa inmersiva y pantalla siempre encendida
//  - icono de la app generado por código (sin archivos binarios en el repo)
// Uso: node scripts/patch-android.mjs   (desde drive-game/, con la carpeta android/ ya creada)
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

const root = path.resolve(process.cwd());
const androidDir = path.join(root, 'android');
const res = path.join(androidDir, 'app/src/main/res');
const manifestPath = path.join(androidDir, 'app/src/main/AndroidManifest.xml');
if (!fs.existsSync(manifestPath)) throw new Error('No existe android/. Ejecuta antes: npx cap add android');

const cfg = JSON.parse(fs.readFileSync(path.join(root, 'capacitor.config.json'), 'utf8'));
const pkgPath = cfg.appId.split('.').join('/');

// ---------- AndroidManifest: horizontal + sin recreación al girar --------------------------------
let mf = fs.readFileSync(manifestPath, 'utf8');
if (!mf.includes('screenOrientation')) {
  mf = mf.replace('<activity', '<activity\n            android:screenOrientation="sensorLandscape"');
}
fs.writeFileSync(manifestPath, mf);

// ---------- MainActivity: modo inmersivo + pantalla encendida -------------------------------------
const javaPath = path.join(androidDir, 'app/src/main/java', pkgPath, 'MainActivity.java');
fs.writeFileSync(javaPath, `package ${cfg.appId};

import android.os.Bundle;
import android.view.WindowManager;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    private void hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        c.hide(WindowInsetsCompat.Type.systemBars());
    }
}
`);

// ---------- Tema: fondo negro y uso del área de la muesca ------------------------------------------
const stylesPath = path.join(res, 'values/styles.xml');
let st = fs.readFileSync(stylesPath, 'utf8');
if (!st.includes('windowLayoutInDisplayCutoutMode')) {
  st = st.replace(
    '<item name="android:background">@null</item>',
    '<item name="android:background">@null</item>\n        <item name="android:windowLayoutInDisplayCutoutMode">shortEdges</item>\n        <item name="android:windowFullscreen">true</item>'
  );
  fs.writeFileSync(stylesPath, st);
}

// ---------- Icono (PNG generado) -------------------------------------------------------------------
function crc32(buf) {
  let c, crc = 0xffffffff;
  for (let n = 0; n < buf.length; n++) {
    c = (crc ^ buf[n]) & 0xff;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    crc = (crc >>> 8) ^ c;
  }
  return (crc ^ 0xffffffff) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
function png(w, h, rgba) {
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0;
    rgba.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 6;
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr),
    chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0)),
  ]);
}

// Dibujo del icono: carretera en perspectiva al atardecer con una raya central.
// mode: 'full' (cuadrado con fondo), 'fg' (primer plano adaptativo, fondo transparente), 'round'
function renderIcon(size, mode) {
  const SS = 3; // supersampling
  const out = Buffer.alloc(size * size * 4);
  const mix = (a, b, t) => a + (b - a) * t;
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      let r = 0, g = 0, b = 0, a = 0;
      for (let sy = 0; sy < SS; sy++) {
        for (let sx = 0; sx < SS; sx++) {
          const u = (x + (sx + 0.5) / SS) / size, v = (y + (sy + 0.5) / SS) / size;
          // zona segura del icono adaptativo: el contenido ocupa el 66 % central
          const k = mode === 'fg' ? 0.66 : 1;
          const uu = (u - 0.5) / k + 0.5, vv = (v - 0.5) / k + 0.5;
          let pr = 0, pg = 0, pb = 0, pa = 0;
          if (uu >= 0 && uu <= 1 && vv >= 0 && vv <= 1) {
            const horizon = 0.46;
            if (vv < horizon) { // cielo en degradado
              const t = vv / horizon;
              pr = mix(30, 255, t * t); pg = mix(50, 150, t * t); pb = mix(110, 70, t); pa = 255;
              // sol
              const dx = uu - 0.5, dy = vv - horizon;
              if (dx * dx + dy * dy < 0.012) { pr = 255; pg = 214; pb = 120; }
            } else { // terreno oscuro
              pr = 24; pg = 38; pb = 28; pa = 255;
              // carretera: trapecio que se abre hacia abajo
              const t = (vv - horizon) / (1 - horizon);
              const half = mix(0.02, 0.46, t);
              if (Math.abs(uu - 0.5) < half) {
                pr = 52; pg = 54; pb = 60;
                // bordes
                if (Math.abs(uu - 0.5) > half * 0.9 && Math.abs(uu - 0.5) < half * 0.95) { pr = 235; pg = 235; pb = 230; }
                // raya central discontinua (perspectiva)
                const cw = mix(0.004, 0.03, t);
                const dash = (Math.floor(Math.pow(t, 0.6) * 9) % 2) === 0;
                if (dash && Math.abs(uu - 0.5) < cw) { pr = 255; pg = 200; pb = 40; }
              }
            }
          }
          if (mode === 'fg') { // fuera del dibujo, transparente
            if (!(uu >= 0 && uu <= 1 && vv >= 0 && vv <= 1)) pa = 0;
            else { // recorte circular suave para que el primer plano no sea un cuadrado
              const dx = uu - 0.5, dy = vv - 0.5;
              if (dx * dx + dy * dy > 0.25) pa = 0;
            }
          }
          if (mode === 'round') {
            const dx = u - 0.5, dy = v - 0.5;
            if (dx * dx + dy * dy > 0.25) pa = 0;
          }
          r += pr * (pa / 255); g += pg * (pa / 255); b += pb * (pa / 255); a += pa;
        }
      }
      const n = SS * SS;
      const aa = a / n;
      const i = (y * size + x) * 4;
      if (aa > 0) { out[i] = Math.round(r / n / (aa / 255)); out[i + 1] = Math.round(g / n / (aa / 255)); out[i + 2] = Math.round(b / n / (aa / 255)); }
      out[i + 3] = Math.round(aa);
    }
  }
  return png(size, size, out);
}

const dens = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 };
for (const [name, f] of Object.entries(dens)) {
  const dir = path.join(res, `mipmap-${name}`);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, 'ic_launcher.png'), renderIcon(Math.round(48 * f), 'full'));
  fs.writeFileSync(path.join(dir, 'ic_launcher_round.png'), renderIcon(Math.round(48 * f), 'round'));
  fs.writeFileSync(path.join(dir, 'ic_launcher_foreground.png'), renderIcon(Math.round(108 * f), 'fg'));
}
fs.writeFileSync(path.join(res, 'values/ic_launcher_background.xml'),
  '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">#10263a</color>\n</resources>\n');

console.log('Proyecto Android personalizado:', cfg.appId);
