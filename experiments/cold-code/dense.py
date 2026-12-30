"""Estimate: how small does cold code get as tokens + pair grammar + entropy codes, readable function by function?"""
import sys,struct,math,zlib,lzma;from collections import Counter
from wasm import *
S="target/cold-code";T=float(sys.argv[1]);b=open('compiler/target/qahwa.wasm','rb').read();code=[d for k,d in sections(b) if k==10][0]
cor=struct.unpack('<%dd'%(1<<18),open(f'{S}/corpus.cnt','rb').read())
pid=-1;seqs=[];raw=bytearray();hot=0;loc=0
for body in bodies(code):
    head,ins=split(body);want=True;cur=[]
    # locals numbered by how often the function uses them
    for op,s,e in ins:
        if want and op not in(5,0xb):pid+=1;want=False
        if cor[pid]/82<=T:
            cur.append((op,body[s:e]));raw+=body[s:e]
        else:
            hot+=e-s
            if cur:seqs.append(cur);cur=[]
        if op in(2,3,4,5,0xb,0xc,0xd,0xe,0xf,0):want=True
    if cur:seqs.append(cur)
print("cold",len(raw),"hot",hot,"runs",len(seqs),"tokens",sum(map(len,seqs)))
print("deflate all",len(zlib.compress(raw,9)),"xz",len(lzma.compress(raw,preset=9)))
ids={};syms=[]
def sym(x):
    if x not in ids:ids[x]=len(syms);syms.append(x)
    return ids[x]
data=[[sym(b2) for o,b2 in s] for s in seqs]
H=lambda c:sum(-n*math.log2(n/sum(c.values())) for n in c.values())/8
def cost(data,rules):
    c=Counter(x for s in data for x in s)
    for a,b2 in rules.values():c[a]+=1;c[b2]+=1
    used=len(c);lit=sum(len(syms[i]) for i in c if i<base)
    return H(c),lit,used*0.75
base=len(syms);rules={}
print("no grammar",[round(x) for x in cost(data,rules)],"base symbols",base)
nxt=base
for rnd in range(400):
    pc=Counter()
    for s in data:
        prev=None
        for p in zip(s,s[1:]):
            if p==prev:prev=None;continue
            pc[p]+=1;prev=p
    top=[];used=set()
    for p,n in pc.most_common(400):
        if n<4:break
        if p[0] in used or p[1] in used:continue
        used.update(p);top.append(p)
    if not top:break
    new={}
    for p in top:new[p]=nxt;rules[nxt]=p;nxt+=1
    for k,s in enumerate(data):
        o=[];i=0;L=len(s)
        while i<L:
            if i+1<L and (s[i],s[i+1]) in new:o.append(new[s[i],s[i+1]]);i+=2
            else:o.append(s[i]);i+=1
        data[k]=o
h,l,u=cost(data,rules);print("grammar: rules",len(rules),"symbols left",sum(map(len,data)),"entropy",round(h),"literal table",l,"code lengths",round(u),"TOTAL",round(h+l+u),"ratio",round((h+l+u)/len(raw),3))
