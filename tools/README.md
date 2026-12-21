# Herramientas de modding GTA V (Xbox 360)

Scripts de Python usados desde el móvil a través de la sesión de Claude. Necesitan `python3`, `cryptography` y `ffmpeg`.

- `gta5-audio/` AWC de Xbox 360: `awc.py` (AWC → WAV con ffmpeg), `awcbuild.py` (lee y reescribe AWC, idéntico byte a byte si no se toca nada),
  `xma.py` (paquetes y frames XMA2), `awctool.py` (cortar, repetir y copiar audios de XMA que ya existen).
- `gta5-scripts/` scripts `.xsc`: desensamblador validado con 698 scripts oficiales.
- `xex/` lectura del `default.xex` (descifrado de la imagen).
- `gta5-xft/` modelos de carros `.xft`: rearmarlos y meter un carro de Blender (`.glb`) en un donante. Ver su README.

## Audio: codificador propio de XMA2 (WAV → AWC)
`gta5-audio/wav2xma.py` y `awctool.py poner` codifican un audio (cualquier formato que lea ffmpeg) a XMA2 mono y lo ponen
dentro de un AWC de Xbox 360. Imita a los AWC del juego (4 subtramas de 128, primer frame silencioso copiado de uno real).
Comprobado solo con el decodificador de ffmpeg (SNR ~35 dB a ~97 kbps, ganancia 1,000); **falta probarlo en una consola real**.
Necesita las tablas de ffmpeg: `export WMAPRODATA_H=.../libavcodec/wmaprodata.h` (fuente de ffmpeg 6.1.1 vía `apt-get source`).

`gta5-audio/loopenc.py`: codifica un bucle exacto para los bancos de motor (`streamed_vehicles`): lo decodificado es justo el bucle,
desde la primera muestra. En el AWC: `samples`=frames×512, `loopBegin`=3, `playEnd`=L/128, `loopEnd`=playEnd+3, y la tabla 0xA3
lleva las muestras acumuladas por paquete. Comprobado con ffmpeg; en consola, pendiente.
