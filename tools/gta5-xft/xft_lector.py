"""Lector de fragmentos (.xft) de GTA V Xbox 360. Uso privado: estudiar el formato."""
import struct, sys
def seg(flag, base=8192):
    f=flag; b=base<<(f&0xF)
    sz=(((f>>17)&0x7F)+(((f>>11)&0x3F)<<1)+(((f>>7)&0xF)<<2)+(((f>>5)&3)<<3)+(((f>>4)&1)<<4))*b
    for i in range(4):
        if (f>>(24+i))&1: sz+=b>>(1+i)
    return sz
def half(h):
    return struct.unpack('>e', struct.pack('>H', h))[0]
class Res:
    def __init__(s, path):
        d=open(path,'rb').read(); s.raw=d
        s.ver,s.sf,s.gf=struct.unpack('>III',d[4:16])
        ss,gs=seg(s.sf),seg(s.gf); s.sys=d[16:16+ss]; s.gfx=d[16+ss:16+ss+gs]
    def u32(s,o): return struct.unpack_from('>I',s.sys,o)[0]
    def u16(s,o): return struct.unpack_from('>H',s.sys,o)[0]
    def u8(s,o): return s.sys[o]
    def f32(s,o): return struct.unpack_from('>f',s.sys,o)[0]
    def ptr(s,o):
        v=s.u32(o); return v&0x0FFFFFFF if (v>>28)==5 else None
    def gptr(s,o):
        v=s.u32(o); return v&0x0FFFFFFF if (v>>28)==6 else None
    def cstr(s,o):
        e=s.sys.index(b'\0',o); return s.sys[o:e].decode('latin1')
    def dump(s,o,n,label=''):
        print('--',label,hex(o))
        for i in range(0,n,16):
            print(f'{o+i:05x}: '+' '.join(f'{s.u32(o+i+j):08x}' for j in range(0,16,4) if o+i+j+4<=len(s.sys)))
TS={1:4,2:4,4:4,8:4,9:4,10:4,3:8,5:8,6:12,7:16}
def geometry(r,g):
    vb=r.ptr(g+0x0C); ib=r.ptr(g+0x1C)
    stride=r.u16(vb+4); data=r.gptr(vb+8); vcount=r.u32(vb+0xC); decl=r.ptr(vb+0x18)
    icount=r.u32(ib+4); idata=r.gptr(ib+8)
    flags=r.u32(decl); types=(r.u32(decl+8)<<32)|r.u32(decl+12)
    offs={}; off=0
    for c in range(16):
        if (flags>>c)&1:
            t=(types>>(4*c))&0xF; offs[c]=(off,t); off+=TS.get(t,4)
    pos=[]
    po,pt=offs[0]
    for v in range(vcount):
        b=data+v*stride+po
        if pt==6: pos.append(struct.unpack_from('>3f',r.gfx,b))
        else: pos.append(tuple(half(x) for x in struct.unpack_from('>3H',r.gfx,b)))
    idx=list(struct.unpack_from(f'>{icount}H',r.gfx,idata))
    return dict(stride=stride,vcount=vcount,icount=icount,flags=flags,types=types,offs=offs,pos=pos,idx=idx,vb=vb,ib=ib,decl=decl)
def drawable(r,d):
    lods=[]
    for off in (0x40,0x44,0x48,0x4C):
        l=r.ptr(d+off)
        if l is None: lods.append([]); continue
        arr=r.ptr(l); cnt=r.u16(l+4); models=[]
        for i in range(cnt):
            m=r.ptr(arr+4*i); ga=r.ptr(m+4); gc=r.u16(m+8); mp=r.ptr(m+0x10)
            geos=[]
            for j in range(gc):
                g=r.ptr(ga+4*j); gg=geometry(r,g); gg['shader']=r.u16(mp+2*j) if mp is not None else j; geos.append(gg)
            models.append(dict(addr=m,geos=geos,raw=r.sys[m:m+0x30]))
        lods.append(models)
    return lods
def skeleton(r,s):
    b=r.ptr(s+0x14); n=r.u16(s+0x3a)
    bones=[]
    for k in range(n):
        o=b+0x40*k
        q=struct.unpack_from('>4f',r.sys,o); t=struct.unpack_from('>3f',r.sys,o+16)
        sib,par,name,fl,idx,tag,idx2=struct.unpack_from('>hhIHHHH',r.sys,o+0x30)
        bones.append(dict(i=idx,name=r.cstr(name&0xFFFFFFF),parent=par,sib=sib,flags=fl,tag=tag,q=q,t=t))
    return bones
