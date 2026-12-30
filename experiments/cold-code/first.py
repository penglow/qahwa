import subprocess,sys,statistics as s
wasm=sys.argv[1]; flags=sys.argv[2:]
node=subprocess.run("mise x node@22.24.0 -- which node",shell=True,capture_output=True,text=True).stdout.strip()
r=[]
for i in range(21):
    o=subprocess.run([node,*flags,sys.path[0]+"/cold.mjs",wasm],capture_output=True,text=True).stdout
    r.append([float(x) for x in [l for l in o.splitlines() if l.startswith("T ")][0].split()[1:]])
print(flags,"load/first/second median",[round(s.median(c),2) for c in zip(*r)],"min",[round(min(c),2) for c in zip(*r)],flush=True)
