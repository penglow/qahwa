"""QDF2: Opcode-table-free variant of QDF1-first for an ultra-tiny (~1.5 KB) and fast (<7 ns/instr) decoder.

Changes vs QDF1-first:
  1. Each terminal in the grammar header carries its 1-byte field_spec (kind | extra<<4),
     so the decoder needs NO opcode lookup table, NO ranges data section, and NO 0xfc check.
  2. Each grammar symbol's is_term bit is interleaved right before the symbol (no bitmap buffer/loop).
  3. Same Re-Pair grammar, LSB-first bit stream, Rice/Exp-Golomb fields, and exact round-trip checks.
"""
import json, os, sys
from collections import Counter

sys.path.insert(0, os.path.dirname(__file__))
from model import Ins, runs, field_kinds, ROOT
from codec import write_uleb, read_uleb, zigzag, unzigzag
from qdf import (LsBitWriter, LsBitReader, build_repair, best_eg_k, best_rice_k,
                 canon_runs, SPARSE_NAMES)

def field_spec(op):
    if op >= 0x100:
        return {0xfc08: 11, 0xfc09: 8, 0xfc0a: 7 | (2 << 4), 0xfc0b: 7 | (1 << 4)}.get(op, 0)
    if op in (2, 3, 4): return 3 | (5 << 4)
    if op in (0xc, 0xd, 0xd5, 0xd6): return 4
    if op == 0xe: return 6
    if op in (0x10, 0x12): return 3 | (2 << 4)
    if op == 0x11: return 10
    if op in (0x14, 0x15, 0x25, 0x26, 0x3f, 0x40, 0xd2): return 8
    if op == 0x1c: return 7
    if 0x20 <= op <= 0x22: return 1
    if op in (0x23, 0x24): return 5
    if 0x28 <= op <= 0x3e: return 2
    if op == 0x41: return 3
    if op == 0x42: return 3 | (1 << 4)
    if op == 0x43: return 7 | (4 << 4)
    if op == 0x44: return 7 | (8 << 4)
    if op == 0xd0: return 9
    return 0

def encode_qdf2(raw_runs, min_count=8):
    can = canon_runs(raw_runs)
    nfuncs = len(can)
    opcodes = sorted({ins.op for r in can for ins in r})
    op_to_id = {op: i for i, op in enumerate(opcodes)}
    nops = len(opcodes)

    op_seqs = [[op_to_id[ins.op] for ins in r] for r in can]
    g = build_repair(op_seqs, min_count=min_count)
    rules = g["rules"]
    reduced = g["reduced"]
    R = len(rules)
    END_OLD = nops + R
    G = nops + R + 1

    tok_c = Counter()
    for seq in reduced:
        tok_c.update(seq)
    tok_c[END_OLD] = nfuncs
    order = sorted(range(G), key=lambda s: (-tok_c.get(s, 0), s))
    old_to_rank = [0] * G
    for rk, old in enumerate(order):
        old_to_rank[old] = rk

    sparse_counts = {name: Counter() for name, _ in SPARSE_NAMES}
    global_vals = Counter()
    local_vals = []
    br_vals = []
    btc_vals = []
    for r in can:
        for ins in r:
            for k, v in ins.fields:
                if k == "local": local_vals.append(v)
                elif k == "global": global_vals[v] += 1
                elif k == "br": br_vals.append(v)
                elif k == "brtable":
                    btc_vals.append(len(v))
                    for d in v: sparse_counts["btd"][d] += 1
                elif k in sparse_counts: sparse_counts[k][v] += 1

    sparse_tables = []
    sparse_rank = {}
    sparse_k = []
    for name, signed in SPARSE_NAMES:
        c = sparse_counts[name]
        tbl = [v for v, _ in c.most_common()]
        rm = {v: i for i, v in enumerate(tbl)}
        rvals = []
        for v, cnt in c.items():
            rvals.extend([rm[v]] * cnt)
        sparse_tables.append(tbl)
        sparse_rank[name] = rm
        sparse_k.append(best_eg_k(rvals, 7))

    k_local = best_rice_k(local_vals, 4)
    k_br = best_rice_k(br_vals, 4)
    k_btc = best_rice_k(btc_vals, 4)
    tok_ranks = []
    for s, cnt in tok_c.items():
        tok_ranks.extend([old_to_rank[s]] * cnt)
    k_gram = best_eg_k(tok_ranks, 8)
    rule_ranks = []
    for a, b in rules:
        rule_ranks.append(old_to_rank[a])
        rule_ranks.append(old_to_rank[b])
    k_rule = best_eg_k(rule_ranks, 8)

    g_val = next(iter(global_vals)) if len(global_vals) == 1 else 0
    assert len(global_vals) <= 1, global_vals

    hdr = bytearray()
    write_uleb(hdr, nfuncs)
    write_uleb(hdr, nops)
    write_uleb(hdr, R)
    write_uleb(hdr, old_to_rank[END_OLD])
    hdr.extend((k_gram, k_rule, k_local, k_br, k_btc))
    write_uleb(hdr, g_val)

    # Interleaved grammar header: 1-bit is_term, then terminal (op varuint + 1-byte spec) or rule (a, b EG)
    gbw = LsBitWriter()
    for rk in range(G):
        old = order[rk]
        if old < nops:
            gbw.write(1, 1)
            op = opcodes[old]
            gbw.write_varuint(op)
            gbw.write(field_spec(op), 8)
        else:
            gbw.write(0, 1)
            if old < END_OLD:
                a, b = rules[old - nops]
                gbw.write_eg(old_to_rank[a], k_rule)
                gbw.write_eg(old_to_rank[b], k_rule)
    hdr.extend(gbw.bytes())

    for si, (name, signed) in enumerate(SPARSE_NAMES):
        tbl = sparse_tables[si]
        hdr.append(sparse_k[si])
        write_uleb(hdr, len(tbl))
        for v in tbl:
            write_uleb(hdr, zigzag(v) if signed else v)

    # Payload (same single-pass interleaved format as QDF1-first)
    offsets = []
    payload = bytearray()
    for ri, r in enumerate(can):
        offsets.append(len(payload))
        bw = LsBitWriter()
        ins_i = 0

        def emit_fields(ins):
            for k, v in ins.fields:
                if k == "align" or k == "global": continue
                elif k == "local": bw.write_rice(v, k_local)
                elif k == "br": bw.write_rice(v, k_br)
                elif k == "brtable":
                    bw.write_rice(len(v), k_btc)
                    rm = sparse_rank["btd"]; kk = sparse_k[4]
                    for d in v: bw.write_eg(rm[d], kk)
                elif k in sparse_rank:
                    si = next(j for j, (nm, _) in enumerate(SPARSE_NAMES) if nm == k)
                    bw.write_eg(sparse_rank[k][v], sparse_k[si])
                elif k in ("f32", "f64", "memcopy", "memfill"):
                    for b in v: bw.write(b, 8)
                elif k == "selectt":
                    bw.write_varuint(len(v))
                    for b in v: bw.write(b, 8)
                elif k == "heap":
                    bw.write_varuint(zigzag(v))
                else:
                    bw.write_varuint(v)

        def expand(sym):
            nonlocal ins_i
            if sym < nops:
                emit_fields(r[ins_i]); ins_i += 1
            else:
                a, b = rules[sym - nops]
                expand(a); expand(b)

        for tok in reduced[ri]:
            bw.write_eg(old_to_rank[tok], k_gram)
            expand(tok)
        assert ins_i == len(r)
        bw.write_eg(old_to_rank[END_OLD], k_gram)
        payload.extend(bw.bytes())

    max_off = max(offsets) if offsets else 0
    idx_w = max(1, max_off.bit_length())
    hdr.append(idx_w)
    ibw = LsBitWriter()
    for off in offsets: ibw.write(off, idx_w)
    idx_bytes = ibw.bytes()
    blob = bytes(hdr) + idx_bytes + bytes(payload)
    meta = dict(header=len(hdr), index=len(idx_bytes), payload=len(payload), total=len(blob),
                runs=nfuncs, nops=nops, R=R, G=G, idx_w=idx_w,
                k_gram=k_gram, k_rule=k_rule, k_local=k_local, k_br=k_br, k_btc=k_btc, sparse_k=sparse_k)
    return blob, meta

def decode_qdf2(blob):
    p = 0
    nfuncs, p = read_uleb(blob, p)
    nops, p = read_uleb(blob, p)
    R, p = read_uleb(blob, p)
    end_rk, p = read_uleb(blob, p)
    k_gram, k_rule, k_local, k_br, k_btc = blob[p:p+5]; p += 5
    g_val, p = read_uleb(blob, p)
    G = nops + R + 1

    gbr = LsBitReader(blob, p)
    tbl = [None] * G
    for rk in range(G):
        if gbr.read(1):
            op = gbr.read_varuint()
            spc = gbr.read(8)
            assert spc == field_spec(op)
            tbl[rk] = ("op", op)
        elif rk != end_rk:
            tbl[rk] = ("rule", gbr.read_eg(k_rule), gbr.read_eg(k_rule))
        else:
            tbl[rk] = ("end",)
    p = gbr.byte_pos()

    sk = []; sv = []
    for name, signed in SPARSE_NAMES:
        sk.append(blob[p]); p += 1
        cnt, p = read_uleb(blob, p)
        vals = []
        for _ in range(cnt):
            u, p = read_uleb(blob, p)
            vals.append(unzigzag(u) if signed else u)
        sv.append(vals)

    idx_w = blob[p]; p += 1
    ibr = LsBitReader(blob, p)
    offsets = [ibr.read(idx_w) for _ in range(nfuncs)]
    pbase = ibr.byte_pos()

    out = []
    for fid in range(nfuncs):
        br = LsBitReader(blob, pbase + offsets[fid])
        run = []
        def dec_op(op):
            fs = []
            for kind in field_kinds(op):
                if kind == "align": fs.append((kind, 0))
                elif kind == "global": fs.append((kind, g_val))
                elif kind == "local": fs.append((kind, br.read_rice(k_local)))
                elif kind == "br": fs.append((kind, br.read_rice(k_br)))
                elif kind == "brtable":
                    cnt = br.read_rice(k_btc)
                    fs.append((kind, tuple(sv[4][br.read_eg(sk[4])] for _ in range(cnt))))
                elif kind == "const": fs.append((kind, sv[0][br.read_eg(sk[0])]))
                elif kind == "const64": fs.append((kind, sv[1][br.read_eg(sk[1])]))
                elif kind == "call": fs.append((kind, sv[2][br.read_eg(sk[2])]))
                elif kind == "offset": fs.append((kind, sv[3][br.read_eg(sk[3])]))
                elif kind == "block": fs.append((kind, sv[5][br.read_eg(sk[5])]))
                elif kind == "f32": fs.append((kind, bytes(br.read(8) for _ in range(4))))
                elif kind == "f64": fs.append((kind, bytes(br.read(8) for _ in range(8))))
                elif kind == "memcopy": fs.append((kind, bytes(br.read(8) for _ in range(2))))
                elif kind == "memfill": fs.append((kind, bytes(br.read(8) for _ in range(1))))
                elif kind == "selectt":
                    n = br.read_varuint()
                    fs.append((kind, bytes(br.read(8) for _ in range(n))))
                elif kind == "heap": fs.append((kind, unzigzag(br.read_varuint())))
                else: fs.append((kind, br.read_varuint()))
            run.append(Ins.from_fields(op, tuple(fs)))

        while True:
            rk = br.read_eg(k_gram)
            if rk == end_rk: break
            stk = [rk]
            while stk:
                e = tbl[stk.pop()]
                if e[0] == "op": dec_op(e[1])
                else: stk.append(e[2]); stk.append(e[1])
        out.append(run)
    return out

def verify(raw_runs, blob):
    can = canon_runs(raw_runs)
    dec = decode_qdf2(blob)
    assert len(dec) == len(can)
    for ri, (a, b) in enumerate(zip(can, dec)):
        assert len(a) == len(b)
        for ii, (x, y) in enumerate(zip(a, b)):
            assert x.op == y.op and x.fields == y.fields, (ri, ii, x, y)
    return can

def main():
    from decode_blob import checksum
    folder = os.path.join(ROOT, "target/dense-form")
    os.makedirs(folder, exist_ok=True)
    # All 5 limits for QDF2
    summary = {}
    for lim in (1, 2, 5, 10, 20):
        rs = runs(lim)
        raw_b = sum(sum(len(ins.raw) for ins in r) for r in rs)
        blob, m = encode_qdf2(rs, min_count=8)
        verify(rs, blob)
        m["raw"] = raw_b
        m["pct"] = round(100.0 * m["total"] / raw_b, 2)
        summary[str(lim)] = m
        print(f"limit {lim:2d} QDF2: {m['total']:6d} B / {raw_b:6d} B ({m['pct']:4.1f}%) [hdr={m['header']} idx={m['index']} pay={m['payload']} R={m['R']}] VERIFIED OK")
    with open(os.path.join(folder, "qdf2-limits.json"), "w") as out:
        json.dump(summary, out, indent=1)
    # 40k subset
    r5 = runs(5)
    sel40 = []; n = 0
    for r in r5:
        sel40.append(r); n += len(r)
        if n >= 40000: break
    blob40, m40 = encode_qdf2(sel40, min_count=8)
    can40 = verify(sel40, blob40)
    ck = checksum(can40)
    with open(os.path.join(folder, "qdf2-40k.bin"), "wb") as out:
        out.write(blob40)
    with open(os.path.join(folder, "qdf2-40k.json"), "w") as out:
        json.dump({"instructions": sum(map(len, can40)), "runs": len(sel40), "blob_bytes": len(blob40), "checksum": ck, "meta": m40}, out)
    print(f"  40k  QDF2: {m40['total']:6d} B (hdr={m40['header']} idx={m40['index']} pay={m40['payload']}) ck={ck} VERIFIED OK")

if __name__ == "__main__":
    main()
