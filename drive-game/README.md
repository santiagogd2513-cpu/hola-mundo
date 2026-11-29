# Open Road Sim

Simulador de conducción de mundo abierto para **móvil Android** (también corre en cualquier navegador).
Hecho con Three.js (WebGL) y empaquetado como APK con Capacitor. La APK la compila GitHub Actions: no hace
falta ordenador.

## Qué incluye
- Isla procedural (~5 km) con montañas, costa, lagos, bosques, rocas y una carretera de ~10,7 km.
- Ciclo de momentos del día (mañana, mediodía, atardecer, noche con faros y estrellas).
- Física propia de coche: cuerpo rígido, 4 suspensiones independientes con barras estabilizadoras,
  neumáticos con deslizamiento y círculo de fricción, superficies (asfalto, hierba, arena, grava, roca),
  motor con curva de par, caja de 6 marchas (auto/manual), diferencial autoblocante, ABS y control de tracción.
- Controles táctiles (botones o inclinando el móvil), teclado y mando.
- Cámaras: trasera, capó e interior. Minimapa. Sonido de motor/viento/neumáticos sintetizado.
- Resolución dinámica: si el móvil va justo, baja la resolución interna automáticamente.

## Obtener la APK
1. En GitHub: pestaña **Actions** → "Build Open Road Sim APK" → último run → artefacto `OpenRoadSim-apk`,
   o bien **Releases** → `drive-latest` → `OpenRoadSim.apk` (más cómodo desde el móvil).
2. Abre la APK en el teléfono y permite instalar apps desconocidas.

El workflow se lanza solo con cada push que toque `drive-game/`, o a mano con *Run workflow*.

## Desarrollo local (opcional)
```bash
cd drive-game
npm install
npm run dev            # http://localhost:5173
npm run test:physics   # prueba de la física sin gráficos
```
Parámetros de URL útiles: `?q=low|medium|high`, `?time=0..3`, `?cam=0..2`, `?auto=1` (piloto automático), `?start=1`.
