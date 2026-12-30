"""Estimates for (e) stack-typed opcode codes and tree order, and (g) whole-function copies."""
import os, sys, json, math
sys.path.insert(0, os.path.dirname(__file__))
from collections import Counter, defaultdict
from model import load_module, load_counts, PROGRAMS, runs, Ins
from stacktypes import (parse_module_extras, func_locals, run_function, classify_sig, WASM)
from denseformat import Options, DenseFormat, cluster_opcodes, entropy_bits
from wasm import sections, split, uleb

def stack_events():
    b = open(WASM, "rb").read(); mod = load_module(); types, ftypes, gl = parse_module_extras(b)
    counters = load_counts(); pid = -1; ev = []
    for fi, body in enumerate(mod):
        head, ins = split(body); locs = func_locals(body); ft = types[ftypes[fi]]
        params = [classify_sig(t) for t in ft[1]]; results = [classify_sig(t) for t in ft[2]]
        stacks = run_function([(op, body[s:e]) for op, s, e in ins], params, locs, ftypes, types, gl, results)
        want = True; colds = []
        for j, (op, s, e) in enumerate(ins):
            if want and op not in (5, 0xb): pid += 1; want = False
            colds.append(counters[pid] / PROGRAMS)
            if op in (2, 3, 4, 5, 0xb, 0xc, 0xd, 0xe, 0xf, 0): want = True
        for j, (op, s, e) in enumerate(ins):
            ev.append((op, stacks[j], colds[j]))
    return ev

def main():
    ev = stack_events()
    out = {}
    for lim in (1, 2, 5, 10, 20):
        cold = [(op, st) for op, st, c in ev if c <= lim]
        base = entropy_bits(Counter(op for op, _ in cold)) / 8.0
        def ce(fn):
            by = defaultdict(Counter)
            for op, st in cold: by[fn(st)][op] += 1
            return sum(entropy_bits(c) for c in by.values()) / 8.0, len(by)
        h1, k1 = ce(lambda st: (st[-1] if st else -1))
        h2, k2 = ce(lambda st: (st[-1] if st else -1, st[-2] if len(st) > 1 else -1))
        h3, k3 = ce(lambda st: (st[-1] if st else -1, st[-2] if len(st) > 1 else -1, st[-3] if len(st) > 2 else -1))
        # table size: each context stores an opcode length array of 144 nibbles = 72 bytes
        e = {"instr": len(cold), "opcode_H": round(base)}
        for name, h, k in [("top1", h1, k1), ("top2", h2, k2), ("top3", h3, k3)]:
            e[name] = {"H": round(h), "ctx": k, "table": k * 72, "net_save": round(base - h - k * 72)}
        # end/else cost in the opcode-context-only format (b_opcode_groups16)
        rs = runs(lim)
        f = DenseFormat(Options(opcode_groups=16)); f.build(rs)
        op_index = {op: i for i, op in enumerate(f.opcodes)}
        END = len(f.opcodes)
        lengths = f.opcode_stream.ctx
        total_bits = 0; eo_bits = 0
        for r in rs:
            ctx = 0
            for ins in r:
                idx = op_index[ins.op]
                bits = lengths[ctx].lengths[idx]
                total_bits += bits
                if ins.op in (0x0b, 0x05): eo_bits += bits
                ctx = f.group_map[idx]
            total_bits += lengths[ctx].lengths[END]
        e["b_contexts_opcode_bits"] = total_bits
        e["end_else_bits"] = eo_bits
        e["end_else_est_bytes"] = round(eo_bits / 8)
        # copies
        raw_groups = defaultdict(list); op_groups = defaultdict(list)
        for r in rs:
            raw_groups[tuple(i.raw for i in r)].append(r)
            op_groups[tuple(i.op for i in r)].append(r)
        raw_extra_instr = sum(len(k) * (len(v) - 1) for k, v in raw_groups.items() if len(v) > 1)
        raw_extra_runs = sum(len(v) - 1 for v in raw_groups.values() if len(v) > 1)
        op_extra_instr = sum(len(k) * (len(v) - 1) for k, v in op_groups.items() if len(v) > 1)
        op_extra_runs = sum(len(v) - 1 for v in op_groups.values() if len(v) > 1)
        # average payload bits per instruction from the recommended format
        opt = Options(grammar=dict(mode="ops", min_count=8), align_keep=False, index_mode="bit", max_bits=12)
        rf = DenseFormat(opt); rf.build(rs); bd = rf.breakdown()
        bits_per = bd["payload"] * 8 / max(1, sum(len(r) for r in runs(lim)))
        e["copies"] = {
            "raw_duplicate_extra_runs": raw_extra_runs, "raw_duplicate_extra_instr": raw_extra_instr,
            "raw_est_save_bytes": round(raw_extra_instr * bits_per / 8 - raw_extra_runs * 2),
            "opcode_duplicate_extra_runs": op_extra_runs, "opcode_duplicate_extra_instr": op_extra_instr,
            "opcode_est_save_bytes": round(op_extra_instr * 4 / 8 - op_extra_runs * 2),
        }
        out[str(lim)] = e
        print(f"limit {lim}: instr {e['instr']} opcodeH {e['opcode_H']} | stack top2 net save {e['top2']['net_save']} B | end+else {e['end_else_est_bytes']} B | copies raw {raw_extra_runs} runs/{raw_extra_instr} ins (~{e['copies']['raw_est_save_bytes']} B), opcode-same {op_extra_runs}/{op_extra_instr}")
    with open(os.path.join(os.path.dirname(__file__), "../../target/dense-form/extras.json"), "w") as f:
        json.dump(out, f, indent=1)

if __name__ == "__main__":
    main()
