#!/usr/bin/env python3
"""Pruebas del protocolo con ftplib contra la versión de Linux (build/ftp-host)."""
import ftplib
import hashlib
import io
import os
import random
import shutil
import socket
import subprocess
import sys
import tempfile
import threading
import time

HERE = os.path.dirname(os.path.abspath(__file__))
SERVER = os.path.join(HERE, '..', 'build', 'ftp-host')
PORT = 25565 + random.randint(1000, 20000)


def wait_port(port):
    for _ in range(100):
        try:
            socket.create_connection(('127.0.0.1', port), 0.2).close()
            return
        except OSError:
            time.sleep(0.05)
    raise RuntimeError('el servidor no abrió el puerto')


def login(user='yo', password='clave', passive=True):
    f = ftplib.FTP()
    f.connect('127.0.0.1', PORT, timeout=20)
    f.login(user, password)
    f.set_pasv(passive)
    return f


def main():
    root = tempfile.mkdtemp()
    for d in ('Hdd1', 'Usb0', 'Dvd'):
        os.mkdir(os.path.join(root, d))
    with open(os.path.join(root, 'Dvd', 'default.xex'), 'wb') as f:
        f.write(b'x' * 1000)
    ini = os.path.join(root, 'ftp.ini')
    with open(ini, 'w') as f:
        f.write('[ftp]\nusuario=yo\ncontraseña=clave\npuerto=%d\nsolo_lectura=0\n' % PORT)
    server = subprocess.Popen([SERVER, root, ini])
    failures = []

    def check(name, condition):
        print(('ok   ' if condition else 'FALLA ') + name)
        if not condition:
            failures.append(name)

    try:
        wait_port(PORT)
        try:
            login(password='mala')
            check('contraseña mala rechazada', False)
        except ftplib.error_perm:
            check('contraseña mala rechazada', True)

        f = login()
        check('raíz lista unidades y capturas',
              sorted(f.nlst()) == ['Dvd', 'Hdd1', 'Usb0', 'captura-lineal.bmp', 'captura.bmp', 'captura.jpg'])
        lines = []
        f.retrlines('LIST', lines.append)
        check('LIST de raíz estilo unix', len(lines) == 6 and sum(l.startswith('drwxr-xr-x') for l in lines) == 3 and
              sum(l.startswith('-rw-r--r--') for l in lines) == 3)

        data = os.urandom(23 * 1024 * 1024 + 12345)
        start = time.time()
        f.storbinary('STOR /Hdd1/grande.bin', io.BytesIO(data), 1 << 20)
        up = time.time() - start
        check('STOR grande', open(os.path.join(root, 'Hdd1', 'grande.bin'), 'rb').read() == data)
        out = io.BytesIO()
        start = time.time()
        f.retrbinary('RETR /Hdd1/grande.bin', out.write, 1 << 20)
        down = time.time() - start
        check('RETR grande', out.getvalue() == data)
        print('     (local: subida %.0f MB/s, bajada %.0f MB/s)' % (len(data) / up / 1e6, len(data) / down / 1e6))
        check('SIZE', f.size('/Hdd1/grande.bin') == len(data))
        check('MDTM', f.sendcmd('MDTM /Hdd1/grande.bin').startswith('213 20'))

        out = io.BytesIO()
        f.retrbinary('RETR /Hdd1/grande.bin', out.write, rest=1000000)
        check('REST + RETR', out.getvalue() == data[1000000:])

        f.storbinary('STOR /Hdd1/parcial.bin', io.BytesIO(data[:500000]))
        f.storbinary('STOR /Hdd1/parcial.bin', io.BytesIO(data[500000:900000]), rest=500000)
        check('REST + STOR (reanudar subida)',
              open(os.path.join(root, 'Hdd1', 'parcial.bin'), 'rb').read() == data[:900000])
        f.storbinary('APPE /Hdd1/parcial.bin', io.BytesIO(b'fin'))
        check('APPE', open(os.path.join(root, 'Hdd1', 'parcial.bin'), 'rb').read() == data[:900000] + b'fin')
        f.storbinary('STOR /Hdd1/parcial.bin', io.BytesIO(b'corto'))
        check('STOR recorta lo viejo', open(os.path.join(root, 'Hdd1', 'parcial.bin'), 'rb').read() == b'corto')

        # V2.0: sumas por trozos, escribir en un trozo sin recortar y cortar el tamaño.
        import zlib
        import struct as st

        def sums_local(blob, piece):
            return b''.join(st.pack('>II', zlib.crc32(blob[i:i + piece]), zlib.adler32(blob[i:i + piece]))
                            for i in range(0, len(blob), piece))

        def sums_remote(piece, first, count, path):
            out = io.BytesIO()
            f.retrbinary('SITE SUMAS %d %d %d %s' % (piece, first, count, path), out.write)
            return out.getvalue()

        check('FEAT anuncia SITE SUMAS', 'SITE SUMAS' in f.sendcmd('FEAT'))
        check('SITE SUMAS de todo', sums_remote(65536, 0, 0, '/Hdd1/grande.bin') == sums_local(data, 65536))
        check('SITE SUMAS trozo grande (mayor que el búfer)',
              sums_remote(1 << 20, 0, 0, '/Hdd1/grande.bin') == sums_local(data, 1 << 20))
        check('SITE SUMAS de un rango', sums_remote(4096, 100, 7, '/Hdd1/grande.bin') ==
              sums_local(data[100 * 4096:107 * 4096], 4096))
        last = (len(data) - 1) // 65536
        check('SITE SUMAS del último trozo (incompleto)', sums_remote(65536, last, 5, '/Hdd1/grande.bin') ==
              sums_local(data[last * 65536:], 65536))
        try:
            sums_remote(1000, 0, 0, '/Hdd1/grande.bin')
            check('SITE SUMAS rechaza trozo raro', False)
        except ftplib.error_perm:
            check('SITE SUMAS rechaza trozo raro', True)
        f.storbinary('STOR /Hdd1/vacio.bin', io.BytesIO(b''))
        check('SITE SUMAS de archivo vacío', sums_remote(65536, 0, 0, '/Hdd1/vacio.bin') == b'')

        patched = bytearray(data)
        patched[0:5000] = os.urandom(5000)
        patched[7000000:7000300] = os.urandom(300)
        f.storbinary('SITE ESCRIBIR 0 /Hdd1/grande.bin', io.BytesIO(bytes(patched[0:65536])))
        f.storbinary('SITE ESCRIBIR %d /Hdd1/grande.bin' % (7000000 // 65536 * 65536),
                     io.BytesIO(bytes(patched[7000000 // 65536 * 65536:7000000 // 65536 * 65536 + 65536])))
        on_disk = open(os.path.join(root, 'Hdd1', 'grande.bin'), 'rb').read()
        check('SITE ESCRIBIR en 0 no recorta', on_disk == bytes(patched))
        f.storbinary('SITE ESCRIBIR %d /Hdd1/grande.bin' % len(data), io.BytesIO(b'cola'))
        check('SITE ESCRIBIR al final agranda', open(os.path.join(root, 'Hdd1', 'grande.bin'), 'rb').read() ==
              bytes(patched) + b'cola')
        check('SITE CORTAR', f.sendcmd('SITE CORTAR %d /Hdd1/grande.bin' % len(data)).startswith('200') and
              open(os.path.join(root, 'Hdd1', 'grande.bin'), 'rb').read() == bytes(patched))
        try:
            f.storbinary('SITE ESCRIBIR 0 /Hdd1/no-existe.bin', io.BytesIO(b'x'))
            check('SITE ESCRIBIR pide que exista', False)
        except ftplib.error_perm:
            check('SITE ESCRIBIR pide que exista', not os.path.exists(os.path.join(root, 'Hdd1', 'no-existe.bin')))
        try:
            f.storbinary('SITE ESCRIBIR %d /Hdd1/grande.bin' % (len(data) + 10), io.BytesIO(b'x'))
            check('SITE ESCRIBIR no deja huecos', False)
        except ftplib.error_perm:
            check('SITE ESCRIBIR no deja huecos', True)
        try:
            f.storbinary('SITE ESCRIBIR 0 /Dvd/default.xex', io.BytesIO(b'x'))
            check('SITE ESCRIBIR respeta solo lectura', False)
        except ftplib.error_perm:
            check('SITE ESCRIBIR respeta solo lectura', True)
        f.storbinary('STOR /Hdd1/grande.bin', io.BytesIO(data))
        f.delete('/Hdd1/vacio.bin')

        f.cwd('/Hdd1')
        f.mkd('Juegos')
        f.cwd('Juegos')
        check('PWD', f.pwd() == '/Hdd1/Juegos')
        f.storbinary('STOR nombre con espacios ñ.txt', io.BytesIO(b'hola'))
        check('nombre con espacios y ñ', os.path.exists(os.path.join(root, 'Hdd1', 'Juegos', 'nombre con espacios ñ.txt')))
        f.cwd('..')
        check('CWD ..', f.pwd() == '/Hdd1')
        f.cwd('../../..')
        check('no sale de la raíz', f.pwd() == '/')
        f.cwd('/Hdd1')
        lines = []
        f.retrlines('LIST -la /Hdd1', lines.append)
        names = sorted(l.split(None, 8)[8] for l in lines)
        check('LIST -la ruta', names == ['Juegos', 'grande.bin', 'parcial.bin'])
        check('LIST tamaño', any(l.startswith('-rw-r--r--') and (' %d ' % len(data)) in l for l in lines))
        entries = dict(f.mlsd('/Hdd1'))
        check('MLSD', entries['Juegos']['type'] == 'dir' and entries['grande.bin']['size'] == str(len(data)))

        f.rename('/Hdd1/Juegos/nombre con espacios ñ.txt', '/Hdd1/movido.txt')
        check('RNFR/RNTO', os.path.exists(os.path.join(root, 'Hdd1', 'movido.txt')))
        f.delete('/Hdd1/movido.txt')
        check('DELE', not os.path.exists(os.path.join(root, 'Hdd1', 'movido.txt')))
        f.rmd('/Hdd1/Juegos')
        check('RMD', not os.path.exists(os.path.join(root, 'Hdd1', 'Juegos')))

        try:
            f.storbinary('STOR /Dvd/x.bin', io.BytesIO(b'no'))
            check('Dvd de solo lectura', False)
        except ftplib.error_perm:
            check('Dvd de solo lectura', True)
        out = io.BytesIO()
        f.retrbinary('RETR /Dvd/default.xex', out.write)
        check('leer del Dvd', out.getvalue() == b'x' * 1000)
        try:
            f.retrbinary('RETR /Hdd1/no-existe', out.write)
            check('archivo que no existe', False)
        except ftplib.error_perm:
            check('archivo que no existe', True)

        # Captura de pantalla: la pantalla de mentiras de host.c, en baldosas, debe salir derecha en el BMP.
        import struct
        check('raíz muestra captura.bmp', 'captura.bmp' in f.nlst('/'))
        check('SIZE de captura', f.size('/captura.bmp') == 54 + 1280 * 3 * 720)
        out = io.BytesIO()
        f.retrbinary('RETR /captura.bmp', out.write, 1 << 20)
        bmp = out.getvalue()
        w, h = struct.unpack('<ii', bmp[18:26])
        bits = struct.unpack('<H', bmp[28:30])[0]
        good = bmp[:2] == b'BM' and (w, h, bits) == (1280, 720, 24) and len(bmp) == 54 + 1280 * 3 * 720
        for x, y in ((0, 0), (5, 9), (31, 31), (640, 360), (1279, 719), (700, 17)):
            at = 54 + (719 - y) * 1280 * 3 + x * 3
            good = good and bmp[at:at + 3] == bytes(((x + y) & 255, y & 255, x & 255))
        check('captura.bmp sale derecha', good)
        check('captura guardada en Hdd1/Capturas',
              open(os.path.join(root, 'Hdd1', 'Capturas', 'captura-0001.bmp'), 'rb').read() == bmp)
        out = io.BytesIO()
        f.retrbinary('RETR /captura-lineal.bmp', out.write, 1 << 20)
        out2 = io.BytesIO()
        f.retrbinary('RETR /captura.bmp', out2.write, 1 << 20)  # la tercera: por franjas
        check('captura por franjas también sale derecha', out2.getvalue() == bmp)
        check('captura lineal es otra imagen', len(out.getvalue()) == len(bmp) and out.getvalue() != bmp and
              os.path.exists(os.path.join(root, 'Hdd1', 'Capturas', 'captura-0002.bmp')))

        # V1.5: captura.jpg, de un tirón y por franjas (la sexta captura), tiene que ser la misma imagen que el BMP.
        def jpg_capture():
            out = io.BytesIO()
            f.retrbinary('RETR /captura.jpg', out.write, 1 << 20)
            return out.getvalue()
        jpgs = [jpg_capture(), jpg_capture(), jpg_capture()]
        check('captura.jpg es un JPG chico', all(j[:2] == b'\xff\xd8' and j[-2:] == b'\xff\xd9' and
                                                 len(j) < len(bmp) // 4 for j in jpgs))
        check('captura.jpg guardada en Hdd1/Capturas, con el número siguiente',
              open(os.path.join(root, 'Hdd1', 'Capturas', 'captura-0006.jpg'), 'rb').read() == jpgs[2])
        check('SIZE de captura.jpg: lo que pesó la última', f.size('/captura.jpg') == len(jpgs[2]))
        try:
            from PIL import Image
        except ImportError:
            Image = None
        if Image:
            want = Image.frombytes('RGB', (1280, 720), bmp[54:], 'raw', 'BGR', 0, -1).tobytes()
            for n, j in enumerate(jpgs):
                img = Image.open(io.BytesIO(j))
                got = img.convert('RGB').tobytes()
                mse = sum((a - b) ** 2 for a, b in zip(want[::97], got[::97])) / len(want[::97])
                check(f'captura.jpg {n + 1} se abre igual que el BMP ({img.size[0]}x{img.size[1]}, error {mse:.0f})',
                      img.size == (1280, 720) and mse < 60)

        f.sendcmd('EPSV')  # EPSV suelto, luego el modo activo
        f2 = login(passive=False)
        out = io.BytesIO()
        f2.retrbinary('RETR /Dvd/default.xex', out.write)
        check('modo activo (PORT)', out.getvalue() == b'x' * 1000)
        f2.quit()

        # Varios clientes a la vez.
        digest = hashlib.md5(data).hexdigest()
        results = []

        def worker():
            g = login()
            buf = io.BytesIO()
            g.retrbinary('RETR /Hdd1/grande.bin', buf.write, 1 << 20)
            results.append(hashlib.md5(buf.getvalue()).hexdigest() == digest)
            g.quit()

        threads = [threading.Thread(target=worker) for _ in range(6)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        check('6 clientes a la vez', results == [True] * 6)

        # Cliente que se corta a mitad de una bajada: el servidor sigue vivo.
        g = login()
        conn = g.transfercmd('RETR /Hdd1/grande.bin')
        conn.recv(1000)
        conn.close()
        g.sock.close()
        time.sleep(0.5)
        h = login()
        check('sigue vivo tras un corte', h.size('/Hdd1/grande.bin') == len(data))
        h.quit()
        f.quit()
    finally:
        server.terminate()
        server.wait()

    # V2.4: en la consola los bloques grandes no pasan de 2 MB entre todos. Ocho a la vez (el máximo) deben poder bajar.
    server = subprocess.Popen([SERVER, root, ini],
                              env=dict(os.environ, FTP_PRUEBA_TOPE='1', FTP_MEMORIA_TOTAL=str(2 << 20)))
    try:
        wait_port(PORT)
        gate, eight = threading.Barrier(8), []

        def together():
            g = login()
            conn = None
            try:
                gate.wait(20)
                conn = g.transfercmd('RETR /Hdd1/grande.bin')
                gate.wait(20)   # las ocho bajadas abiertas al mismo tiempo, con sus búferes tomados
                got = hashlib.md5()
                while piece := conn.recv(1 << 20):
                    got.update(piece)
                eight.append(got.hexdigest() == digest)
            except Exception as error:
                gate.abort()
                eight.append(str(error))
            finally:
                if conn:
                    conn.close()

        threads = [threading.Thread(target=together) for _ in range(8)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        check('8 a la vez con el tope de memoria de la consola', eight == [True] * 8)
    finally:
        server.terminate()
        server.wait()

    # V1.6: la consola sin memoria para bloques grandes (juego pesado): el JPG se arma por franjas y tiene que salir.
    server = subprocess.Popen([SERVER, root, ini], env=dict(os.environ, FTP_MEMORIA_MAX=str(256 * 1024)))
    try:
        wait_port(PORT)
        f = login()
        out = io.BytesIO()
        f.retrbinary('RETR /captura.jpg', out.write, 1 << 20)
        j = out.getvalue()
        ok = j[:2] == b'\xff\xd8' and j[-2:] == b'\xff\xd9'
        if ok and Image:
            img = Image.open(io.BytesIO(j))
            got = img.convert('RGB').tobytes()
            mse = sum((a - b) ** 2 for a, b in zip(want[::97], got[::97])) / len(want[::97])
            ok = img.size == (1280, 720) and mse < 60
        check('sin memoria grande: el JPG sale (antes fallaba)', ok)
        f.quit()
    finally:
        server.terminate()
        server.wait()

    # V2.4.1: con el tope de la consola la pantalla se guarda apretada (brillo y color): debe verse igual.
    server = subprocess.Popen([SERVER, root, ini],
                              env=dict(os.environ, FTP_PRUEBA_TOPE='1', FTP_MEMORIA_TOTAL=str(2 << 20)))
    try:
        wait_port(PORT)
        f = login()
        for kind in ('jpg', 'bmp'):
            out = io.BytesIO()
            f.nlst('/')  # el listado deja búferes tomados: la captura los devuelve primero
            f.retrbinary('RETR /captura.' + kind, out.write, 1 << 20)
            ok = len(out.getvalue()) > 1000
            if ok and Image:
                got = Image.open(io.BytesIO(out.getvalue())).convert('RGB').tobytes()
                mse = sum((a - b) ** 2 for a, b in zip(want[::97], got[::97])) / len(want[::97])
                ok = len(got) == len(want) and mse < 60
            check(f'captura.{kind} con el tope de la consola se ve igual', ok)
        f.quit()
    finally:
        server.terminate()
        server.wait()

    # V1.7: el juego en movimiento (cada cuadro corre el azul 40). Se mira de qué cuadro salió cada franja de 16 filas:
    # en la V1.6 se leía una franja, se comprimía, se leía la otra... y salían de muchísimos cuadros (rayas).
    def frames_in(j):
        img = Image.open(io.BytesIO(j)).convert('RGB')
        px = img.load()
        found = []
        for top in range(0, 720, 16):
            shifts = sorted((px[x, y][2] - x - y) % 256 for y in range(top + 4, top + 12, 3) for x in range(7, 1280, 53))
            s = shifts[len(shifts) // 2]
            if not any(min((s - g) % 256, (g - s) % 256) < 10 for g in found):
                found.append(s)
        return len(found)

    TOPE = {'FTP_PRUEBA_TOPE': '1', 'FTP_MEMORIA_TOTAL': str(2 << 20)}
    for name, env, limit in [('con memoria', {}, 3),
                             ('con memoria solo para la mitad', {'FTP_MEMORIA_TOTAL': str(30 * 61440 + 200000)}, None),
                             ('con el tope de la consola (V2.4.1)', TOPE, None),
                             ('congelado y con el tope de la consola (V2.4.1)', dict(TOPE, FTP_PRUEBA_CONGELAR='1'), 1),
                             ('con el juego congelado (V1.8)', {'FTP_PRUEBA_CONGELAR': '1'}, 1),
                             ('congelado y con poca memoria', {'FTP_PRUEBA_CONGELAR': '1',
                                                               'FTP_MEMORIA_TOTAL': str(30 * 61440 + 200000)}, 1)]:
        server = subprocess.Popen([SERVER, root, ini], env=dict(os.environ, FTP_PRUEBA_MOVIMIENTO='1', **env))
        try:
            wait_port(PORT)
            f = login()
            out = io.BytesIO()
            f.retrbinary('RETR /captura.jpg', out.write, 1 << 20)
            j = out.getvalue()
            ok = j[:2] == b'\xff\xd8' and j[-2:] == b'\xff\xd9'
            if ok and Image:
                n = frames_in(j)
                print(f'   ({name}: franjas de {n} cuadros distintos)')
                ok = limit is None or n <= limit
            check(f'en movimiento, {name}: el JPG sale' + ('' if limit is None else ' sin rayas de muchos cuadros'), ok)
            if limit is not None:
                for _ in range(2):  # la tercera captura va por franjas, como en la consola
                    out = io.BytesIO()
                    f.retrbinary('RETR /captura.bmp', out.write, 1 << 20)
                ok = out.getvalue()[:2] == b'BM'
                if ok and Image:
                    n = frames_in(out.getvalue())
                    print(f'   (BMP por franjas, {name}: franjas de {n} cuadros distintos)')
                    ok = n <= limit
                check(f'en movimiento, {name}: el BMP por franjas sale sin rayas de muchos cuadros', ok)
            f.quit()
        finally:
            server.terminate()
            server.wait()
    # V2.2: copiar y mover dentro de la consola (SITE DE + SITE COPIA / SITE MUEVE), entre cualquier par de unidades.
    os.mkdir(os.path.join(root, 'Usb1'))

    def inside(f, src, verb, dst):
        """Manda SITE DE y SITE <verb>; devuelve (respuestas 110, respuesta final)."""
        f.sendcmd('SITE DE ' + src)
        f.putcmd('SITE %s %s' % (verb, dst))
        steps = []
        while True:
            r = f.getmultiline()
            if r.startswith('110'):
                steps.append(r)
            elif not r.startswith('150'):
                return steps, r

    def tree(path):
        out = {}
        for d, dirs, files in os.walk(path):
            rel = os.path.relpath(d, path)
            out[rel + '/'] = None
            for n in files:
                out[os.path.join(rel, n)] = open(os.path.join(d, n), 'rb').read()
        return out

    def temps():
        return [os.path.join(d, n) for d, _, fs in os.walk(root) for n in fs if n.startswith('~copia360-')]

    def make_game(base):
        os.makedirs(os.path.join(base, 'Content', 'datos', 'vacia'))
        with open(os.path.join(base, 'default.xex'), 'wb') as g:
            g.write(os.urandom(3 * 1024 * 1024 + 17))
        with open(os.path.join(base, 'Content', 'datos', 'parte1.bin'), 'wb') as g:
            g.write(os.urandom(700001))
        open(os.path.join(base, 'Content', 'vacio.txt'), 'wb').close()
        with open(os.path.join(base, 'Con espacios y ñ.txt'), 'wb') as g:
            g.write('hola parce'.encode())

    def p(*parts):
        return os.path.join(root, *parts)

    server = subprocess.Popen([SERVER, root, ini])
    try:
        wait_port(PORT)
        f = login()
        check('FEAT anuncia SITE COPIA y MUEVE', 'COPIA MUEVE' in f.sendcmd('FEAT'))
        big = open(p('Hdd1', 'grande.bin'), 'rb').read()
        steps, end = inside(f, '/Hdd1/grande.bin', 'COPIA', '/Usb0/copia de grande.bin')
        check('copiar archivo del disco a la USB', end.startswith('250') and 'comprobado' in end and
              open(p('Usb0', 'copia de grande.bin'), 'rb').read() == big and os.path.exists(p('Hdd1', 'grande.bin')))

        make_game(p('Hdd1', 'Juego'))
        want = tree(p('Hdd1', 'Juego'))
        steps, end = inside(f, '/Hdd1/Juego', 'COPIA', '/Usb1/Juego')
        check('copiar carpeta con subcarpetas (Hdd1 -> Usb1)', end.startswith('250 Copiado: 4 archivos') and
              tree(p('Usb1', 'Juego')) == want and tree(p('Hdd1', 'Juego')) == want)
        steps, end = inside(f, '/Usb1/Juego', 'COPIA', '/Usb0/Juego')
        check('copiar entre dos USB (Usb1 -> Usb0)', end.startswith('250') and tree(p('Usb0', 'Juego')) == want)
        steps, end = inside(f, '/Hdd1/Juego', 'MUEVE', '/Hdd1/Movido')
        check('mover en el mismo disco (renombra)', end.startswith('250') and tree(p('Hdd1', 'Movido')) == want and
              not os.path.exists(p('Hdd1', 'Juego')))
        steps, end = inside(f, '/Usb1/Juego', 'MUEVE', '/Usb0/Juego movido')
        check('mover entre unidades (copia y borra el original)', end.startswith('250 Movido') and
              tree(p('Usb0', 'Juego movido')) == want and not os.path.exists(p('Usb1', 'Juego')))
        steps, end = inside(f, '/Hdd1/Movido/default.xex', 'MUEVE', '/Usb1/default.xex')
        check('mover un archivo entre unidades', end.startswith('250') and not os.path.exists(p('Hdd1', 'Movido', 'default.xex'))
              and open(p('Usb1', 'default.xex'), 'rb').read() == want['./default.xex'])
        steps, end = inside(f, '/Usb1/default.xex', 'MUEVE', '/Hdd1/Movido/default.xex')

        # Juntar: la carpeta ya existe, con un archivo distinto y otro de más.
        with open(p('Usb0', 'Juego', 'default.xex'), 'wb') as g:
            g.write(b'viejo')
        with open(p('Usb0', 'Juego', 'extra.txt'), 'wb') as g:
            g.write(b'se queda')
        steps, end = inside(f, '/Hdd1/Movido', 'COPIA', '/Usb0/Juego')
        got = tree(p('Usb0', 'Juego'))
        check('copiar sobre una carpeta que ya existe: reemplaza y junta', end.startswith('250') and
              got.pop('./extra.txt', None) == b'se queda' and got == want)
        steps, end = inside(f, '/Usb0/Juego', 'MUEVE', '/Usb0/Juego/adentro')
        check('no deja mover una carpeta adentro de sí misma', end.startswith('553') and os.path.exists(p('Usb0', 'Juego')))
        steps, end = inside(f, '/Usb0/Juego/Content', 'COPIA', '/Usb0/Juego')
        check('ni copiarla encima de la de afuera', end.startswith('553'))
        steps, end = inside(f, '/Dvd/default.xex', 'COPIA', '/Hdd1/del disco.xex')
        check('copiar del disco del lector', end.startswith('250') and open(p('Hdd1', 'del disco.xex'), 'rb').read() == b'x' * 1000)
        steps, end = inside(f, '/Dvd/default.xex', 'MUEVE', '/Hdd1/otro.xex')
        check('no deja mover desde el lector', end.startswith('550') and os.path.exists(p('Dvd', 'default.xex')))
        steps, end = inside(f, '/Hdd1/grande.bin', 'COPIA', '/Dvd/grande.bin')
        check('no deja copiar al lector', end.startswith('550') and not os.path.exists(p('Dvd', 'grande.bin')))
        try:
            f.sendcmd('SITE COPIA /Hdd1/x')
            check('COPIA sin DE se rechaza', False)
        except ftplib.error_perm as e:
            check('COPIA sin DE se rechaza', str(e).startswith('503'))
        try:
            f.sendcmd('SITE DE /Hdd1/no-existe')
            check('DE de algo que no existe', False)
        except ftplib.error_perm:
            check('DE de algo que no existe', True)
        steps, end = inside(f, '/Hdd1/grande.bin', 'COPIA', '/Usb0/Juego')
        check('un archivo no pisa una carpeta', end.startswith('451') and os.path.isdir(p('Usb0', 'Juego')))
        steps, end = inside(f, '/Hdd1/Movido', 'COPIA', '/Usb0/copia de grande.bin')
        check('una carpeta no pisa un archivo', end.startswith('451') and os.path.isfile(p('Usb0', 'copia de grande.bin')))
        steps, end = inside(f, '/Hdd1/grande.bin', 'COPIA', '/Usb2/grande.bin')
        check('unidad que no está', end[0] == '5')
        steps, end = inside(f, '/Usb0', 'COPIA', '/Hdd1/Respaldo USB')
        check('copiar una unidad entera a una carpeta', end.startswith('250') and
              tree(p('Hdd1', 'Respaldo USB')) == tree(p('Usb0')))
        steps, end = inside(f, '/Usb0', 'MUEVE', '/Hdd1/Respaldo 2')
        check('no deja mover una unidad entera', end.startswith('550'))
        f.sendcmd('SITE COMPROBAR NO')
        steps, end = inside(f, '/Hdd1/grande.bin', 'COPIA', '/Usb1/sin comprobar.bin')
        check('SITE COMPROBAR NO', end.startswith('250') and 'comprobado' not in end and
              open(p('Usb1', 'sin comprobar.bin'), 'rb').read() == big)
        f.sendcmd('SITE COMPROBAR SI')
        check('rutas con espacios y ñ', os.path.exists(p('Usb0', 'Juego movido', 'Con espacios y ñ.txt')))
        check('sin nombres provisionales sueltos', temps() == [])
        f.sendcmd('NOOP')
        f.quit()
    finally:
        server.terminate()
        server.wait()

    # Que no quepa, que la copia salga dañada, cancelar con ABOR y cortar la conexión.
    for name, env in [('no cabe', {'FTP_PRUEBA_LIBRE': '1000000'}), ('dañada', {'FTP_PRUEBA_DANAR': '1'}),
                      ('lenta', {'FTP_PRUEBA_LENTO': '40'})]:
        server = subprocess.Popen([SERVER, root, ini], env=dict(os.environ, **env))
        try:
            wait_port(PORT)
            f = login()
            if name == 'no cabe':
                steps, end = inside(f, '/Hdd1/grande.bin', 'COPIA', '/Usb1/no cabe.bin')
                check('no cabe: lo dice antes de empezar', end.startswith('552') and 'quedan' in end and
                      not os.path.exists(p('Usb1', 'no cabe.bin')))
                steps, end = inside(f, '/Hdd1/Movido', 'MUEVE', '/Hdd1/Renombrado')
                check('mover en el mismo disco no necesita espacio', end.startswith('250'))
                inside(f, '/Hdd1/Renombrado', 'MUEVE', '/Hdd1/Movido')
            elif name == 'dañada':
                steps, end = inside(f, '/Hdd1/grande.bin', 'MUEVE', '/Usb1/dañada.bin')
                check('copia dañada: se descarta y el original sigue', end.startswith('451') and 'distinta' in end and
                      not os.path.exists(p('Usb1', 'dañada.bin')) and os.path.exists(p('Hdd1', 'grande.bin')) and temps() == [])
            else:
                f.sendcmd('SITE DE /Hdd1/grande.bin')
                f.putcmd('SITE COPIA /Usb1/cancelada.bin')
                first = f.getmultiline()
                step = f.getmultiline()
                while not step.startswith('110') or int(step.split()[1]) == 0:
                    step = f.getmultiline()
                f.putcmd('ABOR')
                replies = [f.getmultiline()]
                while replies[-1].startswith('110'):
                    replies[-1:] = [f.getmultiline()]
                replies.append(f.getmultiline())
                check('avance cada segundo (110 hechos total ...)', first.startswith('150') and
                      len(step.split()) >= 6 and int(step.split()[2]) == len(big))
                check('ABOR cancela y borra lo que iba a medias', replies[0].startswith('426') and
                      replies[1].startswith('226') and not os.path.exists(p('Usb1', 'cancelada.bin')) and temps() == [])
                f.sendcmd('NOOP')
                f.sendcmd('SITE DE /Hdd1/grande.bin')
                f.putcmd('SITE MUEVE /Usb1/cortada.bin')
                while not f.getmultiline().startswith('110'):
                    pass
                f.sock.shutdown(socket.SHUT_RDWR)
                f.sock.close()
                time.sleep(1.5)
                check('cerrar la conexión cancela, borra lo de a medias y no toca el original',
                      not os.path.exists(p('Usb1', 'cortada.bin')) and temps() == [] and
                      open(p('Hdd1', 'grande.bin'), 'rb').read() == big)
                f = login()
                check('después de cancelar sigue atendiendo', 'Hdd1' in f.nlst('/'))
            f.quit()
        finally:
            server.terminate()
            server.wait()

    # V2.3: un archivo por varias conexiones (SITE CARRILES).
    def lanes(f, command, data, count=4, block=32768, promised=None, order=None, numbers=None, stop=None):
        f.sendcmd('SITE CARRILES %d %d %d' % (count, block, len(data) if promised is None else promised))
        host, port = f.makepasv()
        socks = [socket.create_connection((host, port), 20) for _ in range(count)]
        for i, k in enumerate(numbers or order or range(count)):
            socks[i].sendall(bytes([k]))
        if order:  # se conectaron en otro orden: cada una sabe qué carril es
            socks = [socks[order.index(k)] for k in range(count)]
        first = f.sendcmd(command) if not isinstance(command, tuple) else [f.sendcmd(c) for c in command][-1]

        def push(k):
            try:
                for n, at in enumerate(range(k * block, len(data), count * block)):
                    if stop is not None and at >= stop:
                        break
                    socks[k].sendall(data[at:at + block])
                socks[k].shutdown(socket.SHUT_WR)
            except OSError:
                pass
        threads = [threading.Thread(target=push, args=(k,)) for k in range(count)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        try:
            end = f.getresp()
        except ftplib.Error as e:
            end = str(e)
        for s in socks:
            s.close()
        return first, end

    server = subprocess.Popen([SERVER, root, ini])
    try:
        wait_port(PORT)
        f = login()
        check('FEAT anuncia los carriles y conserva lo de antes', 'COPIA MUEVE' in f.sendcmd('FEAT') and 'CARRILES' in f.sendcmd('FEAT'))
        for size in (1, 32767, 32768, 32769, 131072, 262144, 1048576 + 5, 9 * 1048576 + 777):
            data = os.urandom(size)
            first, end = lanes(f, 'STOR /Hdd1/carriles.bin', data)
            check('carriles: %d bytes llegan iguales' % size, first.startswith('150') and end.startswith('226') and
                  open(p('Hdd1', 'carriles.bin'), 'rb').read() == data)
        for count, block in ((2, 4096), (3, 65536), (8, 1048576)):
            _, end = lanes(f, 'STOR /Hdd1/carriles.bin', data, count, block)
            check('%d carriles con bloque de %d' % (count, block), end.startswith('226') and
                  open(p('Hdd1', 'carriles.bin'), 'rb').read() == data)
        _, end = lanes(f, 'STOR /Hdd1/carriles.bin', data, order=[2, 0, 3, 1])
        check('carriles conectados en desorden', end.startswith('226') and open(p('Hdd1', 'carriles.bin'), 'rb').read() == data)
        short = os.urandom(200000)
        _, end = lanes(f, 'STOR /Hdd1/carriles.bin', short)
        check('reemplazar por uno más corto no deja sobras', open(p('Hdd1', 'carriles.bin'), 'rb').read() == short)
        with open(p('Hdd1', 'medias.bin'), 'wb') as out:
            out.write(data[:3000000])
        _, end = lanes(f, ('REST 3000000', 'STOR /Hdd1/medias.bin'), data[3000000:])
        check('seguir uno a medias con carriles', end.startswith('226') and open(p('Hdd1', 'medias.bin'), 'rb').read() == data)
        patch = os.urandom(2000000)
        _, end = lanes(f, 'SITE ESCRIBIR 1000000 /Hdd1/medias.bin', patch)
        check('parchar con carriles', end.startswith('226') and
              open(p('Hdd1', 'medias.bin'), 'rb').read() == data[:1000000] + patch + data[3000000:])
        _, end = lanes(f, 'STOR /Hdd1/cortado.bin', data, stop=5000000)
        got = open(p('Hdd1', 'cortado.bin'), 'rb').read()
        check('si se corta, lo dice y lo escrito es un principio sin huecos', end.startswith('426') and
              4900000 < len(got) < len(data) and got == data[:len(got)])
        _, end = lanes(f, 'STOR /Hdd1/repetido.bin', data[:100000], numbers=[0, 1, 1, 2])
        check('dos con el mismo número: 425', end.startswith('425'))
        for bad in ('9 32768 10', '0 32768 10', '4 5000 10', '4 32768 0', '4', 'hola'):
            try:
                f.sendcmd('SITE CARRILES ' + bad)
                check('SITE CARRILES %s rechazado' % bad, False)
            except ftplib.error_perm as e:
                check('SITE CARRILES %s rechazado' % bad, str(e).startswith('501'))
        f.sendcmd('SITE CARRILES 4 32768 1000')
        f.nlst('/')
        f.storbinary('STOR /Hdd1/normal.bin', io.BytesIO(data))
        check('después de otra transferencia, una subida normal va normal', open(p('Hdd1', 'normal.bin'), 'rb').read() == data)
        f.sendcmd('SITE CARRILES 4 32768 1000')
        f.sendcmd('SITE CARRILES 1 32768 0')
        f.storbinary('STOR /Hdd1/normal.bin', io.BytesIO(short))
        check('SITE CARRILES 1 los quita', open(p('Hdd1', 'normal.bin'), 'rb').read() == short)
        f.quit()
    finally:
        server.terminate()
        server.wait()

    # Con una red que tarda 60 ms en contestar, cuatro carriles deben ir cerca de cuatro veces más rápido.
    server = subprocess.Popen([SERVER, root, ini], env=dict(os.environ, FTP_PRUEBA_ESPERA='60'))
    try:
        wait_port(PORT)
        f = login()
        data = os.urandom(3 * 1048576)
        start = time.time()
        f.storbinary('STOR /Hdd1/uno.bin', io.BytesIO(data))
        one = time.time() - start
        start = time.time()
        lanes(f, 'STOR /Hdd1/cuatro.bin', data)
        four = time.time() - start
        print('     red lenta: un carril %.2f s, cuatro %.2f s' % (one, four))
        check('red lenta: cuatro carriles van más del triple de rápido', one > 3 * four and
              open(p('Hdd1', 'cuatro.bin'), 'rb').read() == data)
        f.quit()
    finally:
        server.terminate()
        server.wait()

    shutil.rmtree(root)
    print('%d fallas' % len(failures))
    sys.exit(1 if failures else 0)


main()
