# Herramientas de modding GTA V (Xbox 360)

Scripts de Python usados desde el móvil a través de la sesión de Claude. Necesitan `python3`, `cryptography` y `ffmpeg`.

- `gta5-audio/` AWC de Xbox 360: `awc.py` (AWC → WAV con ffmpeg), `awcbuild.py` (lee y reescribe AWC, idéntico byte a byte si no se toca nada),
  `xma.py` (paquetes y frames XMA2), `awctool.py` (cortar, repetir y copiar audios de XMA que ya existen).
- `gta5-scripts/` scripts `.xsc`: desensamblador validado con 698 scripts oficiales.
- `xex/` lectura del `default.xex` (descifrado de la imagen).
