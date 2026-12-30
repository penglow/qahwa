import sys,struct
from wasm import *
S="target/cold-code";b=open('compiler/target/qahwa.wasm','rb').read();code=[d for k,d in sections(b) if k==10][0]
rd=lambda n:struct.unpack('<%dd'%(1<<18),open(f'{S}/{n}.cnt','rb').read())
one,cor=rd('one'),rd('corpus');blk=[]
for body in bodies(code):
    head,ins=split(body);want=True
    for op,s,e in ins:
        if want and op not in(5,0xb):blk.append([0,0]);want=False
        blk[-1][0]+=e-s;blk[-1][1]+=1
        if op in(2,3,4,5,0xb,0xc,0xd,0xe,0xf,0):want=True
print("dynamic instrs: Main.java",sum(b[1]*o for b,o in zip(blk,one)),"corpus per program",sum(b[1]*o for b,o in zip(blk,cor))/82)
for T in(0,.5,1,2,5,10,20,50,100,200,500):
    h=[(b,o,c) for b,o,c in zip(blk,one,cor) if c/82>T]; k=[(b,o,c) for b,o,c in zip(blk,one,cor) if c/82<=T]
    print(f"T {T:5}: hot bytes {sum(b[0] for b,_,_ in h):7} cold bytes {sum(b[0] for b,_,_ in k):7}  instrs in cold: Main {sum(b[1]*o for b,o,_ in k):9.0f} corpus/program {sum(b[1]*c for b,_,c in k)/82:9.0f}  hot bytes run by Main {sum(b[0] for b,o,_ in h if o):7}")
