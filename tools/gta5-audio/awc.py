import struct,sys,subprocess,os
def joaat(s):
    h=0
    for c in s.lower().encode():
        h=(h+c)&0xFFFFFFFF; h=(h+(h<<10))&0xFFFFFFFF; h^=(h>>6)
    h=(h+(h<<3))&0xFFFFFFFF; h^=(h>>11); return (h+(h<<15))&0xFFFFFFFF
TAG_FMT=joaat('format')&0xFF; TAG_DATA=joaat('data')&0xFF
def parse(d):
    assert d[:4]==b'TADA','solo AWC de Xbox 360 (big endian)'
    num,cnt,off=struct.unpack('>III',d[4:16]); flags=num>>16
    assert flags>>8==0xFF and (flags&0xF8)==0, hex(flags)
    multi=bool(flags&4)
    p=16+(2*cnt if flags&1 else 0)
    streams=[]
    for i in range(cnt):
        v,=struct.unpack('>I',d[p:p+4]); p+=4; streams.append([v&0x1FFFFFFF,v>>29,{}])
    for s in streams:
        for k in range(s[1]):
            q,=struct.unpack('>Q',d[p:p+8]); p+=8
            s[2][q>>56]=((q&0xFFFFFFF),((q>>28)&0xFFFFFFF))
    return flags,multi,streams
def xma_wav(data,samples,rate,ch=1):
    blocks=len(data)//2048
    ex=struct.pack('<HIIIIIIIBBH',1,4 if ch==1 else 3,samples,2048,0,samples,0,0,0,4,blocks)
    ex=struct.pack('<HIIIIIIIBBH',1,1,samples,2048,0,samples,0,0,0,4,blocks)  # NumStreams=1, mask mono
    fmt=struct.pack('<HHIIHHH',0x166,ch,rate,rate*2,ch*2,16,len(ex))+ex
    body=b'WAVE'+b'fmt '+struct.pack('<I',len(fmt))+fmt+b'data'+struct.pack('<I',len(data))+data
    return b'RIFF'+struct.pack('<I',len(body))+body
def export(path,outdir):
    d=open(path,'rb').read(); flags,multi,streams=parse(d)
    if multi: print('  multicanal: pendiente'); return 0
    n=0
    for sid,_,ch in streams:
        if TAG_FMT not in ch or TAG_DATA not in ch: continue
        fo,fs=ch[TAG_FMT]; do,ds=ch[TAG_DATA]
        samples,_m1,rate=struct.unpack('>IiH',d[fo:fo+10])
        xma=xma_wav(d[do:do+ds],samples,rate)
        tmp=f'{outdir}/_t.xma'; open(tmp,'wb').write(xma)
        out=f'{outdir}/{os.path.basename(path)}.{sid}.wav'
        r=subprocess.run(['ffmpeg','-v','error','-y','-i',tmp,out],capture_output=True,text=True)
        print(' ',sid,samples,rate,'->',('OK' if r.returncode==0 and os.path.exists(out) else 'ERR '+r.stderr[:200]))
        n+=1
    return n
if __name__=='__main__':
    os.makedirs(sys.argv[2],exist_ok=True); print(sys.argv[1],export(sys.argv[1],sys.argv[2]))
