import struct
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
def aes(key,mode,data,dec=True):
    c=Cipher(algorithms.AES(key),mode); o=c.decryptor() if dec else c.encryptor(); return o.update(data)+o.finalize()
RETAIL=bytes.fromhex('20B185A59D28FDC340583FBB0896164E')
def load(path):
    d=open(path,'rb').read()
    g=lambda o:struct.unpack('>I',d[o:o+4])[0]
    pe=g(8); so=g(16)
    fk=d[so+0x150:so+0x160]
    for name,k in [('retail',RETAIL),('devkit',bytes(16))]:
        key=aes(k,modes.ECB(),fk)
        p=aes(key,modes.CBC(bytes(16)),d[pe:pe+16])
        if p[:2]==b'MZ' or True: yield name,key,p,d,pe
