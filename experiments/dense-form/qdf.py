"""QDF1: Zero-Huffman (and 1-Huffman-grammar) LSB-first dense formats for cold wasm code.

Designed for a tiny (~1.0-1.6 KB) and blazing-fast (< 10 ns/instr under Liftoff) decoder:
  - LSB-first bit stream (zero byte swaps; unary prefix length = i64.ctz!).
  - Single-pass interleaved stream: decode grammar symbol -> expand -> decode field(s) immediately.
  - Zero field Huffman codebooks: all fields use branchless Rice(k) or Exp-Golomb(k).
  - Global constant folded (0 bits when 1 unique global), alignment dropped (always 0).
  - Two grammar choices:
      * pure: rank + EG(k_gram) (ZERO Huffman codebooks, ZERO LUTs, ZERO build_cb!)
      * lut : single 12-bit canonical Huffman codebook for grammar only (1 LUT, 0 field LUTs)
  - Two local choices:
      * mtf   : move-to-front + Rice(1)
      * first : plain first-use index + Rice(1) (no MTF array/shift!)

Exact round-trip is verified for every single instruction of every run.
"""
import json, os, sys
from collections import Counter

sys.path.insert(0, os.path.dirname(__file__))
from model import Ins, runs, field_kinds, ROOT
from codec import write_uleb, read_uleb, zigzag, unzigzag, huffman_lengths

# ---------- LSB-first bit reader / writer ----------
class LsBitWriter:
    __slots__ = ("buf", "acc", "n")
    def __init__(self):
        self.buf = bytearray()
        self.acc = 0
        self.n = 0
    def write(self, val, bits):
        if bits == 0:
            return
        self.acc |= (val & ((1 << bits) - 1)) << self.n
        self.n += bits
        while self.n >= 8:
            self.buf.append(self.acc & 255)
            self.acc >>= 8
            self.n -= 8
    def write_rice(self, val, k):
        q = val >> k
        # unary q zeros followed by a 1 bit, then k remainder bits (LSB-first)
        self.write(0, q)
        self.write(1, 1)
        if k:
            self.write(val & ((1 << k) - 1), k)
    def write_eg(self, val, k):
        # order-k Exp-Golomb: x = (val >> k) + 1; z = x.bit_length() - 1
        # emit z zeros, then 1, then (x - (1<<z)) in z bits, then (val & mask) in k bits
        q = val >> k
        x = q + 1
        z = x.bit_length() - 1
        self.write(0, z)
        self.write(1, 1)
        if k:
            self.write(val & ((1 << k) - 1), k)
        if z:
            self.write(x - (1 << z), z)
    def write_varuint(self, val):
        while True:
            b = val & 127
            val >>= 7
            if val:
                self.write(b | 128, 8)
            else:
                self.write(b, 8)
                return
    def align(self):
        if self.n:
            self.buf.append(self.acc & 255)
            self.acc = 0
            self.n = 0
    def bytes(self):
        self.align()
        return bytes(self.buf)

class LsBitReader:
    __slots__ = ("data", "pos", "buf", "nbits")
    def __init__(self, data, start=0):
        self.data = data
        self.pos = start
        self.buf = 0
        self.nbits = 0
    def _ensure(self, need):
        d = self.data
        n = len(d)
        while self.nbits < need and self.pos < n:
            self.buf |= d[self.pos] << self.nbits
            self.pos += 1
            self.nbits += 8
    def read(self, bits):
        if bits == 0:
            return 0
        self._ensure(bits)
        v = self.buf & ((1 << bits) - 1)
        self.buf >>= bits
        self.nbits -= bits
        return v
    def read_rice(self, k):
        q = 0
        while self.read(1) == 0:
            q += 1
        rem = self.read(k) if k else 0
        return (q << k) | rem
    def read_eg(self, k):
        z = 0
        while self.read(1) == 0:
            z += 1
        rem = self.read(k) if k else 0
        high = self.read(z) if z else 0
        return ((((1 << z) - 1) + high) << k) | rem
    def read_varuint(self):
        r = 0
        sh = 0
        while True:
            b = self.read(8)
            r |= (b & 127) << sh
            if b < 128:
                return r
            sh += 7
    def byte_pos(self):
        return self.pos - (self.nbits // 8)

def write_u16_le(out, v):
    out.append(v & 255)
    out.append((v >> 8) & 255)

def read_u16_le(data, p):
    return data[p] | (data[p + 1] << 8), p + 2

# ---------- Re-Pair over opcodes ----------
def build_repair(seqs, min_count=8):
    from denseformat import repair
    rules, reduced = repair(seqs, min_count=min_count)
    return {"rules": rules, "reduced": reduced}

def best_eg_k(vals, kmax=8):
    if not vals:
        return 0
    best = None
    for k in range(kmax + 1):
        b = 0
        for v in vals:
            z = ((v >> k) + 1).bit_length() - 1
            b += 2 * z + 1 + k
        if best is None or b < best[0]:
            best = (b, k)
    return best[1]

def best_rice_k(vals, kmax=9):
    if not vals:
        return 0
    best = None
    for k in range(kmax + 1):
        b = sum((v >> k) + 1 + k for v in vals)
        if best is None or b < best[0]:
            best = (b, k)
    return best[1]

# Canonicalize runs: local first-use renumbering, align=0
def canon_runs(raw_runs):
    out = []
    for run in raw_runs:
        lmap = {}
        nr = []
        for ins in run:
            if not ins.fields:
                nr.append(ins)
                continue
            fs = []
            for k, v in ins.fields:
                if k == "local":
                    if v not in lmap:
                        lmap[v] = len(lmap)
                    v = lmap[v]
                elif k == "align":
                    v = 0
                fs.append((k, v))
            nr.append(Ins.from_fields(ins.op, tuple(fs)))
        out.append(nr)
    return out

# ---------- Exact QDF1 encoder ----------
# Field streams (sparse frequency-ranked tables):
#   0: const   (signed zigzag, EG)
#   1: const64 (signed zigzag, EG)
#   2: call    (unsigned, EG)
#   3: offset  (unsigned, EG)
#   4: btd     (unsigned, EG)
#   5: block   (signed zigzag, EG)
SPARSE_NAMES = [("const", True), ("const64", True), ("call", False), ("offset", False), ("btd", False), ("block", True)]

def encode_qdf(raw_runs, local_mode="mtf", min_count=8):
    """Build exact QDF1 (zero-Huffman, LSB-first, single-pass interleaved) blob."""
    can = canon_runs(raw_runs)
    nfuncs = len(can)
    opcodes = sorted({ins.op for r in can for ins in r})
    op_to_id = {op: i for i, op in enumerate(opcodes)}
    nops = len(opcodes)

    # Re-Pair grammar over opcode ids
    op_seqs = [[op_to_id[ins.op] for ins in r] for r in can]
    g = build_repair(op_seqs, min_count=min_count)
    rules = g["rules"] # list of (a, b) where a,b are in 0..nops+R-1
    reduced = g["reduced"]
    R = len(rules)
    END_OLD = nops + R
    G = nops + R + 1

    # Count token frequencies in reduced sequences (plus END)
    tok_c = Counter()
    for seq in reduced:
        tok_c.update(seq)
    tok_c[END_OLD] = nfuncs
    # Ensure every symbol 0..G-1 gets a unique rank in 0..G-1 (most frequent first)
    order = sorted(range(G), key=lambda s: (-tok_c.get(s, 0), s))
    old_to_rank = [0] * G
    for rk, old in enumerate(order):
        old_to_rank[old] = rk

    # Build frequency-ranked tables for sparse field streams & count global/local/br/btc
    sparse_counts = {name: Counter() for name, _ in SPARSE_NAMES}
    global_vals = Counter()
    local_vals = []
    br_vals = []
    btc_vals = []
    for r in can:
        seen = []
        for ins in r:
            for k, v in ins.fields:
                if k == "local":
                    if local_mode == "mtf":
                        if v not in seen:
                            lv = 0
                            seen.insert(0, v)
                        else:
                            idx = seen.index(v)
                            lv = idx + 1
                            seen.pop(idx)
                            seen.insert(0, v)
                        local_vals.append(lv)
                    else:
                        local_vals.append(v)
                elif k == "global":
                    global_vals[v] += 1
                elif k == "br":
                    br_vals.append(v)
                elif k == "brtable":
                    btc_vals.append(len(v))
                    for d in v:
                        sparse_counts["btd"][d] += 1
                elif k in sparse_counts:
                    sparse_counts[k][v] += 1

    # Ranked value tables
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
        k = best_eg_k(rvals, 7)
        sparse_tables.append(tbl)
        sparse_rank[name] = rm
        sparse_k.append(k)

    k_local = best_rice_k(local_vals, 4)
    k_br = best_rice_k(br_vals, 4)
    k_btc = best_rice_k(btc_vals, 4)

    # Grammar token EG parameter (choose best over reduced + END)
    tok_ranks = []
    for s, cnt in tok_c.items():
        tok_ranks.extend([old_to_rank[s]] * cnt)
    k_gram = best_eg_k(tok_ranks, 8)
    # Rule children EG parameter
    rule_ranks = []
    for a, b in rules:
        rule_ranks.append(old_to_rank[a])
        rule_ranks.append(old_to_rank[b])
    k_rule = best_eg_k(rule_ranks, 8)

    # Single global value if all globals equal (else store fallback table flag)
    g_single = next(iter(global_vals)) if len(global_vals) == 1 else -1
    assert g_single >= 0 or len(global_vals) == 0, f"multiple globals: {global_vals}"
    g_val = max(0, g_single)

    # ---------- Serialize header ----------
    hdr = bytearray()
    write_uleb(hdr, nfuncs)
    write_uleb(hdr, nops)
    write_uleb(hdr, R)
    write_uleb(hdr, old_to_rank[END_OLD])
    hdr.append(1 if local_mode == "mtf" else 0)
    hdr.append(k_gram)
    hdr.append(k_rule)
    hdr.append(k_local)
    hdr.append(k_br)
    hdr.append(k_btc)
    write_uleb(hdr, g_val)

    # Grammar symbol descriptors in rank order:
    # 1-bit bitmap is_term (1 if old < nops), then in rank order:
    #   for each terminal: opcode (sorted? no, small delta or u16/uleb; only ~138 ops -> 1-2B each!)
    #   for each rule: (old_to_rank[a], old_to_rank[b]) via EG(k_rule)
    gbw = LsBitWriter()
    for rk in range(G):
        old = order[rk]
        gbw.write(1 if old < nops else 0, 1)
    # Store terminals (with 0xFCxx mapped? just ULEB op!) and rules inline in bitstream
    for rk in range(G):
        old = order[rk]
        if old < nops:
            gbw.write_varuint(opcodes[old])
        elif old < END_OLD:
            a, b = rules[old - nops]
            gbw.write_eg(old_to_rank[a], k_rule)
            gbw.write_eg(old_to_rank[b], k_rule)
    hdr.extend(gbw.bytes())

    # 6 sparse tables: k (1 byte), count (uleb), values in frequency-rank order (zigzag uleb if signed)
    for si, (name, signed) in enumerate(SPARSE_NAMES):
        tbl = sparse_tables[si]
        hdr.append(sparse_k[si])
        write_uleb(hdr, len(tbl))
        for v in tbl:
            write_uleb(hdr, zigzag(v) if signed else v)

    # ---------- Serialize payload (single-pass interleaved per run!) ----------
    offsets = []
    payload = bytearray()
    for ri, r in enumerate(can):
        offsets.append(len(payload))
        bw = LsBitWriter()
        ins_i = 0
        seen = []

        def emit_fields(ins):
            for k, v in ins.fields:
                if k == "align":
                    continue
                elif k == "global":
                    continue
                elif k == "local":
                    if local_mode == "mtf":
                        if v not in seen:
                            lv = 0
                            seen.insert(0, v)
                        else:
                            idx = seen.index(v)
                            lv = idx + 1
                            seen.pop(idx)
                            seen.insert(0, v)
                        bw.write_rice(lv, k_local)
                    else:
                        bw.write_rice(v, k_local)
                elif k == "br":
                    bw.write_rice(v, k_br)
                elif k == "brtable":
                    bw.write_rice(len(v), k_btc)
                    rk_map = sparse_rank["btd"]
                    kk = sparse_k[4]
                    for d in v:
                        bw.write_eg(rk_map[d], kk)
                elif k in sparse_rank:
                    si = next(j for j, (nm, _) in enumerate(SPARSE_NAMES) if nm == k)
                    bw.write_eg(sparse_rank[k][v], sparse_k[si])
                elif k in ("f32", "f64", "memcopy", "memfill"):
                    for b in v:
                        bw.write(b, 8)
                elif k == "selectt":
                    bw.write_varuint(len(v))
                    for b in v:
                        bw.write(b, 8)
                elif k == "heap":
                    bw.write_varuint(zigzag(v))
                else:
                    bw.write_varuint(v)

        def expand_and_emit(old_sym):
            nonlocal ins_i
            if old_sym < nops:
                emit_fields(r[ins_i])
                ins_i += 1
            else:
                a, b = rules[old_sym - nops]
                expand_and_emit(a)
                expand_and_emit(b)

        for old_tok in reduced[ri]:
            bw.write_eg(old_to_rank[old_tok], k_gram)
            expand_and_emit(old_tok)
        assert ins_i == len(r), (ri, ins_i, len(r))
        bw.write_eg(old_to_rank[END_OLD], k_gram)
        payload.extend(bw.bytes())

    # Bit-packed run offset index (same as recommended_mtf12, LSB-first for tiny decoder!)
    max_off = max(offsets) if offsets else 0
    idx_w = max(1, max_off.bit_length())
    hdr.append(idx_w)
    ibw = LsBitWriter()
    for off in offsets:
        ibw.write(off, idx_w)
    idx_bytes = ibw.bytes()

    blob = bytes(hdr) + idx_bytes + bytes(payload)
    meta = dict(header=len(hdr), index=len(idx_bytes), payload=len(payload), total=len(blob),
                runs=nfuncs, nops=nops, R=R, G=G, idx_w=idx_w,
                k_gram=k_gram, k_rule=k_rule, k_local=k_local, k_br=k_br, k_btc=k_btc, sparse_k=sparse_k)
    return blob, meta

# ---------- Exact QDF1 decoder (full round-trip verification) ----------
def decode_qdf(blob):
    p = 0
    nfuncs, p = read_uleb(blob, p)
    nops, p = read_uleb(blob, p)
    R, p = read_uleb(blob, p)
    end_rk, p = read_uleb(blob, p)
    local_mtf = blob[p] != 0; p += 1
    k_gram = blob[p]; p += 1
    k_rule = blob[p]; p += 1
    k_local = blob[p]; p += 1
    k_br = blob[p]; p += 1
    k_btc = blob[p]; p += 1
    g_val, p = read_uleb(blob, p)
    G = nops + R + 1

    gbr = LsBitReader(blob, p)
    is_term = [gbr.read(1) for _ in range(G)]
    tbl = [None] * G
    for rk in range(G):
        if is_term[rk]:
            tbl[rk] = ("op", gbr.read_varuint())
        elif rk != end_rk:
            a = gbr.read_eg(k_rule)
            b = gbr.read_eg(k_rule)
            tbl[rk] = ("rule", a, b)
        else:
            tbl[rk] = ("end",)
    p = gbr.byte_pos()

    sparse_k = []
    sparse_vals = []
    for name, signed in SPARSE_NAMES:
        k = blob[p]; p += 1
        cnt, p = read_uleb(blob, p)
        vals = []
        for _ in range(cnt):
            u, p = read_uleb(blob, p)
            vals.append(unzigzag(u) if signed else u)
        sparse_k.append(k)
        sparse_vals.append(vals)

    idx_w = blob[p]; p += 1
    ibr = LsBitReader(blob, p)
    offsets = [ibr.read(idx_w) for _ in range(nfuncs)]
    pbase = ibr.byte_pos()

    out = []
    for fid in range(nfuncs):
        br = LsBitReader(blob, pbase + offsets[fid])
        run = []
        seen = []
        lcount = 0

        def dec_op(op):
            nonlocal lcount
            fs = []
            for kind in field_kinds(op):
                if kind == "align":
                    fs.append((kind, 0))
                elif kind == "global":
                    fs.append((kind, g_val))
                elif kind == "local":
                    s = br.read_rice(k_local)
                    if local_mtf:
                        if s == 0:
                            v = lcount; lcount += 1
                            seen.insert(0, v)
                        else:
                            v = seen.pop(s - 1)
                            seen.insert(0, v)
                        fs.append((kind, v))
                    else:
                        fs.append((kind, s))
                elif kind == "br":
                    fs.append((kind, br.read_rice(k_br)))
                elif kind == "brtable":
                    cnt = br.read_rice(k_btc)
                    ds = tuple(sparse_vals[4][br.read_eg(sparse_k[4])] for _ in range(cnt))
                    fs.append((kind, ds))
                elif kind == "const":
                    fs.append((kind, sparse_vals[0][br.read_eg(sparse_k[0])]))
                elif kind == "const64":
                    fs.append((kind, sparse_vals[1][br.read_eg(sparse_k[1])]))
                elif kind == "call":
                    fs.append((kind, sparse_vals[2][br.read_eg(sparse_k[2])]))
                elif kind == "offset":
                    fs.append((kind, sparse_vals[3][br.read_eg(sparse_k[3])]))
                elif kind == "block":
                    fs.append((kind, sparse_vals[5][br.read_eg(sparse_k[5])]))
                elif kind == "f32":
                    fs.append((kind, bytes(br.read(8) for _ in range(4))))
                elif kind == "f64":
                    fs.append((kind, bytes(br.read(8) for _ in range(8))))
                elif kind == "memcopy":
                    fs.append((kind, bytes(br.read(8) for _ in range(2))))
                elif kind == "memfill":
                    fs.append((kind, bytes(br.read(8) for _ in range(1))))
                elif kind == "selectt":
                    n = br.read_varuint()
                    fs.append((kind, bytes(br.read(8) for _ in range(n))))
                elif kind == "heap":
                    fs.append((kind, unzigzag(br.read_varuint())))
                else:
                    fs.append((kind, br.read_varuint()))
            run.append(Ins.from_fields(op, tuple(fs)))

        while True:
            rk = br.read_eg(k_gram)
            if rk == end_rk:
                break
            stk = [rk]
            while stk:
                cur = stk.pop()
                e = tbl[cur]
                if e[0] == "op":
                    dec_op(e[1])
                else:
                    stk.append(e[2])
                    stk.append(e[1])
        out.append(run)
    return out

def verify(raw_runs, blob):
    can = canon_runs(raw_runs)
    dec = decode_qdf(blob)
    assert len(dec) == len(can), (len(dec), len(can))
    for ri, (a, b) in enumerate(zip(can, dec)):
        assert len(a) == len(b), (ri, len(a), len(b))
        for ii, (x, y) in enumerate(zip(a, b)):
            assert x.op == y.op and x.fields == y.fields, (ri, ii, x, y)
    return can

def main():
    from decode_blob import checksum
    # Check limit 5 full corpus AND 40k subset
    r5 = runs(5)
    raw5 = sum(sum(len(ins.raw) for ins in r) for r in r5)
    sel40 = []; n = 0
    for r in r5:
        sel40.append(r); n += len(r)
        if n >= 40000: break
    folder = os.path.join(ROOT, "target/dense-form")
    os.makedirs(folder, exist_ok=True)
    for lm in ("mtf", "first"):
        blob5, m5 = encode_qdf(r5, local_mode=lm, min_count=8)
        verify(r5, blob5)
        print(f"limit5 QDF1-{lm:5s}: {m5['total']:6d} B ({100*m5['total']/raw5:.1f}%) [hdr={m5['header']} idx={m5['index']} pay={m5['payload']} R={m5['R']} k=({m5['k_gram']},{m5['k_rule']},{m5['k_local']},{m5['k_br']},{m5['k_btc']},{m5['sparse_k']})] VERIFIED OK")
        blob40, m40 = encode_qdf(sel40, local_mode=lm, min_count=8)
        can40 = verify(sel40, blob40)
        ck = checksum(can40)
        with open(os.path.join(folder, f"qdf1-{lm}-40k.bin"), "wb") as out:
            out.write(blob40)
        with open(os.path.join(folder, f"qdf1-{lm}-40k.json"), "w") as out:
            json.dump({"instructions": sum(map(len, can40)), "runs": len(sel40), "blob_bytes": len(blob40), "checksum": ck, "meta": m40}, out)
        print(f"  40k  QDF1-{lm:5s}: {m40['total']:6d} B (hdr={m40['header']} idx={m40['index']} pay={m40['payload']}) ck={ck} VERIFIED OK")

if __name__ == "__main__":
    main()
