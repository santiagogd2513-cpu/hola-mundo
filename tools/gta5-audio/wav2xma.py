#!/usr/bin/env python3
"""Codificador XMA2 mono (propio): WAV/MP3/lo que lea ffmpeg -> flujo XMA para un AWC de Xbox 360.
Imita a los AWC del juego: 4 subtramas de 128, primer frame silencioso copiado de uno real."""
import sys,os,subprocess,tempfile,wave,math
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import numpy as np, enc
GAIN=32768.0
def load_mono(path,rate):
    with tempfile.TemporaryDirectory() as t:
        w=os.path.join(t,'a.wav')
        r=subprocess.run(['ffmpeg','-v','error','-y','-i',path,'-ac','1','-ar',str(rate),'-sample_fmt','s16',w],capture_output=True,text=True)
        if r.returncode: raise SystemExit('ffmpeg no pudo leer el audio: '+r.stderr[:200])
        f=wave.open(w); return np.frombuffer(f.readframes(f.getnframes()),dtype='<i2').astype(float)/32768
ALPHA=0.5; QMAX=60
def encode_signal(x,rate=24000,coarse=0,peak=0.95,alpha=None):
    """coarse: dB extra de paso (más = menos peso y más ruido). alpha: cuánto sigue el ruido al espectro (0 = plano)."""
    alpha=ALPHA if alpha is None else alpha
    enc.RATE=rate; enc.NB=len(enc.sfb_offsets(enc.N,rate))-1
    off=enc.sfb_offsets(enc.N,rate); NB=enc.NB
    m=np.abs(x).max()
    if m>peak: x=x*(peak/m)
    X=enc.analyze(-x)           # el signo va invertido (comprobado con el decodificador)
    while len(X)%4: X.append(np.zeros(enc.N))
    frames=[enc.frame_bits([(None,90)]*4,trim_start=512)]     # frame de arranque: 512 muestras que se descartan, como en el juego
    top=enc.SF_STEP and 45//enc.SF_STEP
    for f in range(0,len(X),4):
        blk=X[f:f+4]
        # factores de escala del frame: ruido ~ espectro^alpha (bandas flojas, paso más fino)
        e=np.array([np.sqrt(np.mean([np.mean(b[off[i]:off[i+1]]**2) for b in blk]))+1e-9 for i in range(NB)])
        r=20*np.log10(np.maximum(e/e.max(),1e-3))
        sf=[int(top+round(alpha*r[i]/enc.SF_STEP)) for i in range(NB)]
        mx_sf=max(sf); sf=[v-(mx_sf-top) for v in sf]
        mx_sf=max(sf)
        subs=[]
        for b in blk:
            bandstep=np.zeros(enc.N)
            for i in range(NB): bandstep[off[i]:off[i+1]]=-(mx_sf-sf[i])*enc.SF_STEP
            mag=np.abs(b)*GAIN/10**(bandstep/20)
            mx=mag.max()
            if mx<0.5: subs.append((None,90)); continue
            qs=int(math.ceil(20*math.log10(mx/QMAX)))+coarse
            qs=min(max(qs,59),120)
            q=np.rint(b*GAIN/10**((qs+bandstep)/20)).astype(int); q=np.clip(q,-(QMAX+30),QMAX+30)
            subs.append((q,qs))
        frames.append(enc.frame_bits(subs,sf))
    # el último frame lleva cuántas muestras de relleno sobran al final (como en el juego)
    tail=(len(frames)-1)*512-256-len(x)
    if 0<=tail<1024 and frames[-1] is not None:
        last=[(blk_q,qs) for blk_q,qs in subs]
        frames[-1]=enc.frame_bits(last,sf,trim_end=tail)
    return frames
def to_stream(path,rate=24000,coarse=0,kbps=None):
    """kbps: si se da, busca el menor 'coarse' que no pase de ese peso (el del juego ronda 56 kbps a 24 kHz)."""
    x=load_mono(path,rate)
    if kbps:
        secs=len(x)/rate; best=None
        for c in range(0,49,3):
            fr=encode_signal(x,rate,c); data=enc.pack(fr)
            if len(data)*8/secs/1000<=kbps: best=(c,fr,data); break
            best=(c,fr,data)
        coarse,fr,data=best; return data,len(fr),x
    fr=encode_signal(x,rate,coarse)
    return enc.pack(fr),len(fr),x
if __name__=='__main__':
    src=sys.argv[1]; rate=int(sys.argv[2]) if len(sys.argv)>2 else 24000; coarse=int(sys.argv[3]) if len(sys.argv)>3 else 0
    data,n,x=to_stream(src,rate,coarse)
    print('frames',n,'bytes',len(data),'duración %.2f s'%(len(x)/rate),'bitrate %.0f kbps'%(len(data)*8/(len(x)/rate)/1000))
    open('/tmp/_o.xma','wb').write(__import__('awc').xma_wav(data,n*512,rate))
    subprocess.run(['ffmpeg','-v','error','-y','-i','/tmp/_o.xma','/tmp/_o.wav'],capture_output=True)
    f=wave.open('/tmp/_o.wav'); y=np.frombuffer(f.readframes(f.getnframes()),dtype='<i2').astype(float)/32768
    best=None
    for lag in range(250,262):
        a=x[:len(x)-300]; b=y[lag:lag+len(a)]; m=min(len(a),len(b)); a=a[:m]; b=b[:m]
        g=(a*b).sum()/(a*a).sum(); e=b-g*a; snr=10*np.log10((g*a*g*a).sum()/(e*e).sum())
        if best is None or snr>best[0]: best=(snr,lag,g)
    print('al decodificar con ffmpeg: SNR %.1f dB, retardo %d, ganancia %.3f'%best)
