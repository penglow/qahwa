#!/usr/bin/env python3
"""all.py FILE: every javac error for each line, a line being like in tests/snippets.txt. PRE is put into the class."""
import sys,re,subprocess,tempfile,pathlib
PRE="interface F<T,R>{R f(T t);} interface S<T>{T get();} interface C<T>{void acc(T t);} interface R{void run();} interface X<T>{T call() throws Exception;} interface P<T>{boolean test(T t);}"
lines=[l for l in open(sys.argv[1]).read().splitlines() if l.strip() and l[0]!='#']
here=pathlib.Path(__file__).parent
with tempfile.TemporaryDirectory() as d:
    ps=[]
    for i,s in enumerate(lines):
        n=f"C{i:03}"
        t=s[1:] if s[0]=="!" else "class A { "+PRE+" static void main(String[] args) {\n"+s+"\n} }" if s[0]!="@" else "class A { "+PRE+"\n"+s[1:]+"\n}"
        t=re.sub(r"\bA\b",n,t.replace("\\n","\n"))+"\n"
        p=pathlib.Path(d,n+".java");p.write_text(t);ps.append(str(p))
    j=subprocess.run(["mise","where","java@temurin-25"],capture_output=True,text=True).stdout.strip()
    r=subprocess.run([j+"/bin/java",str(here/"Errors.java"),*ps],capture_output=True,text=True)
    if r.stderr: print(r.stderr[:3000])
for s,o in zip(lines,r.stdout.splitlines()): print(s,"\n      =>",o.split(" ",1)[1])
