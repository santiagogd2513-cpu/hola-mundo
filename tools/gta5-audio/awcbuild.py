"""Lee y reescribe AWC de Xbox 360 (big endian) sin perder nada: si no cambias nada sale idéntico."""
import struct
class Awc:
    def __init__(s,d):
        assert d[:4]==b'TADA'
        s.d=d
        s.num,s.cnt,s.info_off=struct.unpack('>III',d[4:16]); s.flags=s.num>>16
        p=16
        s.idtable=b''
        if s.flags&1: s.idtable=d[p:p+2*s.cnt]; p+=2*s.cnt
        s.streams=[]            # [raw_info_word, id, [ (idx_en_tabla) ] ]
        for i in range(s.cnt):
            v,=struct.unpack('>I',d[p:p+4]); p+=4; s.streams.append([v,v&0x1FFFFFFF,v>>29])
        s.chunks=[]             # dicts en el orden de la tabla
        for si,st in enumerate(s.streams):
            for k in range(st[2]):
                q,=struct.unpack('>Q',d[p:p+8]); p+=8
                s.chunks.append(dict(stream=si,tag=q>>56,off=q&0xFFFFFFF,size=(q>>28)&0xFFFFFFF))
        s.tables_end=p
        order=sorted(range(len(s.chunks)),key=lambda i:s.chunks[i]['off'])
        prev=p; s.order=order; s.pad_before={}; 
        for i in order:
            c=s.chunks[i]; c['data']=d[c['off']:c['off']+c['size']]
            gap=c['off']-prev; assert gap>=0
            s.pad_before[i]=d[prev:c['off']]; prev=c['off']+c['size']
        s.tail=d[prev:]
    def get(s,stream_index,tag):
        for c in s.chunks:
            if c['stream']==stream_index and c['tag']==tag: return c
    def build(s):
        out=bytearray()
        out+=b'TADA'+struct.pack('>III',s.num,s.cnt,s.info_off)+s.idtable
        for v,_,_ in s.streams: out+=struct.pack('>I',v)
        table_pos=len(out); out+=bytes(8*len(s.chunks))
        assert len(out)==s.tables_end
        offs={}
        for i in s.order:
            out+=s.pad_before[i]; offs[i]=len(out); out+=s.chunks[i]['data']
        out+=s.tail
        for i,c in enumerate(s.chunks):
            q=(c['tag']<<56)|(len(c['data'])<<28)|offs[i]
            out[table_pos+8*i:table_pos+8*i+8]=struct.pack('>Q',q)
        return bytes(out)
if __name__=='__main__':
    import sys,glob
    for f in sorted(glob.glob('*.awc')):
        d=open(f,'rb').read(); a=Awc(d); b=a.build()
        nz=any(any(x) for x in a.pad_before.values()) or any(a.tail)
        print(f,len(d),'IDÉNTICO' if b==d else 'DISTINTO','| relleno con datos distintos de 0:',nz)
