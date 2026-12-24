"""Comprueba que la imagen de un plugin (ELF32 big endian) cabe antes del siguiente plugin.

Los plugins de Dash Launch se cargan en una dirección fija: si la imagen de uno (código + datos + bss) pasa de la
dirección donde empieza otro, la consola no puede cargar los dos y uno se queda sin arrancar.
Mapa: Camello 360 0x91480000-0x91500000, FTP 360 0x91500000-0x91540000, Los Santos Zombi 0x91540000-0x91600000, Aether 360 0x91600000-0x91680000 (ximecore.xex empieza en 0x91680000).
"""
import struct
import sys

path, limit = sys.argv[1], int(sys.argv[2], 0)
data = open(path, "rb").read()
phoff, = struct.unpack(">I", data[28:32])
phentsize, phnum = struct.unpack(">HH", data[42:46])
start, end = None, 0
for i in range(phnum):
    p_type, _, vaddr, _, _, memsz = struct.unpack(">6I", data[phoff + i * phentsize: phoff + i * phentsize + 24])
    if p_type != 1:  # PT_LOAD
        continue
    start = vaddr if start is None else min(start, vaddr)
    end = max(end, vaddr + memsz)
print(f"{path}: imagen 0x{start:08X}-0x{end:08X}, limite 0x{limit:08X}, quedan {max(0, limit - end) // 1024} KB")
if end > limit:
    sys.exit(f"La imagen pasa del limite por {(end - limit)} bytes: pisaria al siguiente plugin.")
