import sys
from wasm import *
b=open(sys.argv[1],'rb').read();secs=sections(b);out=[];pid=0;total=0
for k,d in secs:
    if k==5: d=enc(2)+d[1:]+b"\0"+enc(16)      # second memory of 1 MB
    if k==7:
        n,i=uleb(d,0);d=enc(n+1)+d[i:]+enc(3)+b"cov\x02\x01"
    if k==10:
        res=[]
        for body in bodies(d):
            head,ins=split(body);o=bytearray(head);want=True
            for op,s,e in ins:
                if want and op not in(5,0xb):
                    o+=b"\x41\0\x41\0\x28\x42\1"+enc(4*pid)+b"\x41\1\x6a\x36\x42\1"+enc(4*pid);want=False
                    pid+=1
                o+=body[s:e]
                if op in(2,3,4,5,0xb,0xc,0xd,0xe,0xf,0): want=True
            res.append(enc(len(o))+bytes(o))
        d=enc(len(res))+b"".join(res)
    out.append((k,d))
open(sys.argv[2],'wb').write(join(out));print("probes",pid)
