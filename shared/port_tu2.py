#!/usr/bin/env python3
"""Genera una copia de un plugin para la TU2 a partir de su código de la TU0.

Uso: python3 shared/port_tu2.py <proyecto> <carpeta_salida>
     (ej.: python3 shared/port_tu2.py aether-360 build-tu2)

Copia <proyecto>/ y shared/ dentro de <carpeta_salida>/ y cambia:
  - cada dirección del ejecutable TU0 por la de la TU2 (shared/tu2_map.json);
  - cada firma FNV (los primeros 32 bytes de la función) por la de la TU2;
  - la versión del juego 0x9 por 0x209 y los textos "TU0" por "TU2".
Los archivos originales de la TU0 no se tocan. Si encuentra una dirección
0x82xxxxxx/0x83xxxxxx que no está en el mapa, o una firma que no cuadra, se
detiene y la muestra, para revisarla a mano.
"""
import json
import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAPA = json.load(open(os.path.join(ROOT, 'shared', 'tu2_map.json')))
ADDR = {int(k, 16): v for k, v in MAPA.items()}
FNV = {}
for v in MAPA.values():
    FNV.setdefault(int(v['fnv0'], 16), set()).add(int(v['fnv2'], 16))

HEX_ADDR = re.compile(r'(?<!\w)0x8[23][0-9a-fA-F]{6}\b')
PAIR = re.compile(r'(0x8[23][0-9a-fA-F]{6})(\s*\)?\s*,\s*)(0x[0-9a-fA-F]{8})\b')
NAMED_PAIR = re.compile(r'(exact_code\(\s*[A-Z_][A-Z0-9_]*\s*,\s*)(0x[0-9a-fA-F]{8})\b')


def fmt(v, like):
    s = '0x%08x' % v
    return s.upper().replace('0X', '0x') if any(c in 'ABCDEF' for c in like[2:]) else s


def port_text(text, name, problems):
    def pair(m):
        a = int(m.group(1), 16)
        e = ADDR.get(a)
        if not e:
            return m.group(0)
        f = int(m.group(3), 16)
        if f != int(e['fnv0'], 16):
            # el segundo número no es la firma de esa dirección: solo cambiar la dirección
            return 'HECHO' + fmt(int(e['tu2'], 16), m.group(1)) + m.group(2) + m.group(3)
        return ('HECHO' + fmt(int(e['tu2'], 16), m.group(1)) + m.group(2) +
                'HECHO' + fmt(int(e['fnv2'], 16), m.group(3)))
    text = PAIR.sub(pair, text)

    def named(m):
        f = int(m.group(2), 16)
        nuevos = FNV.get(f)
        if not nuevos or len(nuevos) != 1:
            problems.append('%s: firma %s sin equivalente único' % (name, m.group(2)))
            return m.group(0)
        return m.group(1) + 'HECHO' + fmt(next(iter(nuevos)), m.group(2))
    text = NAMED_PAIR.sub(named, text)

    def single(m):
        a = int(m.group(0), 16)
        e = ADDR.get(a)
        if e:
            return fmt(int(e['tu2'], 16), m.group(0))
        problems.append('%s: dirección sin traducir %s' % (name, m.group(0)))
        return m.group(0)
    text = HEX_ADDR.sub(single, text).replace('HECHO', '')

    # TU2 = versión 0.0.2.9 (0x209). La base puede verse como 0x9 o 0x209 según el cargador.
    text = re.sub(r'(#define GTA_VERSION UINT32_C\()0x00000009(\))', r'\g<1>0x00000209\2', text)
    text = text.replace('info->base_version == GTA_VERSION',
                        '(info->base_version == GTA_VERSION || info->base_version == UINT32_C(0x00000009))')
    # Carros nuevos que trae nuestra TU2 (si el modelo no existe, el menú lo esconde solo).
    if name.endswith('vehicle_catalog.h'):
        text = text.replace('"microlight", "miljet",', '"microlight", "mig31", "miljet",', 1)
    text = text.replace('TU0', 'TU2')
    return text


def main():
    proyecto, salida = sys.argv[1], sys.argv[2]
    problems = []
    for carpeta in (proyecto, 'shared'):
        src = os.path.join(ROOT, carpeta)
        dst = os.path.join(salida, carpeta)
        os.makedirs(dst, exist_ok=True)
        for nombre in sorted(os.listdir(src)):
            ruta = os.path.join(src, nombre)
            if not os.path.isfile(ruta):
                continue
            if nombre.endswith(('.c', '.h')):
                texto = open(ruta, encoding='utf-8').read()
                open(os.path.join(dst, nombre.replace('tu0', 'tu2') if False else nombre), 'w',
                     encoding='utf-8').write(port_text(texto, carpeta + '/' + nombre, problems))
            elif nombre in ('Makefile',) or nombre.endswith('.py'):
                shutil.copy(ruta, os.path.join(dst, nombre))
    if problems:
        print('\n'.join(problems))
        sys.exit(1)
    print('listo:', os.path.join(salida, proyecto))


if __name__ == '__main__':
    main()
