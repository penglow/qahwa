"""Exploratory entropies (bits) of the fields of cold runs; used to pick the codec."""
import math, sys
from collections import Counter, defaultdict
from model import runs
H = lambda c: sum(-n * math.log2(n / sum(c.values())) for n in c.values() if n) if c else 0.0

def mtf_ranks(seq):
    """For each value, rank (0=last value) in move-to-front list, or -1 if new."""
    order = []
    out = []
    for x in seq:
        try:
            k = order.index(x)
            out.append(k)
            order.pop(k)
        except ValueError:
            out.append(-1)
        order.insert(0, x)
    return out

def first_use(seq):
    ids = {}
    out = []
    for x in seq:
        if x not in ids:
            ids[x] = len(ids)
        out.append(ids[x])
    return out

def analyze(limit):
    rs = runs(limit)
    ops = []; locals_ = []; loc_ops = []; consts = []; calls = []; errors = []; offs = []; mops = []; als = []; blocks = []; brs = []; brops = []
    for r in rs:
        for ins in r:
            ops.append(ins.op)
            for k, v in ins.fields:
                if k == "local": locals_.append(v); loc_ops.append(ins.op)
                elif k == "const" and ins.op == 0x41: consts.append(v)
                elif k == "call": calls.append(v)
                elif k == "offset": offs.append(v); mops.append(ins.op)
                elif k == "align": als.append(v)
                elif k == "block": blocks.append(v)
                elif k == "br": brs.append(v); brops.append(ins.op)
    print(f"\n=== limit {limit}: {len(rs)} runs, {len(ops)} instrs")
    print("opcode H", round(H(Counter(ops)) / 8), "B")
    # opcode conditioned on previous opcode within run
    c = Counter(); joint = Counter()
    prev_by_run = []
    for r in rs:
        prev = None
        for ins in r:
            if prev is not None: joint[(prev, ins.op)] += 1
            prev = ins.op
    # conditional entropy
    byprev = defaultdict(Counter)
    for (p, o), n in joint.items(): byprev[p][o] += n
    hcond = sum(H(byprev[p]) for p in byprev) / 8
    print("opcode H(op|prev op)", round(hcond), "B  (raw diff", round(H(Counter(ops)) / 8 - hcond), "B)")
    # locals
    print("local H raw", round(H(Counter(locals_)) / 8), "B;", len(locals_), "uses", len(set(locals_)), "distinct")
    # canonical first-use per run
    fu = []
    rank = []
    for r in rs:
        seq = []
        for ins in r:
            for k, v in ins.fields:
                if k == "local": seq.append(v)
        if seq:
            fu.extend(first_use(seq))
            rank.extend([-1 if x < 0 else x for x in mtf_ranks(seq)])
    print("local first-use H", round(H(Counter(fu)) / 8), "B;  MTF(original) H", round(H(Counter(rank)) / 8), "B; distinct ranks", len(set(rank)))
    # MTF after first-use renumbering (new = -1)
    rank2 = []
    for r in rs:
        seq = []
        for ins in r:
            for k, v in ins.fields:
                if k == "local": seq.append(v)
        if seq:
            seq = first_use(seq)
            rank2.extend(mtf_ranks(seq))
    print("local first-use+MTF H", round(H(Counter(rank2)) / 8), "B")
    # local H conditional on opcode
    byop = defaultdict(Counter)
    for op, v in zip(loc_ops, locals_): byop[op][v] += 1
    hc = sum(H(c) for c in byop.values()) / 8
    print("local H(local|op) raw", round(hc), "B")
    # constants
    print("i32 const H", round(H(Counter(consts)) / 8), "B;", len(consts), "uses", len(set(consts)), "distinct")
    small = [v if -64 <= v <= 63 else 999 for v in consts]
    print("i32 split -64..63/other H", round(H(Counter(small)) / 8), "B (other count", sum(1 for v in consts if not -64 <= v <= 63), ")")
    for K in (16, 32, 64, 128, 256):
        top = [v for v, _ in Counter(consts).most_common(K)]
        mp = {v: i for i, v in enumerate(top)}
        sy = [mp.get(v, K) for v in consts]
        lit = [v for v in consts if v not in mp]
        # literal bits: avg 32 bits if raw; zigzag uleb-ish compute bytes
        print(f"  top{K} dict: sym H {round(H(Counter(sy))/8)} B + table {K}*? + {len(lit)} literals ({len(lit)*4} B at 32b)")
    # delta/MTF of constants within run
    ds = []; ms = []
    for r in rs:
        seq = []
        for ins in r:
            for k, v in ins.fields:
                if k == "const" and ins.op == 0x41: seq.append(v)
        if seq:
            ms.extend(mtf_ranks(seq))
            prev = 0
            for v in seq:
                ds.append(v - prev); prev = v
    print("i32 delta H", round(H(Counter(ds)) / 8), "B; MTF H", round(H(Counter(ms)) / 8), "B; same as prev", sum(1 for x in ms if x == 0))
    # calls
    print("call H", round(H(Counter(calls)) / 8), "B;", len(calls), "uses", len(set(calls)), "distinct")
    ms = []; ds = []
    for r in rs:
        seq = [v for ins in r for k, v in ins.fields if k == "call"]
        if seq:
            ms.extend(mtf_ranks(seq))
            prev = -1
            for v in seq:
                ds.append(0 if v == prev else 1)
                prev = v
    print("call MTF rank H", round(H(Counter(ms)) / 8), "B; same-as-previous H", round(H(Counter(ds)) / 8), "B;",
          "top1 rank share", sum(1 for x in ms if x == 0) / len(ms))
    for K in (32, 64, 128):
        top = [v for v, _ in Counter(calls).most_common(K)]
        mp = {v: i for i, v in enumerate(top)}
        sy = [mp.get(v, K) for v in calls]
        lit = [v for v in calls if v not in mp]
        print(f"  call top{K}: sym H {round(H(Counter(sy))/8)} B + {len(lit)} literals ({len(set(lit))} distinct)")
    # offsets
    print("offset H", round(H(Counter(offs)) / 8), "B;", len(offs), "uses", len(set(offs)), "distinct")
    ms = []
    for r in rs:
        seq = [v for ins in r for k, v in ins.fields if k == "offset"]
        if seq: ms.extend(mtf_ranks(seq))
    print("offset MTF H", round(H(Counter(ms)) / 8), "B; same as prev", sum(1 for x in ms if x == 0) / len(ms))
    byop = defaultdict(Counter)
    for op, v in zip(mops, offs): byop[op][v] += 1
    hc = sum(H(c) for c in byop.values()) / 8
    print("offset H(offset|op) raw", round(hc), "B; mem ops", len(byop))
    print("align H", round(H(Counter(als)) / 8), "B", Counter(als).most_common())
    print("block H", round(H(Counter(blocks)) / 8), "B", Counter(blocks).most_common())
    print("br H", round(H(Counter(brs)) / 8), "B;", len(brs), "distinct", len(set(brs)))
    byop = defaultdict(Counter)
    for op, v in zip(brops, brs): byop[op][v] += 1
    hc = sum(H(c) for c in byop.values()) / 8
    print("br H(br|op) raw", round(hc), "B")

if __name__ == "__main__":
    for t in [int(x) for x in sys.argv[1:]] or [5]:
        analyze(t)
