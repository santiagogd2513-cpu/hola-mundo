import sys,struct,math,subprocess,os
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import numpy as np, tables as T, awc, xma
N=128; FRAME=512; RATE=24000
class BW:
    def __init__(s): s.v=0; s.n=0
    def put(s,val,n):
        if n: s.v=(s.v<<n)|(val&((1<<n)-1)); s.n+=n
    def vlc(s,d,sym): c,l=d[sym]; s.put(c,l)
def sfb_offsets(block,rate=RATE):
    off=[0]; band=1
    for x in range(len(T.crit)):
        if off[band-1]>=block: break
        o=((block*2*T.crit[x])//rate+2)&~3
        if o>off[band-1]: off.append(o); band+=1
        if o>=block: break
    off[-1]=block; return off
NB=len(sfb_offsets(N))-1
def put_coefs(bw,q):
    """q: 128 enteros (con signo). Todo en codificación vectorial (num_vec_coeffs = 128)."""
    mag=[abs(int(x)) for x in q]
    for g in range(0,N,4):
        v=mag[g:g+4]
        packed=(v[0]<<12)|(v[1]<<8)|(v[2]<<4)|v[3]
        if max(v)<=15 and packed in T.VEC4: bw.vlc(T.VEC4,packed)
        else:
            bw.vlc(T.VEC4,-1)
            for i in (0,2):
                p2=(v[i]<<4)|v[i+1]
                if max(v[i],v[i+1])<=15 and p2 in T.VEC2: bw.vlc(T.VEC2,p2)
                else:
                    bw.vlc(T.VEC2,-1)
                    for a in (v[i],v[i+1]):
                        assert a<99,'valor demasiado grande'
                        bw.vlc(T.VEC1,a)
        for i in range(4):
            if v[i]: bw.put(1 if q[g+i]>0 else 0,1)
def frame_bits(subs):
    """subs: 4 x (q[128] o None si silencio, quant_step). Devuelve (entero,bits) con 'more_frames'=1 al final."""
    bw=BW(); bw.put(0,15)      # longitud, se rellena luego
    bw.put(1,1)                # diseño fijo
    for _ in range(3): bw.put(1,1); bw.put(1,1)      # 3 subtramas de 128: '1' + (1 bit → desplazamiento 2)
    bw.put(0,8)                # drc
    bw.put(0,1)                # sin recorte
    for k,(q,qs) in enumerate(subs):
        bw.put(0,1); bw.put(0,1)                   # cabecera extendida, bit reservado
        if q is None or not any(q): bw.put(0,1); continue
        bw.put(1,1)                                # transmite coeficientes
        bw.put(1,1); bw.put(32,6)                  # num_vec_coeffs = 128
        step=qs-90; assert -31<=step<=30
        bw.put(step&0x3F,6)
        if k==0:
            bw.put(0,2)                            # paso de factores = 1
            for b in range(NB): bw.vlc(T.SF,0)     # todos los factores iguales
        else: bw.put(0,1)                          # reutiliza los factores
        bw.put(0,1)                                # tabla de coeficientes 0
        put_coefs(bw,q)
    bw.put(1,1)                                    # bit de relleno
    bw.put(1,1)                                    # more_frames (el empaquetador lo pone a 0 si es el último del paquete)
    L=bw.n; v=bw.v|(L<<(L-15))
    return v,L
def pack(frames):
    PB=xma.PB; pk=[];cur=[];used=0
    for f in frames:
        if used+f[1]>PB: pk.append(cur);cur=[];used=0
        cur.append(f);used+=f[1]
    if cur: pk.append(cur)
    out=bytearray()
    for fr in pk:
        acc=0;nb=0
        for i,(b,L) in enumerate(fr):
            if i==len(fr)-1: b&=~1
            acc=(acc<<L)|b; nb+=L
        pad=PB-nb; acc=(acc<<pad)|((1<<pad)-1)
        out+=struct.pack('>I',(len(fr)<<26)|(1<<8))+acc.to_bytes(PB//8,'big')
    return bytes(out)
def mdct(x):  # x: 2N muestras ya con ventana
    n=np.arange(2*N); k=np.arange(N)
    return (np.cos(np.pi/N*(n[None,:]+0.5+N/2)*(k[:,None]+0.5))@x)
WIN=np.sin(np.pi*(np.arange(2*N)+0.5)/(2*N))
def analyze(x):
    pad=np.concatenate([np.zeros(N),x,np.zeros(3*N)])
    nb=(len(x)+N-1)//N+2
    return [mdct(pad[b*N:b*N+2*N]*WIN) for b in range(nb)]
def first_frame():
    """Primer frame (silencio) copiado de un audio real del juego: 168 bits."""
    return (0x151fc038000028174731719dbe42fdacc710c01ff,168)
def encode(x,qstep,gain,delay_blocks=0):
    X=analyze(x); frames=[first_frame()]
    X=[np.zeros(N)]*delay_blocks+X
    while len(X)%4: X.append(np.zeros(N))
    u=10**(qstep/20)
    for f in range(0,len(X),4):
        subs=[]
        for b in X[f:f+4]:
            q=np.rint(b*gain/u).astype(int); q=np.clip(q,-98,98); subs.append((q,qstep))
        frames.append(frame_bits(subs))
    return frames
def decode(frames,n_out):
    data=pack(frames)
    open('/tmp/_e.xma','wb').write(awc.xma_wav(data,len(frames)*FRAME,RATE))
    subprocess.run(['ffmpeg','-v','error','-y','-i','/tmp/_e.xma','/tmp/_e.wav'],capture_output=True)
    import wave; w=wave.open('/tmp/_e.wav'); y=np.frombuffer(w.readframes(w.getnframes()),dtype='<i2').astype(float)/32768
    return y,len(data)
if __name__=='__main__':
    rng=np.random.default_rng(1)
    t=np.arange(24000)/RATE
    x=0.3*np.sin(2*np.pi*440*t)+0.1*np.sin(2*np.pi*3000*t)
    qstep=80
    frames=encode(x,qstep,gain=1.0)
    y,nbytes=decode(frames,len(x))
    print('NB bandas',NB,'frames',len(frames),'bytes',nbytes,'muestras decodificadas',len(y),'rms in',np.sqrt((x**2).mean()),'rms out',np.sqrt((y**2).mean()))
    # alineación por correlación cruzada
    c=np.correlate(y[:20000],x[:20000],'full'); lag=c.argmax()-(len(x[:20000])-1); print('retardo (muestras)',lag,'corr',c.max()/np.sqrt((x[:20000]**2).sum()*(y[:20000]**2).sum()))
