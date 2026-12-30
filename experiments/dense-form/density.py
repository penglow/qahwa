"""Question 1: exact bytes of candidate dense forms, with decode checks of every function.

Usage: python3 experiments/dense-form/density.py [limit ...]
Reads compiler/target/qahwa.wasm and target/cold-code/corpus.cnt (see README).
Writes target/dense-form/q1-<limit>.json and prints a table.
"""
import os, sys, json, time
sys.path.insert(0, os.path.dirname(__file__))
from model import runs, ROOT
from denseformat import Options, DenseFormat, make_blob, canonicalize

CONFIGS = [
    ("raw", None),
    ("a", dict()),
    ("a_split_const", dict(const_mode="split")),
    ("b_opcode_groups16", dict(opcode_groups=16)),
    ("b_contexts", dict(opcode_groups=16, local_ctx=3, br_ctx=4, block_ctx=3, offset_ctx=2, call_mode="recency")),
    ("c_grammar_ops8", dict(grammar=dict(mode="ops", min_count=8))),
    ("c_grammar_all4", dict(grammar=dict(mode="all", min_count=4))),
    ("c_grammar_keep_const4", dict(grammar=dict(mode="keep", keep={"const"}, min_count=4))),
    ("d_local_first_mtf", dict(local_mode="first_mtf")),
    ("f_drop_align", dict(align_keep=False)),
    ("f_expand_tee", dict(tee_expand=True)),
    ("ab", dict(opcode_groups=16, local_ctx=3, br_ctx=4, block_ctx=3, offset_ctx=2, call_mode="recency")),
    ("abd", dict(opcode_groups=16, local_ctx=3, br_ctx=4, block_ctx=3, offset_ctx=2, call_mode="recency", local_mode="first_mtf")),
    ("abdf", dict(opcode_groups=16, local_ctx=3, br_ctx=4, block_ctx=3, offset_ctx=2, call_mode="recency", local_mode="first_mtf", align_keep=False)),
    ("abcdf", dict(opcode_groups=16, local_ctx=3, br_ctx=4, block_ctx=3, offset_ctx=2, call_mode="recency", local_mode="first_mtf", align_keep=False, grammar=dict(mode="ops", min_count=8))),
    ("abcdf_bit", dict(opcode_groups=16, local_ctx=3, br_ctx=4, block_ctx=3, offset_ctx=2, call_mode="recency", local_mode="first_mtf", align_keep=False, grammar=dict(mode="ops", min_count=8), index_mode="bit")),
]

def check(f, rs, opt):
    can = canonicalize(rs, opt)
    dec = f.decode_all(make_blob(f))
    if len(dec) != len(can): return False
    for a, b in zip(can, dec):
        if len(a) != len(b): return False
        for x, y in zip(a, b):
            if x.op != y.op or x.fields != y.fields: return False
    return True

def main():
    limits = [int(x) for x in sys.argv[1:]] or [1, 2, 5, 10, 20]
    os.makedirs(os.path.join(ROOT, "target/dense-form"), exist_ok=True)
    for lim in limits:
        t0 = time.time(); rs = runs(lim); raw = sum(len(i.raw) for r in rs for i in r)
        res = {}
        print(f"\nlimit {lim}: {len(rs)} runs, {sum(map(len,rs))} instructions, {raw} raw bytes")
        print(f"{'config':24s} {'total':>7s} {'header':>7s} {'index':>6s} {'payload':>8s} {'bad':>4s} {'sec':>5s}")
        for name, kw in CONFIGS:
            if kw is None:
                res[name] = {"total": raw, "runs": len(rs)}
                print(f"{name:24s} {raw:7d}")
                continue
            opt = Options(**kw)
            f = DenseFormat(opt); ts = time.time()
            f.build(rs)
            b = f.breakdown()
            bad = 0 if check(f, rs, opt) else 1
            dt = time.time() - ts
            res[name] = {"total": b["total"], "header": b["header"], "index": b["index"], "payload": b["payload"], "bad": bad}
            print(f"{name:24s} {b['total']:7d} {b['header']:7d} {b['index']:6d} {b['payload']:8d} {bad:4d} {dt:5.1f}")
            sys.stdout.flush()
        with open(os.path.join(ROOT, f"target/dense-form/q1-{lim}.json"), "w") as out:
            json.dump(res, out, indent=1)
        print("seconds", round(time.time() - t0, 1))

if __name__ == "__main__":
    main()
