import sys,struct
from wasm import *
S="target/cold-code";b=open('compiler/target/qahwa.wasm','rb').read();one=struct.unpack('<%dd'%(1<<18),open(f'{S}/one.cnt','rb').read())
pid=-1;out=[]
for k,d in sections(b):
    if k==10:
        res=[]
        for body in bodies(d):
            head,ins=split(body);o=bytearray(head);want=True
            for op,s,e in ins:
                if want and op not in(5,0xb):
                    pid+=1;want=False
                    if one[pid]==0:o+=b"\0"
                o+=body[s:e]
                if op in(2,3,4,5,0xb,0xc,0xd,0xe,0xf,0):want=True
            res.append(enc(len(o))+bytes(o))
        d=enc(len(res))+b"".join(res)
    out.append((k,d))
open(S+'/skip.wasm','wb').write(join(out))
