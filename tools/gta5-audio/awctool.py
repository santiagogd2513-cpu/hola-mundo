#!/usr/bin/env python3
"""Herramienta de audio para AWC de Xbox 360 (solo reusa XMA que ya existe: no codifica nada nuevo).
  lista  archivo.awc
  cortar archivo.awc salida.awc ID inicio_seg fin_seg
  repetir archivo.awc salida.awc ID veces
  copiar-de origen.awc ID_origen destino.awc ID_destino salida.awc   (pone el audio de uno en el otro)
  poner  archivo.awc salida.awc ID audio.wav [frecuencia=24000] [grosor=0 | kbps=56k]   (codifica TU audio a XMA y lo pone en ese ID)
Cada operación recorta o une frames de XMA enteros y actualiza el nº de muestras (frames*512).
Límite: los frames de XMA dependen del anterior, así que el inicio del corte se ajusta a un punto que ffmpeg decodifique entero.
Cortar el final, unir audios completos, repetir y copiar audios enteros no tiene ese problema."""
import sys,struct,os
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import awc,awcbuild,xma
FR=512
def load(p): return awcbuild.Awc(open(p,'rb').read())
def stream(a,sid):
    for i,st in enumerate(a.streams):
        if st[1]==sid and a.get(i,awc.TAG_DATA): return i
    raise SystemExit(f'No hay ningún audio con ID {sid}')
def info(a,i):
    f=a.get(i,awc.TAG_FMT)['data']; smp,_m,rate=struct.unpack('>IiH',f[:10]); return smp,rate
def decodes_ok(frames,rate):
    """Prueba con ffmpeg que el trozo se decodifica entero (los frames dependen del anterior: no vale cortar en cualquier sitio)."""
    import subprocess,tempfile,wave
    with tempfile.TemporaryDirectory() as t:
        x=os.path.join(t,'a.xma'); w=os.path.join(t,'a.wav')
        open(x,'wb').write(awc.xma_wav(xma.pack(frames),len(frames)*FR,rate))
        subprocess.run(['ffmpeg','-v','error','-y','-i',x,w],capture_output=True)
        try: n=wave.open(w).getnframes()//FR
        except Exception: return False
        return n>=len(frames)-2
def safe_start(frames,start,end,rate,span=60):
    if start==0: return 0
    for k in range(start,min(end-2,start+span)):
        if decodes_ok(frames[k:end],rate): return k
    return None
def put(a,i,frames):
    d=a.get(i,awc.TAG_DATA); f=a.get(i,awc.TAG_FMT)
    npk=max(1,len(xma.pack(frames))//xma.PK)
    d['data']=xma.pack(frames)
    fm=bytearray(f['data']); fm[0:4]=struct.pack('>I',len(frames)*FR); f['data']=bytes(fm)
def save(a,out): open(out,'wb').write(a.build()); print('Guardado',out,os.path.getsize(out),'bytes')
def main(v):
    if len(v)<2: print(__doc__); return
    c=v[0]
    if c=='lista':
        a=load(v[1])
        for i,st in enumerate(a.streams):
            if not a.get(i,awc.TAG_DATA): continue
            smp,rate=info(a,i); n=len(a.get(i,awc.TAG_DATA)['data'])//xma.PK
            print(f'ID {st[1]:>10}  {smp/rate:6.2f} s  {rate} Hz  {smp} muestras  {n} paquetes')
    elif c=='cortar':
        a=load(v[1]); i=stream(a,int(v[3])); smp,rate=info(a,i)
        fr=xma.frames_of(a.get(i,awc.TAG_DATA)['data']); per=FR/rate
        s=int(float(v[4])/per); e=min(len(fr),int(float(v[5])/per)+1)
        if not 0<=s<e: raise SystemExit('Rango fuera del audio')
        k=safe_start(fr,s,e,rate)
        if k is None: raise SystemExit('No hay un punto de corte limpio cerca de ese inicio; prueba con otro tiempo (o con 0 para cortar solo el final)')
        if k!=s: print(f'El inicio se movió de {s*per:.2f} s a {k*per:.2f} s para que el corte decodifique bien')
        put(a,i,fr[k:e]); save(a,v[2])
    elif c=='repetir':
        a=load(v[1]); i=stream(a,int(v[3])); n=int(v[4])
        fr=xma.frames_of(a.get(i,awc.TAG_DATA)['data']); put(a,i,fr*n); save(a,v[2])
    elif c=='copiar-de':
        o=load(v[1]); oi=stream(o,int(v[2])); a=load(v[3]); i=stream(a,int(v[4]))
        so,ro=info(o,oi); sa,ra=info(a,i)
        if ro!=ra: print(f'AVISO: la frecuencia cambia de {ra} Hz a {ro} Hz; se actualiza en el audio de destino')
        fr=xma.frames_of(o.get(oi,awc.TAG_DATA)['data']); put(a,i,fr)
        f=a.get(i,awc.TAG_FMT); fm=bytearray(f['data']); fm[8:10]=struct.pack('>H',ro); f['data']=bytes(fm)
        save(a,v[5])
    elif c=='poner':
        import wav2xma
        a=load(v[1]); i=stream(a,int(v[3])); rate=int(v[5]) if len(v)>5 else 24000; arg=v[6] if len(v)>6 else '0'
        kb=int(arg[:-1]) if arg.endswith('k') else None
        data,n,x=wav2xma.to_stream(v[4],rate,0 if kb else int(arg),kb)
        d=a.get(i,awc.TAG_DATA); d['data']=data
        f=a.get(i,awc.TAG_FMT); fm=bytearray(f['data']); fm[0:4]=struct.pack('>I',n*FR); fm[8:10]=struct.pack('>H',rate); f['data']=bytes(fm)
        st,errs,_=xma.walk(data); assert not errs,errs
        print(f'Codificado: {n} frames, {len(data)} bytes, {len(data)*8/(len(x)/rate)/1000:.0f} kbps')
        save(a,v[2])
    else: print(__doc__)
if __name__=='__main__': main(sys.argv[1:])
