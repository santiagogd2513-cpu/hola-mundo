"""Paquetes XMA2 de 2048 bytes: cabecera de 32 bits (frames:6, desplazamiento:15, meta:3, skip:8).
El desplazamiento se cuenta desde el final de la cabecera. Los frames son contiguos si se quitan las cabeceras."""
import struct
PK=2048; PB=PK*8-32      # bits de datos por paquete
def header(p):
    h,=struct.unpack('>I',p[:4]); return (h>>26)&0x3F,(h>>11)&0x7FFF,(h>>8)&7,h&0xFF
def payload_bits(data):
    """Todos los bits de datos (sin cabeceras) como entero grande y su longitud."""
    n=len(data)//PK; v=0
    for k in range(n):
        chunk=int.from_bytes(data[k*PK+4:(k+1)*PK],'big'); v=(v<<(PB))|chunk
    return v,n*PB
def walk(data):
    n=len(data)//PK; v,tot=payload_bits(data)
    def get(pos,w): return (v>>(tot-pos-w))&((1<<w)-1)
    starts=[]; errs=[]
    hs=[header(data[k*PK:(k+1)*PK]) for k in range(n)]
    for k,(fc,off,meta,skip) in enumerate(hs):
        pos=k*PB+off; cnt=0
        end=(k+1)*PB
        while cnt<fc:
            if pos+15>tot: errs.append((k,'se sale del stream')); break
            L=get(pos,15)
            if L==0: errs.append((k,'longitud 0')); break
            starts.append((pos,L)); cnt+=1; pos+=L
        # el siguiente paquete debe empezar donde termina el último frame de éste (si no hay hueco)
        if k+1<n:
            nxt=hs[k+1]
            exp=pos-(k+1)*PB if pos>=end else None
            if exp is not None and nxt[1]!=exp and nxt[0]>0 and fc>0:
                errs.append((k,f'el paquete siguiente empieza en {nxt[1]} y yo esperaba {exp}'))
    return starts,errs,hs
if __name__=='__main__':
    import sys; sys.path.insert(0,'.')
    import awc,glob
    bad=0;tot=0;nfr=0
    for f in sorted(glob.glob('[a-mo-z]*.awc')+['nikki_mp.awc']):
        d=open(f,'rb').read(); fl,multi,streams=awc.parse(d)
        for sid,_,ch in streams:
            if awc.TAG_DATA not in ch: continue
            o,s=ch[awc.TAG_DATA]; st,errs,hs=walk(d[o:o+s]); tot+=1; nfr+=len(st)
            if errs: bad+=1; print(f,sid,errs[:2])
    print('streams revisados',tot,'frames',nfr,'con errores',bad)

def frames_of(data):
    """Lista de frames (entero, longitud en bits) de un stream XMA2."""
    st,errs,hs=walk(data); assert not errs,errs
    v,tot=payload_bits(data)
    return [((v>>(tot-p-L))&((1<<L)-1),L) for p,L in st]
def pack(frames,min_packets=0):
    """Mete frames enteros en paquetes de 2048 bytes (sin cruzar paquetes, relleno de unos)."""
    pk=[];cur=[];used=0
    for f in frames:
        if used+f[1]>PB: pk.append(cur);cur=[];used=0
        cur.append(f);used+=f[1]
    if cur: pk.append(cur)
    while len(pk)<min_packets: pk.append([])
    out=bytearray()
    for fr in pk:
        acc=0;nb=0
        for b,L in fr: acc=(acc<<L)|b; nb+=L
        pad=PB-nb; acc=(acc<<pad)|((1<<pad)-1)
        out+=struct.pack('>I',(len(fr)<<26)|(1<<8))+acc.to_bytes(PB//8,'big')
    return bytes(out)
