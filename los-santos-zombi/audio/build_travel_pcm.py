"""Decode the supplied XMA2 into the mono PCM sidecar used by the plugin."""
import argparse
from pathlib import Path
import subprocess

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("output", type=Path)
args = parser.parse_args()
source = Path(__file__).with_name("LSZ-Rumbo-al-desierto.xma")
pcm = subprocess.check_output([
    "ffmpeg", "-nostdin", "-v", "error", "-xerror", "-i", str(source),
    "-ac", "1", "-ar", "24000", "-c:a", "pcm_s16le", "-f", "s16le", "pipe:1",
])
if len(pcm) != 2302848:
    raise SystemExit(f"El decodificador devolvió {len(pcm)} bytes; se esperaban 2302848.")
args.output.write_bytes(pcm)
