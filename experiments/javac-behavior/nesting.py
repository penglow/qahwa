"""Deepest nesting in the Java files under the given directories: (median, 99th percentile, largest). Prints counts only."""
import re,sys,pathlib
def strip(s): return re.sub(r'"""(?:.|\n)*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|//[^\n]*|/\*(?:.|\n)*?\*/','0',s)
m={};n=0;mx={}
for root in sys.argv[1:]:
  for p in pathlib.Path(root).rglob("*.java"):
    if "node_modules" in p.parts: continue
    try: s=strip(p.read_text())
    except Exception: continue
    n+=1
    for name,o,c in(("parens","(",")"),("braces","{","}"),("any","([{",")]}")):
      d=b=0
      for ch in s:
        if ch in o: d+=1; b=max(b,d)
        elif ch in c: d-=1
      m.setdefault(name,[]).append(b)
    g=0
    for t in re.findall(r'\b[A-Z]\w*<[\w<>,\s?.\[\]&]*>',s):
      d=0
      for ch in t:
        if ch=='<': d+=1; g=max(g,d)
        elif ch=='>': d-=1
    m.setdefault("generic",[]).append(g); m.setdefault("bytes",[]).append(len(s))
print(n,{k:(sorted(v)[len(v)//2],sorted(v)[int(len(v)*.99)],max(v)) for k,v in m.items()})
