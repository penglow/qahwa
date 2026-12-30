"""How many bytes are in functions that are cold as a whole: functions.py MODULE COUNTS (from tools/count.mjs)."""
import sys,struct,os
sys.path.insert(0,os.path.dirname(__file__))
import wasm
R={0,2,3,4,5,0xb,0xc,0xd,0xe,0xf}
def go(m,c):
    b=open(m,'rb').read();cb=open(c,'rb').read()
    n,p=struct.unpack('<II',cb[:8]);s=struct.unpack(f'<{n}d',cb[8:])
    k=0;tot=0;F=[]
    for body in wasm.bodies(dict(wasm.sections(b))[10]):
        r=wasm.split(body);ins=r[1];want=True;cur=None;bl=[]
        for op,a,e in ins:
            if want and op not in(5,0xb): cur=s[k]/p;k+=1;want=False
            bl.append((op,e-a,cur if op not in(5,0xb) else None))
            if op in R:want=True
        F.append((len(body),bl))
    assert k==n,(k,n)
    for lim in(0.5,1,2,5,10,20):
        whole=sum(l for l,x in F if all(c is None or c<=lim for _,_,c in x)); nf=sum(all(c is None or c<=lim for _,_,c in x) for l,x in F)
        cold=sum(z for l,x in F for _,z,c in x if c is not None and c<=lim)
        print(f"limit {lim}: functions {len(F)} total {sum(l for l,_ in F)}; wholly cold {nf} functions {whole} bytes; cold blocks anywhere {cold}")
    return F
F=go(sys.argv[1],sys.argv[2])
# cold bytes left in hot functions, limit 5
left=sorted(((sum(z for _,z,c in x if c is not None and c<=5),i,l) for i,(l,x) in enumerate(F) if not all(c is None or c<=5 for _,_,c in x)),reverse=True)
print(sum(a for a,_,_ in left),left[:15])
