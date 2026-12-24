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

    for name, env, limit in [('con memoria', {}, 3),
                             ('con memoria solo para la mitad', {'FTP_MEMORIA_TOTAL': str(30 * 61440 + 200000)}, None),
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
    shutil.rmtree(root)
    print('%d fallas' % len(failures))
    sys.exit(1 if failures else 0)


main()
