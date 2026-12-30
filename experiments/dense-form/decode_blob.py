"""Make a dense blob of about 40,000 instructions and its expected decode checksum."""
import os, sys, json
sys.path.insert(0, os.path.dirname(__file__))
from model import runs, ROOT
from denseformat import Options, DenseFormat, make_blob, canonicalize

RECOMMENDED = dict(
    local_mode="first_mtf", local_ctx=3,
    grammar=dict(mode="ops", min_count=8), align_keep=False, index_mode="bit", max_bits=12,
)

def digest_ins(ins):
    h = 0
    def add(x):
        nonlocal h
        h = (h * 31 + (x & 0xffffffff)) & 0xffffffff
    add(ins.op)
    for k, v in ins.fields:
        if isinstance(v, bytes):
            add(len(v))
            for b in v: add(b)
        elif isinstance(v, tuple):
            add(len(v))
            for x in v: add(x)
        else:
            add(v)
    return h

def checksum(runs):
    total = 0
    for r in runs:
        t = 0
        for ins in r:
            t = (t * 31 + digest_ins(ins)) & 0xffffffff
        total = (total * 31 + t) & 0xffffffff
    return total

def main(target=40000):
    allruns = runs(5)
    opt = Options(**RECOMMENDED)
    canonical_all = canonicalize(allruns, opt)
    sel = []
    n = 0
    for r in allruns:
        sel.append(r); n += len(r)
        if n >= target: break
    # build format only on selected runs (header tables correspond to this subset)
    f = DenseFormat(opt)
    f.build(sel)
    blob = make_blob(f)
    # verify python decoder
    can = canonicalize(sel, opt)
    dec = f.decode_all(blob)
    assert len(dec) == len(can)
    for a, b in zip(can, dec):
        for x, y in zip(a, b):
            assert x.op == y.op and x.fields == y.fields, (x, y)
    instr = sum(map(len, can))
    ck = checksum(can)
    folder = os.path.join(ROOT, "target/dense-form")
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, "decode-40k.bin"), "wb") as out: out.write(blob)
    with open(os.path.join(folder, "decode-40k.json"), "w") as out:
        json.dump({"instructions": instr, "runs": len(sel), "blob_bytes": len(blob), "checksum": ck,
                   "ilt": ck - (1 << 32) if ck >= (1 << 31) else ck, "breakdown": f.breakdown()}, out)
    print("instructions", instr, "runs", len(sel), "blob", len(blob), "checksum", ck, "breakdown", f.breakdown())
    # max distinct per run for state bounds
    mx = {}
    for r in can:
        for kind in ("local", "const", "call", "offset", "br", "block"):
            seen = set()
            for ins in r:
                for k, v in ins.fields:
                    if k == kind: seen.add(v)
            mx[kind] = max(mx.get(kind, 0), len(seen))
    print("max distinct per run", mx)
    print("grammar rules", f.grammar["R"], "opcodes", len(f.opcodes))

if __name__ == "__main__":
    main()
