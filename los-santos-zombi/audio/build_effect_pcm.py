"""Prepara un efecto de sonido para el plugin (V2.62).

Toma cualquier audio que lea ffmpeg y lo escribe como lo carga el reproductor de efectos:
    «LSZA», 24000 (u32 LE), 1 canal (u8), 7 bytes a cero, PCM s16le mono.
No se normaliza (los efectos ya vienen con su volumen); solo se puede bajar con --gain.
Como mucho 10 s: el plugin carga cada efecto entero en memoria (hasta 512 KB).
El archivo va en «LSZ Music and Sounds/Effects» con el nombre que espera el plugin, p. ej.:
    python3 audio/build_effect_pcm.py zombi_griton_1.wav "LSZ Music and Sounds/Effects/LSZ-Zombi-Griton-1.pcm"
"""
import argparse
from pathlib import Path
import struct
import subprocess

RATE = 24000
LIMIT = 512 * 1024

parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("source", type=Path, help="sonido original")
parser.add_argument("output", type=Path, help="archivo .pcm para LSZ Music and Sounds/Effects")
parser.add_argument("--gain", type=float, default=0.0, help="ganancia en dB (negativa para bajarlo)")
args = parser.parse_args()

pcm = subprocess.check_output([
    "ffmpeg", "-nostdin", "-v", "error", "-xerror", "-i", str(args.source), "-af", f"volume={args.gain}dB",
    "-ac", "1", "-ar", str(RATE), "-c:a", "pcm_s16le", "-f", "s16le", "pipe:1",
])
pcm = pcm[: len(pcm) // 2 * 2]
if not pcm:
    raise SystemExit(f"{args.source}: no se pudo decodificar.")
if len(pcm) > LIMIT:
    raise SystemExit(f"{args.source}: {len(pcm) / (RATE * 2):.1f} s; el límite es {LIMIT / (RATE * 2):.1f} s.")
header = b"LSZA" + struct.pack("<IB7x", RATE, 1)
assert len(header) == 16
args.output.parent.mkdir(parents=True, exist_ok=True)
args.output.write_bytes(header + pcm)
peak = max(abs(v) for v in struct.unpack(f"<{len(pcm) // 2}h", pcm))
print(f"{args.source.name} -> {args.output.name}: {len(pcm) / (RATE * 2):.2f} s, pico {peak}/32767")
