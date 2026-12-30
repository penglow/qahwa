import subprocess,json,statistics as s,sys
node=subprocess.run("mise x node@22.24.0 -- which node",shell=True,capture_output=True,text=True).stdout.strip()
R=[json.loads(subprocess.run([node,"--liftoff-only",sys.path[0]+"/parts.mjs"],capture_output=True,text=True).stdout) for _ in range(21)]
for k in range(4):print(R[0][k][0],"| alloc and unpack",round(s.median(r[k][1] for r in R),2),"| compile",round(s.median(r[k][2] for r in R),2),"| status",R[0][k][3],"| memory KB",R[0][k][4])
