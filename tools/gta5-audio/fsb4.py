"""Lector de FSB4 de Xbox 360 (FMOD): saca cada muestra XMA a WAV con ffmpeg."""
import struct,sys,os,subprocess,wave
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import awc
def parse(d):
    assert d[:4]==b'FSB4','No es un FSB4'
    n,sh,ds,ver,mode=struct.unpack('<5I',d[4:24]); p=0x30; off=0x30+sh; out=[]
    for i in range(n):
        size,=struct.unpack('<H',d[p:p+2]); name=d[p+2:p+32].split(b'\0')[0].decode('latin1')
        ls,lc,l0,l1,md,fr=struct.unpack('<6I',d[p+32:p+56]); ch,=struct.unpack('<H',d[p+62:p+64])
        out.append(dict(name=name,samples=ls,bytes=lc,loop=(l0,l1),mode=md,rate=fr,channels=ch,off=off,data=d[off:off+lc]))
        off+=(lc+31)&~31; p+=size
    return out
def export(path,outdir):
    os.makedirs(outdir,exist_ok=True); d=open(path,'rb').read()
    for s in parse(d):
        if s['mode']&0x01000000 and s['channels']==1:
            open('/tmp/_f.xma','wb').write(awc.xma_wav(s['data'],s['samples'],s['rate']))
            o=f"{outdir}/{s['name']}.wav"
            r=subprocess.run(['ffmpeg','-v','error','-y','-i','/tmp/_f.xma',o],capture_output=True,text=True)
            w=wave.open(o) if r.returncode==0 else None
            print(f"{s['name']:24s} {s['rate']} Hz, {s['samples']} muestras ({s['samples']/s['rate']:.2f} s), bucle {s['loop']} -> {'%.2f s'%(w.getnframes()/w.getframerate()) if w else 'ERROR '+r.stderr[:100]}")
        else: print(s['name'],'formato no admitido todavía: modo %08x, %d canales'%(s['mode'],s['channels']))
if __name__=='__main__': export(sys.argv[1],sys.argv[2])
