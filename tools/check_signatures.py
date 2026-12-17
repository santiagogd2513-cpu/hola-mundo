#!/usr/bin/env python3
"""Comprueba cada exact_code(DIRECCION, FIRMA) de un plugin contra la imagen del ejecutable del juego.

Uso: check_signatures.py base.img carpeta_del_plugin [más carpetas...]
base.img es la imagen de GTA5.xex TU0 descomprimida (base 0x82000000), sacada del disco del propio usuario.
Sale con código 1 si alguna firma no coincide o alguna dirección no se puede resolver.
"""
import glob, re, sys

BASE = 0x82000000

def fnv(image, address):
    data = image[address - BASE:address - BASE + 32]
    if len(data) != 32:
        return None
    h = 2166136261
    for c in data:
        h = ((h ^ c) * 16777619) & 0xffffffff
    return h

def main():
    image = open(sys.argv[1], 'rb').read()
    files = []
    for folder in sys.argv[2:]:
        files += sorted(glob.glob(folder + '/**/*.[ch]', recursive=True))
    files = [f for f in files if '/tests/' not in f]
    defines = {}
    for f in files:
        for m in re.finditer(r'#define\s+(\w+)\s+(?:UINT32_C\()?(0x[0-9A-Fa-f]+)', open(f).read()):
            defines.setdefault(m.group(1), set()).add(int(m.group(2), 16))
    checked = bad = 0
    for f in files:
        for m in re.finditer(r'exact_code\(\s*(\w+)\s*,\s*(0x[0-9A-Fa-f]+)\s*\)', open(f).read()):
            name, expected = m.group(1), int(m.group(2), 16)
            addresses = {int(name, 16)} if name.startswith('0x') else defines.get(name, set())
            if not addresses:
                print(f'{f}: {name}: no se encuentra la dirección'); bad += 1; continue
            for a in addresses:
                checked += 1
                got = fnv(image, a)
                if got != expected:
                    print(f'{f}: {name} {a:#010x}: esperada {expected:#010x}, el juego tiene {got if got is None else hex(got)}')
                    bad += 1
    # Formato del AETHER: X(NOMBRE, 0xdireccion, 0xfirma) dentro de las listas *_NATIVES.
    for f in files:
        for m in re.finditer(r'\bX\(\s*(\w+)\s*,\s*(0x[0-9A-Fa-f]{8})\s*,\s*(0x[0-9A-Fa-f]{8})\s*\)', open(f).read()):
            name, a, expected = m.group(1), int(m.group(2), 16), int(m.group(3), 16)
            checked += 1
            got = fnv(image, a)
            if got != expected:
                print(f'{f}: {name} {a:#010x}: esperada {expected:#010x}, el juego tiene {got if got is None else hex(got)}')
                bad += 1
    print(f'{checked} firmas revisadas, {bad} con problemas')
    sys.exit(1 if bad else 0)

main()
