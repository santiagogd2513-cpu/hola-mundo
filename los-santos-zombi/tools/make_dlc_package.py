#!/usr/bin/env python3
"""Arma (o comprueba) un paquete de contenido descargable de Xbox 360 (STFS) para GTA V.

    python3 tools/make_dlc_package.py build <carpeta> <salida_dir> [--name "Nombre"]
    python3 tools/make_dlc_package.py check <paquete>

El paquete es CON, tipo 2 (contenido descargable), Title ID 545408A7, sin firmar: en una RGH lo deja pasar el
«content patch» de Dash Launch. Probado en la consola: el DLC de Navidad de Rockstar re-armado así, en CON y sin
firma, carga sin la alerta «uno o más de tus contenidos descargables está dañado». Lo que causaba la alerta no
era la firma sino el armado (ver abajo). Con --live se arma en LIVE (como los originales de Rockstar), sin probar.
Va en Content\\0000000000000000\\545408A7\\00000002\\ con el nombre que imprime la herramienta (su Content ID).

El formato se comprobó contra un paquete oficial de Rockstar: tablas de hashes SHA-1 por bloque (nivel 0, y
nivel 1 cuando hay más de 170 bloques), hash raíz en el descriptor del volumen y Content ID = SHA-1 de la
cabecera desde 0x344 hasta el primer bloque de datos. Por encima de 28900 bloques (unos 118 MB) se añade el
nivel 2, con las mismas fórmulas de posición del formato STFS.

Cada entrada de la tabla de hashes guarda también el siguiente bloque del archivo (una cadena, como en una FAT;
0xFFFFFF = último bloque). Hasta la V2.62 todos decían «último», así que los archivos de más de un bloque y la
tabla de archivos de más de un bloque quedaban rotos para la consola («el orden de los archivos está dañado»).
`check` ahora recorre esas cadenas.

Además, igual que los de Rockstar: las tablas de nivel 1 y 2 guardan en 0xFF0 cuántos bloques cubren, la tabla de
archivos va en el orden de Rockstar (cada carpeta completa y luego lo de adentro) y 0x39D/0x3A1 van en cero.
Un paquete de Rockstar re-armado con esta herramienta sale idéntico salvo la firma, la licencia y las miniaturas.
"""
import hashlib
import os
import struct
import sys

TITLE_ID = 0x545408A7
CONTENT_TYPE = 0x00000002
HEADER_SIZE = 0xAD0E
FIRST_BLOCK = (HEADER_SIZE + 0xFFF) & ~0xFFF  # 0xB000
BLOCK = 0x1000
PER_TABLE = 0xAA
END = 0xFFFFFF
STAMP = bytes.fromhex('2d6f0020')  # fecha de los archivos (la misma que traen los de Rockstar)
SEX = 0  # separación de bloques 1 -> una sola copia de cada tabla (como los paquetes de Rockstar)


def backing(block):
    r = (((block + PER_TABLE) // PER_TABLE) << SEX) + block
    if block < PER_TABLE:
        return r
    if block < 0x70E4:
        return r + (((block + 0x70E4) // 0x70E4) << SEX)
    return (1 << SEX) + r + (((block + 0x70E4) // 0x70E4) << SEX)


PER_L1 = PER_TABLE * PER_TABLE           # bloques que cubre una tabla de nivel 1 (0x70E4)
STEP = (0xAB << SEX, 0x718F << SEX)      # separación entre tablas de nivel 0 y de nivel 1


def level0_backing(group):
    block = group * PER_TABLE
    if block < PER_TABLE:
        return 0
    num = (block // PER_TABLE) * STEP[0] + (((block // PER_L1) + 1) << SEX)
    return num if block // PER_L1 == 0 else num + (1 << SEX)


def level1_backing(group1):
    block = group1 * PER_L1
    if block < PER_L1:
        return STEP[0]
    return (1 << SEX) + (block // PER_L1) * STEP[1]


def level2_backing():
    return STEP[1]


def le24(value):
    return struct.pack('<I', value)[:3]


def be24(value):
    return struct.pack('>I', value)[1:]


def collect(folder):
    """Entradas como (ruta relativa, es_dir, datos), en el orden de los paquetes de Rockstar: el contenido de
    una carpeta seguido (carpetas y archivos juntos, por nombre) y luego, carpeta por carpeta, lo de adentro."""
    entries = []

    def walk(rel):
        here = os.path.join(folder, rel) if rel else folder
        names = sorted(os.listdir(here), key=lambda n: n.lower())
        subdirs = []
        for name in names:
            path = (rel + '/' if rel else '') + name
            if os.path.isdir(os.path.join(here, name)):
                entries.append((path, True, b''))
                subdirs.append(path)
            else:
                with open(os.path.join(here, name), 'rb') as handle:
                    entries.append((path, False, handle.read()))
        for path in subdirs:
            walk(path)

    walk('')
    return entries


def build(folder, out_dir, display_name):
    entries = collect(folder)
    if len(entries) > 0x40 * 4:
        raise SystemExit('demasiados archivos para esta herramienta')
    table_blocks = max(1, (len(entries) + 0x3F) // 0x40)
    blocks = [bytearray(BLOCK) for _ in range(table_blocks)]  # la tabla de archivos va primero
    chain = list(range(1, table_blocks)) + [END]  # siguiente bloque de cada bloque (como en una FAT)
    index = {}
    raw_table = []
    total_files = 0
    total_size = 0
    for number, (path, is_dir, data) in enumerate(entries):
        index[path] = number
        name = path.rsplit('/', 1)[-1]
        if len(name.encode()) > 0x28:
            raise SystemExit('nombre demasiado largo: ' + name)
        parent = path.rsplit('/', 1)[0] if '/' in path else None
        start = len(blocks) if data else 0
        count = (len(data) + BLOCK - 1) // BLOCK
        for i in range(count):
            chunk = data[i * BLOCK:(i + 1) * BLOCK]
            blocks.append(bytearray(chunk.ljust(BLOCK, b'\0')))
            chain.append(len(blocks) if i + 1 < count else END)
        if not is_dir:
            total_files += 1
            total_size += len(data)
        entry = bytearray(0x40)
        entry[:len(name)] = name.encode()
        entry[0x28] = len(name) | (0x80 if is_dir else 0) | 0x40  # 0x40: bloques consecutivos
        entry[0x29:0x2C] = le24(count)
        entry[0x2C:0x2F] = le24(count)
        entry[0x2F:0x32] = le24(start)
        entry[0x32:0x34] = struct.pack('>h', index[parent] if parent else -1)
        entry[0x34:0x38] = struct.pack('>I', len(data))
        entry[0x38:0x40] = STAMP * 2
        raw_table.append(entry)
    for number, entry in enumerate(raw_table):
        block, slot = divmod(number, 0x40)
        blocks[block][slot * 0x40:(slot + 1) * 0x40] = entry
    allocated = len(blocks)
    if allocated > PER_L1 * PER_TABLE:
        raise SystemExit('paquete demasiado grande (más de 3 niveles de hashes)')
    levels = 1 if allocated <= PER_TABLE else 2 if allocated <= PER_L1 else 3
    groups = (allocated + PER_TABLE - 1) // PER_TABLE
    groups1 = (allocated + PER_L1 - 1) // PER_L1
    positions = [backing(allocated - 1), level0_backing(groups - 1)]
    if levels >= 2:
        positions.append(level1_backing(groups1 - 1))
    if levels == 3:
        positions.append(level2_backing())
    image = bytearray((max(positions) + 1) * BLOCK)
    for number, block in enumerate(blocks):
        at = backing(number) * BLOCK
        image[at:at + BLOCK] = block
    level0 = []
    for group in range(groups):
        table = bytearray(BLOCK)
        for k in range(PER_TABLE):
            number = group * PER_TABLE + k
            if number >= allocated:
                break
            table[k * 0x18:k * 0x18 + 20] = hashlib.sha1(blocks[number]).digest()
            table[k * 0x18 + 20] = 0x80
            table[k * 0x18 + 21:k * 0x18 + 24] = be24(chain[number])
        at = level0_backing(group) * BLOCK
        image[at:at + BLOCK] = table
        level0.append(bytes(table))
    top = hashlib.sha1(level0[0]).digest()
    if levels >= 2:
        level1 = []
        for group1 in range(groups1):
            table = bytearray(BLOCK)
            for k, sub in enumerate(level0[group1 * PER_TABLE:(group1 + 1) * PER_TABLE]):
                table[k * 0x18:k * 0x18 + 20] = hashlib.sha1(sub).digest()
            # al final de las tablas de nivel 1 y 2: cuántos bloques de datos cubren (como en los de Rockstar)
            struct.pack_into('>I', table, 0xFF0, min(allocated - group1 * PER_L1, PER_L1))
            at = level1_backing(group1) * BLOCK
            image[at:at + BLOCK] = table
            level1.append(bytes(table))
        top = hashlib.sha1(level1[0]).digest()
    if levels == 3:
        table = bytearray(BLOCK)
        for k, sub in enumerate(level1):
            table[k * 0x18:k * 0x18 + 20] = hashlib.sha1(sub).digest()
        struct.pack_into('>I', table, 0xFF0, allocated)
        at = level2_backing() * BLOCK
        image[at:at + BLOCK] = table
        top = hashlib.sha1(table).digest()

    header = bytearray(FIRST_BLOCK)
    if KIND == 'CON':
        header[0:4] = b'CON '
        header[4:6] = struct.pack('>H', 0x01A8)
    else:
        header[0:4] = b'LIVE'  # 0x004-0x104: la firma (en blanco); 0x104-0x22C: relleno
    header[0x22C:0x234] = LICENSE  # licencia
    if KIND == 'LIVE': struct.pack_into('>I', header, 0x238, 1)  # banderas de la licencia, como los de Rockstar
    struct.pack_into('>I', header, 0x340, HEADER_SIZE)
    struct.pack_into('>I', header, 0x344, CONTENT_TYPE)
    struct.pack_into('>I', header, 0x348, 2)
    struct.pack_into('>Q', header, 0x34C, len(image))
    struct.pack_into('>I', header, 0x360, TITLE_ID)
    volume = bytearray(0x24)
    volume[0] = 0x24
    volume[2] = 1  # separación de bloques
    volume[3:5] = struct.pack('<H', table_blocks)
    volume[5:8] = le24(0)
    volume[8:0x1C] = top
    volume[0x1C:0x20] = struct.pack('>I', allocated)
    header[0x379:0x379 + 0x24] = volume
    # 0x39D (cuántos archivos) y 0x3A1 (cuánto pesan) van en cero, como en los paquetes de Rockstar.
    title = display_name.encode('utf-16-be')[:0x7E]
    header[0x411:0x411 + len(title)] = title
    header[0xD11:0xD11 + len(title)] = title
    game = 'GTA V'.encode('utf-16-be')
    header[0x1691:0x1691 + len(game)] = game
    header[0x1711] = 0xC0
    content_id = hashlib.sha1(header[0x344:FIRST_BLOCK]).digest()
    header[0x32C:0x340] = content_id
    name = content_id.hex().upper()
    os.makedirs(out_dir, exist_ok=True)
    path = os.path.join(out_dir, name)
    with open(path, 'wb') as handle:
        handle.write(header + image)
    print(name)
    return path


def check(path):
    data = open(path, 'rb').read()
    u32 = lambda o: struct.unpack('>I', data[o:o + 4])[0]
    first = (u32(0x340) + 0xFFF) & ~0xFFF
    sex = (~data[0x37B]) & 1
    if sex != SEX:
        raise SystemExit('esta comprobación solo cubre paquetes con separación de bloques 1')
    volume = data[0x379:0x379 + 0x24]
    allocated = struct.unpack('>I', volume[0x1C:0x20])[0]
    block = lambda n: data[first + backing(n) * BLOCK:first + backing(n) * BLOCK + BLOCK]
    groups = (allocated + PER_TABLE - 1) // PER_TABLE
    tables = []
    nexts = {}
    for group in range(groups):
        at = first + level0_backing(group) * BLOCK
        table = data[at:at + BLOCK]
        for k in range(PER_TABLE):
            number = group * PER_TABLE + k
            if number >= allocated:
                break
            if hashlib.sha1(block(number)).digest() != table[k * 0x18:k * 0x18 + 20]:
                raise SystemExit('hash incorrecto en el bloque %d' % number)
            nexts[number] = int.from_bytes(table[k * 0x18 + 21:k * 0x18 + 24], 'big')
        tables.append(table)
    top_table = tables[0]
    if allocated > PER_TABLE:
        groups1 = (allocated + PER_L1 - 1) // PER_L1
        tables1 = []
        for group1 in range(groups1):
            at = first + level1_backing(group1) * BLOCK
            table1 = data[at:at + BLOCK]
            for k, table in enumerate(tables[group1 * PER_TABLE:(group1 + 1) * PER_TABLE]):
                if hashlib.sha1(table).digest() != table1[k * 0x18:k * 0x18 + 20]:
                    raise SystemExit('hash incorrecto en la tabla de nivel 0 %d' % (group1 * PER_TABLE + k))
            if struct.unpack('>I', table1[0xFF0:0xFF4])[0] != min(allocated - group1 * PER_L1, PER_L1):
                raise SystemExit('la tabla de nivel 1 %d no dice cuántos bloques cubre' % group1)
            tables1.append(table1)
        top_table = tables1[0]
        if allocated > PER_L1:
            at = first + level2_backing() * BLOCK
            top_table = data[at:at + BLOCK]
            for k, table1 in enumerate(tables1):
                if hashlib.sha1(table1).digest() != top_table[k * 0x18:k * 0x18 + 20]:
                    raise SystemExit('hash incorrecto en la tabla de nivel 1 %d' % k)
            if struct.unpack('>I', top_table[0xFF0:0xFF4])[0] != allocated:
                raise SystemExit('la tabla de nivel 2 no dice cuántos bloques cubre')
    check_chains(data, first, volume, nexts, block)
    if hashlib.sha1(top_table).digest() != volume[8:0x1C]:
        raise SystemExit('hash raíz incorrecto')
    if hashlib.sha1(data[0x344:first]).digest() != data[0x32C:0x340]:
        raise SystemExit('Content ID incorrecto')
    print('%s: %s, tipo %08X, juego %08X, %d bloques; hashes y Content ID correctos' % (
        os.path.basename(path), data[:4].decode('latin1').strip(), u32(0x344), u32(0x360), allocated))


def check_chains(data, first, volume, nexts, block):
    """Cada archivo debe poder leerse siguiendo la cadena de bloques, como lo hace la consola."""
    def walk(start, count, what):
        got = []
        n = start
        while n != END:
            if n in got or n not in nexts or len(got) > count:
                raise SystemExit('cadena de bloques rota en ' + what)
            got.append(n)
            n = nexts[n]
        if len(got) != count or (count and got != list(range(start, start + count))):
            raise SystemExit('cadena de bloques rota en ' + what)
    table_blocks = struct.unpack('<H', volume[3:5])[0]
    table_start = int.from_bytes(volume[5:8], 'little')
    walk(table_start, table_blocks, 'la tabla de archivos')
    table = b''.join(block(table_start + i) for i in range(table_blocks))
    for i in range(0, len(table), 0x40):
        e = table[i:i + 0x40]
        if e[0] == 0:
            break
        name = e[:e[0x28] & 0x3F].decode('latin1')
        if e[0x28] & 0x80:
            continue
        count = int.from_bytes(e[0x2C:0x2F], 'little')
        if count != (struct.unpack('>I', e[0x34:0x38])[0] + BLOCK - 1) // BLOCK:
            raise SystemExit('tamaño y bloques no coinciden en ' + name)
        if count:
            walk(int.from_bytes(e[0x2F:0x32], 'little'), count, name)


KIND = 'CON'
LICENSE = b'\xff' * 8  # cualquier perfil y cualquier consola; --license <16 hex> para otra


def main():
    global KIND, LICENSE
    if '--live' in sys.argv:
        KIND = 'LIVE'
        sys.argv.remove('--live')
    if '--con' in sys.argv:
        sys.argv.remove('--con')
    if '--license' in sys.argv:
        i = sys.argv.index('--license')
        LICENSE = bytes.fromhex(sys.argv[i + 1])
        del sys.argv[i:i + 2]
    if len(sys.argv) >= 3 and sys.argv[1] == 'check':
        check(sys.argv[2])
    elif len(sys.argv) >= 4 and sys.argv[1] == 'build':
        name = 'Los Santos Zombi'
        if '--name' in sys.argv:
            name = sys.argv[sys.argv.index('--name') + 1]
        check(build(sys.argv[2], sys.argv[3], name))
    else:
        raise SystemExit(__doc__)


if __name__ == '__main__':
    main()
