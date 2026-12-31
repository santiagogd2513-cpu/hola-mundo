import sys,os,subprocess,wave,tempfile
import os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import numpy as np, enc, wav2xma, xma, awc
def roundtrip(x,rate,coarse,label):
    fr=wav2xma.encode_signal(x,rate,coarse); data=enc.pack(fr)
    st,errs,hs=xma.walk(data); assert not errs,errs
    assert xma.pack(xma.frames_of(data))==data,'no reempaqueta igual'
    with tempfile.TemporaryDirectory() as t:
        open(t+'/a.xma','wb').write(awc.xma_wav(data,len(fr)*512,rate))
        r=subprocess.run(['ffmpeg','-v','warning','-y','-i',t+'/a.xma',t+'/a.wav'],capture_output=True,text=True)
        w=wave.open(t+'/a.wav'); y=np.frombuffer(w.readframes(w.getnframes()),dtype='<i2').astype(float)/32768
    warn=[l for l in r.stderr.splitlines() if 'Estimating' not in l]
    xs=x*(0.95/max(1e-9,np.abs(x).max())) if np.abs(x).max()>0.95 else x
    n=len(xs)-300
    a=xs[:n]; b=y[256:256+n]; m=min(len(a),len(b)); a=a[:m]; b=b[:m]
    if (a*a).sum()<1e-12: snr=float('nan')
    else:
        g=(a*b).sum()/(a*a).sum(); e=b-g*a; snr=10*np.log10(max((g*a*g*a).sum(),1e-30)/max((e*e).sum(),1e-30))
    print(f'{label:34s} {rate:5d} Hz coarse {coarse:2d}: {len(fr):4d} frames {len(data):7d} B SNR {snr:6.1f} dB decodificados {len(y)//512:4d}/{len(fr)} avisos {len(warn)}')
    return warn
rng=np.random.default_rng(7)
for rate in (24000,32000,44100,48000):
    t=np.arange(rate*2)/rate
    roundtrip(0.5*np.sin(2*np.pi*440*t),rate,0,'seno 440 Hz')
roundtrip(np.zeros(24000),24000,0,'silencio')
roundtrip(rng.standard_normal(48000)*0.3,24000,0,'ruido blanco fuerte')
roundtrip(np.clip(rng.standard_normal(24000)*2,-1,1),24000,0,'ruido saturado')
t=np.arange(24000)/24000; roundtrip(np.where((t*5)%1<0.5,0.9,-0.9),24000,0,'onda cuadrada plena')
roundtrip(np.concatenate([np.zeros(12000),0.4*np.sin(2*np.pi*1000*np.arange(12000)/24000)]),24000,0,'silencio + tono')
roundtrip(np.array([0.7]*5000+[0]*100),24000,0,'continua (DC)')
import wave as W
f=W.open(os.environ.get('VOZ_PRUEBA','voz.wav')); v=np.frombuffer(f.readframes(f.getnframes()),dtype='<i2').astype(float)/32768
for c in (0,12,24): roundtrip(v,24000,c,'voz del juego')
big=np.concatenate([v]*12); roundtrip(big,24000,18,'voz larga (10 s)')
