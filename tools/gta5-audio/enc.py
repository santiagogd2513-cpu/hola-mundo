import sys,struct,math,subprocess,os
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import numpy as np, tables as T, awc, xma
N=128; FRAME=512; RATE=24000
class BW:
    def __init__(s): s.v=0; s.n=0
    def put(s,val,n):
        if n: s.v=(s.v<<n)|(val&((1<<n)-1)); s.n+=n
    def vlc(s,d,sym): c,l=d[sym]; s.put(c,l)
def band_rate(rate):
    return 48000 if rate>44100 else 44100 if rate>32000 else 32000 if rate>24000 else 24000
def sfb_offsets(block,rate=RATE):
    rate=band_rate(rate)
    off=[0]; band=1
    for x in range(len(T.crit)):
        if off[band-1]>=block: break
        o=((block*2*T.crit[x])//rate+2)&~3
        if o>off[band-1]: off.append(o); band+=1
        if o>=block: break
    off[-1]=block; return off
NB=len(sfb_offsets(N))-1
def large_val(bw,v):
    if v<(1<<8): bw.put(0,1); bw.put(v,8)
    elif v<(1<<16): bw.put(2,2); bw.put(v,16)
    elif v<(1<<24): bw.put(6,3); bw.put(v,24)
    else: bw.put(7,3); bw.put(v,31)
def rl_cost_and_write(q,start,table,bw=None):
    """Codifica con run-level los coeficientes q[start:]. Con bw=None solo cuenta los bits."""
    COEF,LOOK=(T.COEF0,T.LOOK0) if table==0 else (T.COEF1,T.LOOK1)
    class C:
        n=0
    out=bw if bw is not None else BW()
    pos=start; esc=(N-1).bit_length()          # esc_len = av_log2(N-1)+1
    for p in range(start,N):
        v=int(q[p])
        if not v: continue
        run=p-pos; lvl=abs(v)
        sym=LOOK.get((run,lvl))
        if sym is not None: out.vlc(COEF,sym)
        else:
            out.vlc(COEF,0); large_val(out,lvl)
            if run==0: out.put(0,1)
            elif run<=4: out.put(2,2); out.put(run-1,2)
            else: out.put(6,3); out.put(run-4,esc)
        out.put(1 if v>0 else 0,1); pos=p+1
    if pos<N: out.vlc(COEF,1)                     # fin de bloque
    return out.n
def put_coefs(bw,q):
    """Como el codificador del juego: vector (4 en 4) hasta el primer grupo con algún cero; el resto, run-level."""
    mag=[abs(int(x)) for x in q]; g=0; cur=0
    # la tabla se decide antes de escribir, pero depende de dónde empieza el run-level
    while g<N:
        cur=g+4
        if 0 in mag[g:g+4]: break
        g+=4
    else: cur=N
    start=cur
    t0=rl_cost_and_write(q,start,0) if start<N else 0
    t1=rl_cost_and_write(q,start,1) if start<N else 0
    table=0 if t0<=t1 else 1
    bw.put(table,1)
    for g in range(0,start,4):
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
                        if a>=100: bw.vlc(T.VEC1,100); large_val(bw,a-100)
                        else: bw.vlc(T.VEC1,a)
        for i in range(4):
            if v[i]: bw.put(1 if q[g+i]>0 else 0,1)
    if start<N: rl_cost_and_write(q,start,table,bw)
SF_STEP=2            # dB por unidad de factor de escala
def put_scale_factors(bw,sf):
    bw.put(SF_STEP-1,2)
    val=45//SF_STEP
    for b in range(NB):
        d=int(sf[b])-val; d=max(-60,min(60,d)); bw.vlc(T.SF,d); val+=d
def frame_bits(subs,sf=None,trim_start=None,trim_end=None):
    """subs: 4 x (q[128] o None, quant_step). sf: factores de escala por banda (lista NB) o None = planos."""
    if sf is None: sf=[45//SF_STEP]*NB
    bw=BW(); bw.put(0,15)
    bw.put(1,1)
    for _ in range(3): bw.put(1,1); bw.put(1,1)
    bw.put(0,8)
    if trim_start is None and trim_end is None: bw.put(0,1)
    else:
        bw.put(1,1)
        if trim_start is None: bw.put(0,1)
        else: bw.put(1,1); bw.put(trim_start,10)
        if trim_end is None: bw.put(0,1)
        else: bw.put(1,1); bw.put(trim_end,10)
    sent=False
    for k,(q,qs) in enumerate(subs):
        bw.put(0,1); bw.put(0,1)
        if q is None or not any(q): bw.put(0,1); continue
        bw.put(1,1)
        bw.put(0,1)                                # num_vec_coeffs sin transmitir (como el juego)
        step=qs-90; assert -31<=step<=30
        bw.put(step&0x3F,6)
        if not sent:
            if k>0: bw.put(1,1)                    # factores nuevos (la primera subtrama no lleva este bit)
            put_scale_factors(bw,sf); sent=True
        else: bw.put(0,1)                          # reutiliza los factores ya enviados en este frame
        put_coefs(bw,q)
    bw.put(1,1); bw.put(1,1)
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
