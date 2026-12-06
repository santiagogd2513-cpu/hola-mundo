"""Prepara la canción del viaje para el plugin (V2.38).

Toma la primera que exista de audio/LSZ-Rumbo-al-desierto.{wav,flac,mp3,ogg,m4a,xma}
(el remaster va antes que el XMA original), la normaliza en volumen con ffmpeg
(loudnorm en dos pasadas: -14 LUFS, pico máximo -1 dBTP) y la escribe en estéreo a
48000 Hz con la cabecera que espera el plugin:
    «LSZA», frecuencia (u32 LE), canales (u8), 7 bytes a cero, PCM s16le intercalado.
Cualquier duración vale: el plugin la lee del disco por bloques.
"""
import argparse
import json
from pathlib import Path
import re
import struct
import subprocess

RATE, CHANNELS = 48000, 2
TARGET = "I=-14:TP=-1:LRA=11"

parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("output", type=Path)
parser.add_argument("--source", type=Path, help="archivo de audio concreto (si no, se busca en audio/)")
args = parser.parse_args()

here = Path(__file__).parent
source = args.source or next(
    (here / f"LSZ-Rumbo-al-desierto.{ext}" for ext in ("wav", "flac", "mp3", "ogg", "m4a", "xma")
     if (here / f"LSZ-Rumbo-al-desierto.{ext}").exists()), None)
if source is None:
    raise SystemExit("No hay canción en audio/ (LSZ-Rumbo-al-desierto.wav/.flac/.mp3/.ogg/.m4a/.xma).")

# Primera pasada: medir el volumen.
measure = subprocess.run([
    "ffmpeg", "-nostdin", "-hide_banner", "-i", str(source),
    "-af", f"loudnorm={TARGET}:print_format=json", "-f", "null", "-",
], capture_output=True, text=True, check=True)
stats = json.loads(re.findall(r"\{[^{}]*\}", measure.stderr)[-1])
second = (f"loudnorm={TARGET}:measured_I={stats['input_i']}:measured_TP={stats['input_tp']}"
          f":measured_LRA={stats['input_lra']}:measured_thresh={stats['input_thresh']}"
          f":offset={stats['target_offset']}:linear=true")

# Segunda pasada: aplicar y convertir a estéreo 48 kHz de 16 bits.
pcm = subprocess.check_output([
    "ffmpeg", "-nostdin", "-v", "error", "-xerror", "-i", str(source), "-af", second,
    "-ac", str(CHANNELS), "-ar", str(RATE), "-c:a", "pcm_s16le", "-f", "s16le", "pipe:1",
])
pcm = pcm[: len(pcm) // (2 * CHANNELS) * (2 * CHANNELS)]
if len(pcm) < RATE * CHANNELS * 2:
    raise SystemExit(f"La canción decodificada es demasiado corta ({len(pcm)} bytes).")

header = b"LSZA" + struct.pack("<IB7x", RATE, CHANNELS)
assert len(header) == 16
args.output.parent.mkdir(parents=True, exist_ok=True)
args.output.write_bytes(header + pcm)
peak = max(abs(v) for v in struct.unpack(f"<{len(pcm) // 2}h", pcm))
print(f"{source.name}: {stats['input_i']} LUFS -> -14 LUFS; pico {peak}/32767; "
      f"{len(pcm) / (RATE * CHANNELS * 2):.1f} s; {len(header) + len(pcm)} bytes")
