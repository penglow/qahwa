"""Small reader/writer of wasm binaries for experiments."""
def uleb(b,i):
    r=s=0
    while True:
        x=b[i];i+=1;r|=(x&127)<<s;s+=7
        if x<128:return r,i
def sleb(b,i):
    r=s=0
    while True:
        x=b[i];i+=1;r|=(x&127)<<s;s+=7
        if x<128:
            if x&64:r-=1<<s
            return r,i
def enc(n):
    o=bytearray()
    while True:
        x=n&127;n>>=7
        if n:o.append(x|128)
        else:o.append(x);return bytes(o)
def sections(b):
    i=8;out=[]
    while i<len(b):
        k=b[i];n,i=uleb(b,i+1);out.append((k,b[i:i+n]));i+=n
    return out
def join(secs): return b"\0asm\1\0\0\0"+b"".join(bytes([k])+enc(len(d))+d for k,d in secs)
def bodies(code):
    n,i=uleb(code,0);out=[]
    for _ in range(n):
        s,i=uleb(code,i);out.append(code[i:i+s]);i+=s
    return out
def split(body):
    """-> (locals bytes, list of (op, start, end)) ; op is int, 0xFC ops are 0xFC00+n"""
    n,i=uleb(body,0)
    for _ in range(n):
        _,i=uleb(body,i);i+=1
    head=body[:i];ins=[]
    while i<len(body):
        s=i;op=body[i];i+=1
        if op in(2,3,4):
            if body[i] in (0x40,0x7f,0x7e,0x7d,0x7c,0x7b,0x70,0x6f):i+=1
            else:_,i=sleb(body,i)
        elif op in(0x0c,0x0d,0x10,0x20,0x21,0x22,0x23,0x24,0x25,0x26,0xd2,0x12,0x14,0x15,0xd5,0xd6):_,i=uleb(body,i)
        elif op==0x11:_,i=uleb(body,i);_,i=uleb(body,i)
        elif op==0x0e:
            n,i=uleb(body,i)
            for _ in range(n+1):_,i=uleb(body,i)
        elif 0x28<=op<=0x3e:_,i=uleb(body,i);_,i=uleb(body,i)
        elif op in(0x3f,0x40):i+=1
        elif op==0x41 or op==0x42:_,i=sleb(body,i)
        elif op==0x43:i+=4
        elif op==0x44:i+=8
        elif op==0x1c:
            n,i=uleb(body,i);i+=n
        elif op==0xd0:i+=1
        elif op==0xfc:
            k,i=uleb(body,i);op=0xfc00+k
            if k==8:_,i=uleb(body,i);i+=1
            elif k==9:_,i=uleb(body,i)
            elif k==10:i+=2
            elif k==11:i+=1
            elif k>=12:raise Exception(k)
        elif op in(0,1,5,0xb,0xf,0x1a,0x1b,0xd1,0xd3,0xd4) or 0x45<=op<=0xc4:pass
        else:raise Exception(hex(op))
        ins.append((op,s,i))
    return head,ins
