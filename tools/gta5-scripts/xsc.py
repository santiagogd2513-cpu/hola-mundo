import struct, os
be=lambda b,o:struct.unpack('>I',b[o:o+4])[0]
def load(path):
    d=open(path,'rb').read()
    if d[:4]==b'RSC7': d=d[16:]
    return d
def ptr(p):  # dirección virtual de sistema -> desplazamiento
    return p & 0x0FFFFFFF if (p>>28)==5 else None
class Script: pass
def parse(path):
    d=load(path); s=Script(); s.data=d; s.path=path
    s.hash=be(d,0x0C); s.code_len=be(d,0x10); s.args=be(d,0x14); s.statics=be(d,0x18); s.globals=be(d,0x1C); s.nnat=be(d,0x20)
    s.statics_ptr=ptr(be(d,0x24)); s.natives_ptr=ptr(be(d,0x2C)); s.codeblocks_ptr=ptr(be(d,0x08))
    s.name_hash=be(d,0x38)
    npages=(s.code_len+0x3FFF)//0x4000
    s.pages=[ptr(be(d,s.codeblocks_ptr+4*i)) for i in range(npages)]
    code=bytearray()
    for i,p in enumerate(s.pages):
        n=min(0x4000,s.code_len-i*0x4000); code+=d[p:p+n]
    s.code=bytes(code)
    s.natives=[be(d,s.natives_ptr+4*i) for i in range(s.nnat)] if s.natives_ptr is not None else []
    return s
if __name__=='__main__':
    import sys
    s=parse(sys.argv[1])
    print('hash %08x code_len %d args %d statics %d globals %d natives %d'%(s.hash,s.code_len,s.args,s.statics,s.globals,s.nnat))
    print('páginas de código:',[hex(p) for p in s.pages])
    print('nativos (hash):',[hex(h) for h in s.natives][:30])
    print('primeros bytes de código:',s.code[:40].hex())
