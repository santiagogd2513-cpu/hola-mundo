import os,sys; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import tables as T, awc, xma
INV=lambda d:{(c,l):s for s,(c,l) in d.items()}
ISF,IV4,IV2,IV1=INV(T.SF),INV(T.VEC4),INV(T.VEC2),INV(T.VEC1)
class R:
    def __init__(s,b,L): s.s=format(b,'0%db'%L); s.p=0
    def bits(s,n): v=int(s.s[s.p:s.p+n],2) if n else 0; s.p+=n; return v
    def vlc(s,inv):
        c=0
        for l in range(1,24):
            c=(c<<1)|int(s.s[s.p+l-1]); 
            if (c,l) in inv: s.p+=l; return inv[(c,l)]
        raise ValueError('vlc')
def hdr(b,L,verbose=True):
    r=R(b,L); out={}
    out['len']=r.bits(15)
    out['fixed']=r.bits(1); subs=[];off=0
    while off<512:
        if off==384: n=128
        else:
            if r.bits(1): n=512>>(1+r.bits(1))
            else: n=512
        subs.append(n); off+=n
    out['subs']=subs
    out['drc']=r.bits(8); out['trimflag']=r.bits(1)
    # primer subframe
    out['ext']=r.bits(1); out['res']=r.bits(1); out['tx']=r.bits(1)
    out['numvec_flag']=r.bits(1)
    if out['numvec_flag']: out['numvec']=r.bits(8 if subs[0]==512 else 6 if subs[0]==256 else 5)<<2
    out['step']=r.bits(6); out['step']-= 64 if out['step']>=32 else 0
    return out,r
if __name__=='__main__':
    d=open('../awc/lamar.awc','rb').read(); fl,m,streams=awc.parse(d)
    sid,_,ch=streams[0]; o,s=ch[awc.TAG_DATA]; fr=xma.frames_of(d[o:o+s])
    for k in (0,1,2,3,50,100):
        b,L=fr[k]; h,r=hdr(b,L); print(k,L,h)
