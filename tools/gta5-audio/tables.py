import re,os
# Las tablas de Huffman se leen en tiempo de ejecucion del codigo de ffmpeg (LGPL), que no se copia aqui:
#   apt-get source ffmpeg (ffmpeg 6.1.1) y exportar WMAPRODATA_H=.../libavcodec/wmaprodata.h
H=open(os.environ['WMAPRODATA_H']).read()
def arr(name):
    m=re.search(r'static const [\w\s\*]+\b'+name+r'\s*\[[^\]]*\](?:\[[^\]]*\])?\s*=\s*\{(.*?)\n\};',H,re.S)
    return re.sub(r'/\*.*?\*/','',m.group(1),flags=re.S)
NUM=r'-?0x[0-9a-fA-F]+|-?\d+'
def ints(name,pairs=False):
    b=arr(name)
    if pairs: return [tuple(int(x,0) for x in re.findall(NUM,g)) for g in re.findall(r'\{([^{}]*)\}',b)]
    return [int(x,0) for x in re.findall(NUM,b)]
def build(lens,syms,offset=0):
    code=0; out={}
    for i,l in enumerate(lens):
        if l>0:
            sym=(syms[i] if syms is not None else i)+offset
            out[sym]=(code>>(32-l),l)
        elif l<0: l=-l
        else: continue
        code+=1<<(32-l)
    return out
sc=ints('scale_table',True);  SF=build([b for a,b in sc],[a for a,b in sc],-60)
v4l=ints('vec4_lens'); v4s=ints('vec4_syms'); VEC4=build(v4l,v4s,-1)
v2=ints('vec2_table',True); VEC2=build([b for a,b in v2],[a for a,b in v2],-1)
v1=ints('vec1_table',True); VEC1=build([b for a,b in v1],[a for a,b in v1],0)
crit=ints('critical_freq')
if __name__=='__main__':
    print(len(SF),len(VEC4),len(VEC2),len(VEC1),len(crit))
    print('sf0',SF.get(0),'vec4 sym(-1 = escape)',VEC4.get(-1),'vec4 0x0000',VEC4.get(0),'vec1 0',VEC1.get(0))
    print(crit[:10])

# --- codificación run-level de coeficientes (como el codificador de Microsoft cuando aparecen ceros) ---
def _fl(name): 
    return [float(x) for x in re.findall(r'-?\d+\.?\d*(?:[eE][-+]?\d+)?',arr(name))]
c0l=ints('coef0_lens'); c0s=ints('coef0_syms'); COEF0=build(c0l,c0s,0)
c1=ints('coef1_table',True); COEF1=build([b for a,b in c1],[a for a,b in c1],0)
RUN0=ints('coef0_run'); LVL0=[int(round(v)) for v in _fl('coef0_level')]
RUN1=ints('coef1_run'); LVL1=[int(round(v)) for v in _fl('coef1_level')]
def _lookup(run,lvl,coefd):
    d={}
    for s in range(len(run)):
        if s>1 and s in coefd: d[(run[s],lvl[s])]=s
    return d
LOOK0=_lookup(RUN0,LVL0,COEF0); LOOK1=_lookup(RUN1,LVL1,COEF1)
