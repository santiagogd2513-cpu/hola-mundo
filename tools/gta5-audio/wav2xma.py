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
def encode_signal(x,rate=24000,coarse=0,peak=0.95):
    """coarse: dB extra de paso (más = menos peso del archivo y más ruido). Devuelve lista de frames."""
    enc.RATE=rate; enc.NB=len(enc.sfb_offsets(enc.N,rate))-1
    m=np.abs(x).max()
    if m>peak: x=x*(peak/m)
    X=enc.analyze(-x)           # el signo va invertido (comprobado con el decodificador)
    # (el decodificador retrasa la salida 256 muestras; se deja tal cual)
    while len(X)%4: X.append(np.zeros(enc.N))
    frames=[enc.first_frame()]
    for f in range(0,len(X),4):
        subs=[]
        for b in X[f:f+4]:
            mx=np.abs(b).max()*GAIN
            if mx<0.5: subs.append((None,90)); continue
            qs=int(math.ceil(20*math.log10(mx/96)))+coarse
            qs=min(max(qs,60),120)
            if qs-90<-31: qs=59
            if qs-90>30: qs=120
            q=np.rint(b*GAIN/10**(qs/20)).astype(int); q=np.clip(q,-98,98)
            subs.append((q,qs))
        frames.append(enc.frame_bits(subs))
    return frames
def to_stream(path,rate=24000,coarse=0):
    x=load_mono(path,rate); fr=encode_signal(x,rate,coarse)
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
