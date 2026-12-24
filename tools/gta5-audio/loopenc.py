"""Codifica un bucle exacto: lo que sale (después de recortes) es justo y[0:L], y el final empalma con el principio.
Se arma desde wav2xma.encode_signal: sin frame de silencio; el primer frame lleva audio real (el final del bucle)
y se recorta entero; el último frame recorta lo que sobra."""
import sys,inspect
import os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import numpy as np, wav2xma, enc
src=inspect.getsource(wav2xma.encode_signal)
src=src.replace('def encode_signal(x,rate=24000,coarse=0,peak=0.95,alpha=None):','def _enc(x,rate,T,coarse=0,peak=0.95,alpha=None):')
a="frames=[enc.frame_bits([(None,90)]*4,trim_start=512)]"; assert a in src; src=src.replace(a,"frames=[]")
a="frames.append(enc.frame_bits(subs,sf))"; assert a in src; src=src.replace(a,"frames.append(enc.frame_bits(subs,sf,trim_start=None if frames else 512))")
i=src.index("    # el último frame"); j=src.index("    return frames")
src=src[:i]+"    frames[-1]=enc.frame_bits(subs,sf,trim_end=T)\n"+src[j:]
ns=dict(wav2xma.__dict__); exec(src,ns); _enc=ns['_enc']
def encode_loop(y,rate,coarse=0):
    L=len(y); assert L%128==0
    inp=np.concatenate([y[L-256:],y,y[:256]])          # 256 antes (se recorta) y un poco después para que el final reconstruya bien
    nb=(len(inp)+enc.N-1)//enc.N+2; nb+=(-nb)%4; N=nb//4*512
    T=N-384-L
    assert 0<=T<1024,T
    return _enc(inp,rate,T,coarse),N
