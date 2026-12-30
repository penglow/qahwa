"""Print the functions with the most executed instructions and calls, for Main.java and the average of the corpus.

    python3 experiments/cold-code/warm.py [MODULE] [ONE.cnt] [CORPUS.cnt] [N]

MODULE is the module that was counted, with its names, so indices and names agree. Counts come from warm.mjs
and leave out alloc (unpacking the library)."""
import os, re, struct, subprocess, sys
from wasm import *

module = sys.argv[1] if len(sys.argv) > 1 else "target/cold-code/named.wasm"
one_path = sys.argv[2] if len(sys.argv) > 2 else "target/cold-code/one.cnt"
cor_path = sys.argv[3] if len(sys.argv) > 3 else "target/cold-code/corpus.cnt"
top = int(sys.argv[4]) if len(sys.argv) > 4 else 30
wrapped = module + ".names.wasm"
subprocess.run([os.path.join(os.path.dirname(__file__), "../../.tools/bin/wasm-tools"), "demangle", module, "-o", wrapped], check=True, capture_output=True)
b = open(wrapped, "rb").read()
os.remove(wrapped)
secs = sections(b)
code = [d for k, d in secs if k == 10][0]
imports = 0
for k, d in secs:
    if k != 2:
        continue
    n, i = uleb(d, 0)
    for _ in range(n):
        for _ in range(2):
            ln, i = uleb(d, i); i += ln
        kind = d[i]; i += 1
        if kind == 0:
            imports += 1; _, i = uleb(d, i)
        elif kind == 1:
            i += 1; lim = d[i]; i += 1; _, i = uleb(d, i)
            if lim & 1: _, i = uleb(d, i)
        elif kind == 2:
            lim = d[i]; i += 1; _, i = uleb(d, i)
            if lim & 1: _, i = uleb(d, i)
        elif kind == 3:
            i += 2
        elif kind == 4:
            i += 1; _, i = uleb(d, i)

names = {}
for k, d in secs:
    if k != 0:
        continue
    n, i = uleb(d, 0)
    if d[i:i + n] != b"name":
        continue
    i += n
    while i < len(d):
        sid = d[i]; i += 1
        size, i = uleb(d, i); sub = d[i:i + size]; i += size
        if sid == 1:
            count, j = uleb(sub, 0)
            for _ in range(count):
                idx, j = uleb(sub, j); ln, j = uleb(sub, j)
                names[idx] = sub[j:j + ln].decode(errors="replace"); j += ln
            break

one = struct.unpack("<%dd" % (1 << 18), open(one_path, "rb").read())
cor = struct.unpack("<%dd" % (1 << 18), open(cor_path, "rb").read())
corpus = 82
bodies_list = list(bodies(code))
rows = []
incoming = [[0.0, 0.0] for _ in range(len(bodies_list) + imports)]
pid = -1
for f, body in enumerate(bodies_list):
    head, ins = split(body)
    want = True; instrs = [0.0, 0.0]
    for op, s, e in ins:
        if want and op not in (5, 0xb):
            pid += 1; want = False
        instrs[0] += one[pid]; instrs[1] += cor[pid] / corpus
        if op == 0x10:
            callee, _ = uleb(body, s + 1)
            incoming[callee][0] += one[pid]; incoming[callee][1] += cor[pid] / corpus
        if op in (2, 3, 4, 5, 0xb, 0xc, 0xd, 0xe, 0xf, 0):
            want = True
    name = re.sub(r"\[[0-9a-f]+\]", "", names.get(f + imports, f"func{f}"))
    rows.append((f + imports, name, instrs, incoming[f + imports]))

print(f"dynamic instructions: Main.java {sum(r[2][0] for r in rows):.0f}, corpus per program {sum(r[2][1] for r in rows):.0f}")
for title, key in (("instructions", 2), ("calls", 3)):
    for label, k in (("Main.java", 0), ("corpus average", 1)):
        print(f"\ntop {top} by {title}, {label}:")
        print(f"{'func':>5} {'instructions':>12} {'calls':>10}  name")
        for f, name, instrs, calls in sorted(rows, key=lambda r: -r[key][k])[:top]:
            if instrs[k] == 0:
                break
            print(f"{f:5} {instrs[k]:12.0f} {calls[k]:10.0f}  {name[:130]}")
