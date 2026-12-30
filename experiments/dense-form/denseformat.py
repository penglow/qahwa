"""Exact dense format encoder/decoder. Options pick the compression features."""
from collections import Counter
from model import Ins, field_kinds, encode_fields
from codec import (BitWriter, BitReader, Codebook, StreamCodec, huffman_lengths,
                   write_uleb, read_uleb, zigzag, unzigzag, write_values, read_values)

RAW_KINDS = {"f32", "f64", "selectt", "memcopy", "memfill", "type", "func", "table", "mem", "data", "heap"}
FIELD_ORDER = ["local", "global", "const", "const64", "call", "offset", "br", "brtable", "block", "align"]

class Options:
    def __init__(self, **kw):
        self.opcode_groups = 0          # 0 or K (16, 32), includes start context 0
        self.local_mode = "raw"         # raw | first_mtf
        self.local_ctx = 1
        self.const_mode = "global"      # global | split | dict | recency
        self.const_dict_k = 64
        self.const_recency_new = "codebook"  # codebook | bucket | fixed32
        self.const64_mode = "global"
        self.call_mode = "global"       # global | recency
        self.call_recency_new = "codebook"  # codebook | fixed
        self.offset_mode = "global"     # global | recency
        self.offset_ctx = 1
        self.offset_recency_new = "codebook"  # codebook | bucket
        self.br_ctx = 1
        self.block_ctx = 1
        self.align_keep = True
        self.grammar = None             # None or dict(mode='ops'|'all'|'keep', keep=set(), ...)
        self.tee_expand = False
        self.max_bits = 15
        self.index_mode = '3'  # '3' fixed 3-byte offsets, 'bit' packed offsets
        for k, v in kw.items(): setattr(self, k, v)
    def __repr__(self):
        return "Options(%s)" % ", ".join("%s=%r" % (k, v) for k, v in sorted(self.__dict__.items()))

# ---------- canonicalization ----------
def canonicalize(runs, opts):
    out = []
    for run in runs:
        cur = []
        if opts.tee_expand:
            for ins in run:
                if ins.op == 0x22:
                    v = ins.fields[0][1]
                    cur.append(Ins.from_fields(0x21, (("local", v),)))
                    cur.append(Ins.from_fields(0x20, (("local", v),)))
                else:
                    cur.append(ins)
        else:
            cur = list(run)
        # local first-use renumbering
        lmap = {}
        newrun = []
        for ins in cur:
            if not ins.fields:
                newrun.append(ins); continue
            fs = []
            for k, v in ins.fields:
                if k == "local" and opts.local_mode == "first_mtf":
                    if v not in lmap: lmap[v] = len(lmap)
                    v = lmap[v]
                if k == "align" and not opts.align_keep:
                    v = 0
                fs.append((k, v))
            newrun.append(Ins.from_fields(ins.op, tuple(fs)) if fs != list(ins.fields) else ins)
        out.append(newrun)
    return out

# ---------- opcode / symbol group clustering ----------
def entropy_bits(c):
    t = sum(c.values())
    if t == 0: return 0.0
    return sum(-n * __import__("math").log2(n / t) for n in c.values())

def cluster_symbols(seqs, k):
    """Assign symbols seen in seqs (opcode ints) to k groups (0..k-1), plus reserve group 0 for start?
    Here we return mapping symbol -> group in 1..k-1, with at most k-1 opcode clusters."""
    trans = {}
    counts = Counter()
    for s in seqs:
        for i in range(len(s) - 1):
            a, b = s[i], s[i + 1]
            trans.setdefault(a, Counter())[b] += 1
            counts[a] += 1
    syms = sorted(trans)
    # every symbol with no outgoing still may need a group; put only symbols occurring as prev
    if len(syms) <= k - 1:
        return {s: i + 1 for i, s in enumerate(syms)}
    # agglomerative clustering minimizing total conditional entropy bits
    active = {}
    ver = {}
    for s in syms:
        active[s] = {s: trans[s]}
        ver[s] = 0
    # heap of (delta_bits, a, b, va, vb); cluster named by min member id
    import heapq
    def hsum(d): return entropy_bits(d)
    def pair_delta(da, db):
        m = Counter(da); m.update(db)
        return hsum(m) - hsum(da) - hsum(db)
    heap = []
    keys = sorted(active)
    for i, a in enumerate(keys):
        for b in keys[i + 1:]:
            heapq.heappush(heap, (pair_delta(active[a][a] if isinstance(active[a], dict) else active[a], active[b]), a, b, 0, 0))
    # simpler cluster state: active[c] = (dist Counter, members list, ver)
    active = {s: (Counter(trans[s]), [s], 0) for s in syms}
    heap = []
    for i, a in enumerate(syms):
        for b in syms[i + 1:]:
            heapq.heappush(heap, (pair_delta(active[a][0], active[b][0]), a, b, 0, 0))
    while len(active) > k - 1 and heap:
        cost, a, b, va, vb = heapq.heappop(heap)
        if a not in active or b not in active: continue
        if active[a][2] != va or active[b][2] != vb: continue
        da, ma, _ = active[a]; db, mb, _ = active[b]
        m = Counter(da); m.update(db)
        keep, drop = (a, b) if a < b else (b, a)
        dm, mm, _ = active[drop]
        dk, mk, _ = active[keep]
        nm = mk + mm
        upp = Counter(dk); upp.update(dm)
        ver[keep] += 1
        active[keep] = (upp, nm, ver[keep])
        del active[drop]
        # push edges from keep to others
        for other in active:
            if other == keep: continue
            d_o, _, v_o = active[other]
            c = pair_delta(upp, d_o)
            heapq.heappush(heap, (c, keep, other, ver[keep], v_o))
    # groups 1..k-1
    mp = {}
    for gi, (rep, (_, members, _)) in enumerate(sorted(active.items())):
        for m in members: mp[m] = gi + 1
    # symbols not seen as prev don't need context after them? decoder needs group for all opcode indices; set 0? Use group 1 for unseen? They never appear before another opcode except at end where END uses their group! END code after last opcode uses context group(last opcode); every used opcode can be last; trans may miss last occurrences. Need every opcode have group. Add symbols not in trans map to nearest/first group or include counts. Fix: include all symbols from seqs.
    return mp

def cluster_opcodes(seqs_with_end, k):
    """seqs include opcodes only; ensure every opcode maps to 1..k-1; group0 is start."""
    allops = set()
    for s in seqs_with_end:
        allops.update(s)
    trans = {}
    for s in seqs_with_end:
        for i in range(len(s)):
            a = s[i]
            if a not in trans: trans[a] = Counter()
            if i + 1 < len(s): trans[a][s[i + 1]] += 1
    # add fake transitions to distinct sentinel? Use self count 1 to keep symbol in clustering
    for a in allops:
        if a not in trans: trans[a] = Counter()
        if not trans[a]: trans[a][("END",)] += 1
    syms = sorted(trans)
    if len(syms) <= k - 1:
        return {s: i + 1 for i, s in enumerate(syms)}
    active = {s: (trans[s], [s], 0) for s in syms}
    def hsum(d): return entropy_bits(d)
    def pair_delta(da, db):
        m = Counter(da); m.update(db)
        return hsum(m) - hsum(da) - hsum(db)
    import heapq
    heap = []
    for i, a in enumerate(syms):
        for b in syms[i + 1:]:
            heapq.heappush(heap, (pair_delta(active[a][0], active[b][0]), a, b, 0, 0))
    while len(active) > k - 1 and heap:
        cost, a, b, va, vb = heapq.heappop(heap)
        if a not in active or b not in active: continue
        if active[a][2] != va or active[b][2] != vb: continue
        keep, drop = (a, b) if a < b else (b, a)
        da, ma, _ = active[keep]; db, mb, _ = active[drop]
        m = Counter(da); m.update(db)
        nv = active[keep][2] + 1
        active[keep] = (m, ma + mb, nv)
        del active[drop]
        for other in active:
            if other == keep: continue
            heapq.heappush(heap, (pair_delta(m, active[other][0]), keep, other, nv, active[other][2]))
    mp = {}
    for gi, (rep, (_, members, _)) in enumerate(sorted(active.items())):
        for m in members: mp[m] = gi + 1
    return mp

# ---------- field codecs ----------
class SimpleCodec:
    def __init__(self, stream, ctx_fn=None):
        self.stream = stream; self.ctx_fn = ctx_fn or (lambda op: 0)
    def table(self, out): self.stream.write_table(out)
    def start(self): return None
    def enc(self, bw, v, op, state):
        self.stream.write_sym(bw, self.stream.index_of[v], self.ctx_fn(op))
    def dec(self, br, op, state):
        i = self.stream.read_sym(br, self.ctx_fn(op))
        return self.stream.value_of[i]
    def __repr__(self): return "Simple"

def dense_n(occ_by_run, valfn, minn=0):
    vals = [valfn(v) for run in occ_by_run for _, v in run]
    return max(vals) + 1 if vals else minn

def build_simple(opts, occ_by_run, dense=True, n=None, nctx=1, ctx_fn=None, max_bits=15, fixed_values=None):
    ctx_fn = ctx_fn or (lambda op: 0)
    counts = [Counter() for _ in range(nctx)]
    if dense:
        if fixed_values is not None:
            n = len(fixed_values)
            idx = lambda v: v
        else:
            idx = lambda v: v
            if n is None:
                n = max((v for run in occ_by_run for _, v in run), default=-1) + 1
        for run in occ_by_run:
            for op, v in run:
                counts[ctx_fn(op)][v] += 1
        stream = StreamCodec.build(n, counts, dense=True, max_bits=max_bits)
    else:
        if fixed_values is not None:
            values = sorted(fixed_values)
        else:
            vs = set()
            for run in occ_by_run:
                for _, v in run: vs.add(v)
            values = sorted(vs)
        for run in occ_by_run:
            for op, v in run:
                counts[ctx_fn(op)][v] += 1
        stream = StreamCodec.build(values, counts, dense=False, max_bits=max_bits)
    return SimpleCodec(stream, ctx_fn)

def read_simple(data, pos, dense, nctx, ctx_fn=None, max_bits=15):
    stream, pos = StreamCodec.read_table(data, pos, dense, nctx)
    return SimpleCodec(stream, ctx_fn), pos

class FirstMtfLocal:
    def __init__(self, stream, ctx_fn):
        self.stream = stream; self.ctx_fn = ctx_fn
    def table(self, out): self.stream.write_table(out)
    def start(self): return []
    def enc(self, bw, v, op, seen):
        ctx = self.ctx_fn(op)
        if v in seen:
            r = seen.index(v)
            seen.pop(r); seen.insert(0, v)
            self.stream.write_sym(bw, r + 1, ctx)
        else:
            if v != len(seen):
                raise AssertionError("first-use local order %d seen %r" % (v, seen))
            seen.insert(0, v)
            self.stream.write_sym(bw, 0, ctx)
    def dec(self, br, op, seen):
        ctx = self.ctx_fn(op)
        s = self.stream.read_sym(br, ctx)
        if s == 0:
            v = len(seen); seen.insert(0, v); return v
        r = s - 1
        if r >= len(seen): raise ValueError("bad local rank")
        v = seen[r]; seen.pop(r); seen.insert(0, v)
        return v

def build_first_mtf(opts, occ_by_run, nctx, ctx_fn):
    counts = [Counter() for _ in range(nctx)]
    maxsym = 0
    for run in occ_by_run:
        seen = []
        for op, v in run:
            ctx = ctx_fn(op)
            if v in seen:
                r = seen.index(v); seen.pop(r); seen.insert(0, v); s = r + 1
            else:
                if v != len(seen): raise AssertionError("canonical local order")
                seen.insert(0, v); s = 0
            counts[ctx][s] += 1
            if s > maxsym: maxsym = s
    n = maxsym + 1 if any(any(c.values()) for c in counts) else 0
    stream = StreamCodec.build(n, counts, dense=True, max_bits=opts.max_bits)
    return FirstMtfLocal(stream, ctx_fn)

def read_first_mtf(data, pos, nctx, ctx_fn):
    stream, pos = StreamCodec.read_table(data, pos, True, nctx)
    return FirstMtfLocal(stream, ctx_fn), pos

# value coders used by recency/dict
class ValueCodebook:
    def __init__(self, stream): self.stream = stream
    def table(self, out): self.stream.write_table(out)
    def enc(self, bw, v, op, state): self.stream.write_sym(bw, self.stream.index_of[v], 0)
    def dec(self, br, op, state):
        return self.stream.value_of[self.stream.read_sym(br, 0)]

class FixedBits:
    def __init__(self, width, signed=False): self.width = width; self.signed = signed
    def table(self, out): write_uleb(out, self.width); out.append(1 if self.signed else 0)
    def enc(self, bw, v, op, state):
        z = zigzag(v) if self.signed else v
        bw.write(z, self.width)
    def dec(self, br, op, state):
        z = br.read(self.width)
        return unzigzag(z) if self.signed else z

class BucketCoder:
    def __init__(self, classes_stream): self.stream = classes_stream  # dense 33 classes
    def table(self, out): self.stream.write_table(out)
    def enc(self, bw, v, op, state):
        z = zigzag(v); k = z.bit_length()
        self.stream.write_sym(bw, k, 0)
        if k > 1: bw.write(z & ((1 << (k - 1)) - 1), k - 1)
    def dec(self, br, op, state):
        k = self.stream.read_sym(br, 0)
        if k == 0: z = 0
        else:
            rest = br.read(k - 1) if k > 1 else 0
            z = (1 << (k - 1)) | rest
        return unzigzag(z)

def build_new_coder(kind, opts, new_occ_by_run, newmode):
    occ_flat = [(op, v) for run in new_occ_by_run for op, v in run]
    if newmode == "codebook":
        stream = None
        # sparse for const/call/offset/const64
        return build_simple(opts, new_occ_by_run, dense=False, nctx=1)
    if newmode == "bucket":
        counts = Counter()
        for op, v in occ_flat:
            counts[zigzag(v).bit_length()] += 1
        stream = StreamCodec.build(33, [counts], dense=True, max_bits=opts.max_bits)
        return BucketCoder(stream)
    if newmode == "fixed":
        mx = max((v for _, v in occ_flat), default=0)
        width = max(1, mx.bit_length())
        return FixedBits(width, signed=False)
    if newmode == "fixed32":
        return FixedBits(32, signed=True)
    raise ValueError(newmode)

def read_new_coder(data, pos, newmode):
    if newmode == "codebook":
        stream, pos = StreamCodec.read_table(data, pos, False, 1)
        return ValueCodebook(stream), pos
    if newmode == "bucket":
        stream, pos = StreamCodec.read_table(data, pos, True, 1)
        return BucketCoder(stream), pos
    if newmode in ("fixed", "fixed32"):
        width, pos = read_uleb(data, pos)
        signed = data[pos]; pos += 1
        return FixedBits(width, bool(signed)), pos
    raise ValueError(newmode)

def collect_new_occ(occ_by_run):
    new_runs = []
    for run in occ_by_run:
        seen = []; nr = []
        for op, v in run:
            if v in seen:
                r = seen.index(v); seen.pop(r); seen.insert(0, v)
            else:
                seen.insert(0, v); nr.append((op, v))
        new_runs.append(nr)
    return new_runs

class RecencyCodec:
    def __init__(self, rank_stream, newcoder, ctx_fn):
        self.rank = rank_stream; self.newc = newcoder; self.ctx_fn = ctx_fn
    def table(self, out):
        self.rank.write_table(out); self.newc.table(out)
    def start(self): return []
    def enc(self, bw, v, op, seen):
        ctx = self.ctx_fn(op)
        if v in seen:
            r = seen.index(v); seen.pop(r); seen.insert(0, v)
            self.rank.write_sym(bw, r + 1, ctx)
        else:
            self.rank.write_sym(bw, 0, ctx)
            self.newc.enc(bw, v, op, None)
            seen.insert(0, v)
    def dec(self, br, op, seen):
        ctx = self.ctx_fn(op)
        s = self.rank.read_sym(br, ctx)
        if s == 0:
            v = self.newc.dec(br, op, None)
            seen.insert(0, v); return v
        r = s - 1
        if r >= len(seen): raise ValueError("bad rank")
        v = seen[r]; seen.pop(r); seen.insert(0, v)
        return v

def build_recency(opts, occ_by_run, nctx, ctx_fn, newmode):
    counts = [Counter() for _ in range(nctx)]
    maxsym = 0
    new_runs = []
    for run in occ_by_run:
        seen = []; nr = []
        for op, v in run:
            ctx = ctx_fn(op)
            if v in seen:
                r = seen.index(v); seen.pop(r); seen.insert(0, v); s = r + 1
            else:
                seen.insert(0, v); s = 0; nr.append((op, v))
            counts[ctx][s] += 1
            if s > maxsym: maxsym = s
        new_runs.append(nr)
    n = maxsym + 1 if any(any(c.values()) for c in counts) else 0
    rank = StreamCodec.build(n, counts, dense=True, max_bits=opts.max_bits)
    newc = build_new_coder("x", opts, new_runs, newmode)
    return RecencyCodec(rank, newc, ctx_fn)

def read_recency(data, pos, nctx, ctx_fn, newmode):
    stream, pos = StreamCodec.read_table(data, pos, True, nctx)
    newc, pos = read_new_coder(data, pos, newmode)
    return RecencyCodec(stream, newc, ctx_fn), pos

class SplitConstCodec:
    def __init__(self, flag, small, large):
        self.flag = flag; self.small = small; self.large = large
    def table(self, out):
        self.flag.write_table(out); self.small.write_table(out); self.large.write_table(out)
    def start(self): return None
    def enc(self, bw, v, op, state):
        if -64 <= v <= 63:
            self.flag.write_sym(bw, 0, 0); self.small.write_sym(bw, v + 64, 0)
        else:
            self.flag.write_sym(bw, 1, 0); self.large.write_sym(bw, self.large.index_of[v], 0)
    def dec(self, br, op, state):
        f = self.flag.read_sym(br, 0)
        if f == 0: return self.small.read_sym(br, 0) - 64
        return self.large.value_of[self.large.read_sym(br, 0)]

def build_split_const(opts, occ_by_run):
    fc = Counter(); sc = Counter(); lc = Counter(); lvals = set()
    for run in occ_by_run:
        for op, v in run:
            if -64 <= v <= 63: fc[0] += 1; sc[v + 64] += 1
            else: fc[1] += 1; lc[v] += 1; lvals.add(v)
    flag = StreamCodec.build(2, [fc], dense=True, max_bits=opts.max_bits)
    # small dense 128 (0..127)
    small = StreamCodec.build(128, [sc], dense=True, max_bits=opts.max_bits)
    vals = sorted(lvals)
    large = StreamCodec.build(vals, [lc], dense=False, max_bits=opts.max_bits)
    return SplitConstCodec(flag, small, large)

def read_split_const(data, pos, opts):
    flag, pos = StreamCodec.read_table(data, pos, True, 1)
    small, pos = StreamCodec.read_table(data, pos, True, 1)
    large, pos = StreamCodec.read_table(data, pos, False, 1)
    return SplitConstCodec(flag, small, large), pos

class DictConstCodec:
    def __init__(self, values, dictmap, main, classes, K):
        self.values = values; self.dictmap = dictmap; self.main = main; self.classes = classes; self.K = K
    def table(self, out):
        write_values(out, self.values)
        self.main.write_table(out); self.classes.write_table(out)
    def start(self): return None
    def enc(self, bw, v, op, state):
        if v in self.dictmap:
            self.main.write_sym(bw, self.dictmap[v], 0)
        else:
            self.main.write_sym(bw, self.K, 0)
            z = zigzag(v); k = z.bit_length()
            self.classes.write_sym(bw, k, 0)
            if k > 1: bw.write(z & ((1 << (k - 1)) - 1), k - 1)
    def dec(self, br, op, state):
        s = self.main.read_sym(br, 0)
        if s < self.K: return self.values[s]
        k = self.classes.read_sym(br, 0)
        if k == 0: z = 0
        else:
            rest = br.read(k - 1) if k > 1 else 0
            z = (1 << (k - 1)) | rest
        return unzigzag(z)

def build_dict_const(opts, occ_by_run):
    counts = Counter()
    for run in occ_by_run:
        for op, v in run: counts[v] += 1
    top = sorted(counts, key=lambda v: (-counts[v], v))[:opts.const_dict_k]
    values = sorted(top)
    mp = {v: i for i, v in enumerate(values)}
    K = len(values)
    mainc = Counter(); classc = Counter()
    for run in occ_by_run:
        for op, v in run:
            if v in mp: mainc[mp[v]] += 1
            else:
                mainc[K] += 1
                classc[zigzag(v).bit_length()] += 1
    main = StreamCodec.build(K + 1, [mainc], dense=True, max_bits=opts.max_bits)
    classes = StreamCodec.build(33, [classc], dense=True, max_bits=opts.max_bits)
    return DictConstCodec(values, mp, main, classes, K)

def read_dict_const(data, pos, opts):
    values, pos = read_values(data, pos)
    main, pos = StreamCodec.read_table(data, pos, True, 1)
    classes, pos = StreamCodec.read_table(data, pos, True, 1)
    K = len(values)
    return DictConstCodec(values, {v: i for i, v in enumerate(values)}, main, classes, K), pos

class BrtableCodec:
    def __init__(self, count_stream, depth_stream): self.c = count_stream; self.d = depth_stream
    def table(self, out): self.c.write_table(out); self.d.write_table(out)
    def start(self): return None
    def enc(self, bw, v, op, state):
        self.c.write_sym(bw, len(v), 0)
        for x in v: self.d.write_sym(bw, self.d.index_of[x], 0)
    def dec(self, br, op, state):
        n = self.c.read_sym(br, 0)
        return tuple(self.d.value_of[self.d.read_sym(br, 0)] for _ in range(n))

def build_brtable(opts, occ_by_run):
    cc = Counter(); dc = Counter()
    for run in occ_by_run:
        for op, v in run:
            cc[len(v)] += 1
            for x in v: dc[x] += 1
    n = max(cc, default=-1) + 1
    cstream = StreamCodec.build(n, [cc], dense=True, max_bits=opts.max_bits)
    vals = sorted(dc)
    dstream = StreamCodec.build(vals, [dc], dense=False, max_bits=opts.max_bits)
    return BrtableCodec(cstream, dstream)

def read_brtable(data, pos, opts):
    c, pos = StreamCodec.read_table(data, pos, True, 1)
    d, pos = StreamCodec.read_table(data, pos, False, 1)
    return BrtableCodec(c, d), pos

# ---------- grammar ----------
def repair(seqs, min_count=4, batch=400, max_rules=6000, max_rounds=200):
    rules = []
    seqs = [list(s) for s in seqs]
    nxt = max((max(s, default=0) for s in seqs), default=0) + 1
    for _ in range(max_rounds):
        pc = Counter()
        for s in seqs:
            prev = None
            for i in range(len(s) - 1):
                p = (s[i], s[i + 1])
                if p == prev:
                    prev = None; continue
                pc[p] += 1; prev = p
        cand = []
        used = set()
        for p, n in pc.most_common():
            if n < min_count or len(cand) >= batch: break
            if p[0] in used or p[1] in used: continue
            used.add(p[0]); used.add(p[1]); cand.append((p, n))
        if not cand: break
        newmap = {}
        for p, n in cand:
            if len(rules) >= max_rules: break
            newmap[p] = nxt; rules.append(p); nxt += 1
        if not newmap: break
        for k, s in enumerate(seqs):
            out = []; i = 0; L = len(s)
            while i < L:
                if i + 1 < L and (s[i], s[i + 1]) in newmap:
                    out.append(newmap[(s[i], s[i + 1])]); i += 2
                else:
                    out.append(s[i]); i += 1
            seqs[k] = out
    return rules, seqs

# ---------- main format ----------
class DenseFormat:
    def __init__(self, opts):
        self.opts = opts
        self.header = b""
        self.index = []
        self.payload = b""

    # ----- helpers -----
    def _ctxs(self):
        o = self.opts
        local_ctx = (lambda op: {0x20: 0, 0x21: 1, 0x22: 2}.get(op, 0)) if o.local_ctx == 3 else (lambda op: 0)
        br_ctx = (lambda op: {0xc: 0, 0xd: 1, 0xd5: 2, 0xd6: 3}.get(op, 0)) if o.br_ctx == 4 else (lambda op: 0)
        block_ctx = (lambda op: {2: 0, 3: 1, 4: 2}.get(op, 0)) if o.block_ctx == 3 else (lambda op: 0)
        offset_ctx = (lambda op: 0 if 0x28 <= op <= 0x35 else 1) if o.offset_ctx == 2 else (lambda op: 0)
        return local_ctx, br_ctx, block_ctx, offset_ctx

    def _token_spec(self, opts):
        g = opts.grammar
        if not g: return None
        mode = g.get("mode", "ops")
        if mode == "ops":
            keep = set()
        elif mode == "all":
            keep = None  # all stored field kinds
        elif mode == "keep":
            keep = set(g.get("keep", ()))
        else:
            raise ValueError(mode)
        return mode, keep

    def _fixed_for(self, ins, keep):
        if keep is None: return {k: v for k, v in ins.fields}
        return {k: v for k, v in ins.fields if k in keep}

    def build(self, runs):
        o = self.opts
        runs = canonicalize(runs, o)
        self.runs = runs
        N = len(runs)
        local_ctx, br_ctx, block_ctx, offset_ctx = self._ctxs()
        # opcode list
        opcodes = sorted({ins.op for r in runs for ins in r})
        self.opcodes = opcodes
        op_index = {op: i for i, op in enumerate(opcodes)}
        # grammar prep
        tspec = self._token_spec(o)
        self.grammar = None
        if tspec:
            mode, keep = tspec
            if mode == "ops":
                # base token id = opcode index in opcodes
                base_tokens = [("op", op) for op in opcodes]
                base_map = {("op", op): i for i, op in enumerate(opcodes)}
            else:
                keys = set()
                for r in runs:
                    for ins in r:
                        keys.add((ins.op, tuple((k, v) for k, v in ins.fields if (keep is None or k in keep))))
                keys = sorted(keys, key=lambda x: (x[0], repr(x[1])))
                base_tokens = []
                for op, fs in keys:
                    base_tokens.append(("key", op, dict(fs)))
                base_map = {}
                for i, (op, fs) in enumerate(keys):
                    base_map[(op, fs)] = i
            B = len(base_tokens)
            seqs = []
            for r in runs:
                s = []
                for ins in r:
                    if mode == "ops":
                        s.append(op_index[ins.op])
                    else:
                        fs = tuple((k, v) for k, v in ins.fields if (keep is None or k in keep))
                        s.append(base_map[(ins.op, fs)])
                seqs.append(s)
            g = o.grammar
            rules, reduced = repair(seqs, min_count=g.get("min_count", 4), batch=g.get("batch", 400),
                                    max_rules=g.get("max_rules", 6000), max_rounds=g.get("max_rounds", 200))
            R = len(rules)
            END = B + R
            # frequencies for grammar symbol codebook: final tokens + END + rule components
            cnt = Counter()
            for s in reduced:
                for x in s: cnt[x] += 1
                cnt[END] += 1
            for a, b in rules:
                cnt[a] += 1; cnt[b] += 1
            # grammar codebook single context (dense symbol ids 0..END)
            weights = [cnt.get(i, 0) for i in range(END + 1)]
            cb = Codebook.from_weights(weights, o.max_bits)
            self.grammar = {
                "mode": mode, "keep": keep, "base_tokens": base_tokens, "base_map": base_map,
                "rules": rules, "reduced": reduced, "END": END, "cb": cb, "B": B, "R": R,
            }
            # fixed fields per token id for holes logic
            self.token_fixed = []
            for t in base_tokens:
                if t[0] == "op": self.token_fixed.append({})
                else: self.token_fixed.append(t[2])
        else:
            self.token_fixed = [{} for _ in range(len(opcodes))]
        # decide which kinds are fixed in token (so not coded in immediate streams)
        self.grammar_fields_fixed = None
        if tspec:
            mode, keep = tspec
            if mode == "all":
                # all stored fields fixed, except dropped align
                def is_fixed(kind): return not (kind == "align" and not o.align_keep)
                self.grammar_fields_fixed = is_fixed
            elif mode == "keep":
                def is_fixed(kind): return kind in keep
                self.grammar_fields_fixed = is_fixed
            else:
                self.grammar_fields_fixed = lambda kind: False
        # collect occurrences per field kind per run (only fields coded in immediate stream)
        occ = {k: [] for k in FIELD_ORDER}
        for r in runs:
            per = {k: [] for k in FIELD_ORDER}
            for ins in r:
                for kind, v in ins.fields:
                    if kind in RAW_KINDS: continue
                    if kind == "align" and not o.align_keep: continue
                    if self.grammar_fields_fixed and self.grammar_fields_fixed(kind):
                        continue
                    per[kind].append((ins.op, v))
            for k in FIELD_ORDER: occ[k].append(per[k])
        # build codecs
        fc = {}
        # local
        if o.local_mode == "first_mtf":
            fc["local"] = build_first_mtf(o, occ["local"], o.local_ctx, local_ctx)
        else:
            fc["local"] = build_simple(o, occ["local"], dense=True, nctx=o.local_ctx, ctx_fn=local_ctx, max_bits=o.max_bits)
        fc["global"] = build_simple(o, occ["global"], dense=True, nctx=1, max_bits=o.max_bits)
        # const
        if o.const_mode == "global":
            fc["const"] = build_simple(o, occ["const"], dense=False, nctx=1, max_bits=o.max_bits)
        elif o.const_mode == "split":
            fc["const"] = build_split_const(o, occ["const"])
        elif o.const_mode == "dict":
            fc["const"] = build_dict_const(o, occ["const"])
        elif o.const_mode == "recency":
            fc["const"] = build_recency(o, occ["const"], 1, lambda op: 0, o.const_recency_new)
        else: raise ValueError(o.const_mode)
        fc["const64"] = build_simple(o, occ["const64"], dense=False, nctx=1, max_bits=o.max_bits)
        # call
        if o.call_mode == "global":
            fc["call"] = build_simple(o, occ["call"], dense=False, nctx=1, max_bits=o.max_bits)
        elif o.call_mode == "recency":
            fc["call"] = build_recency(o, occ["call"], 1, lambda op: 0, o.call_recency_new)
        else: raise ValueError(o.call_mode)
        # offset
        if o.offset_mode == "global":
            fc["offset"] = build_simple(o, occ["offset"], dense=False, nctx=o.offset_ctx, ctx_fn=offset_ctx, max_bits=o.max_bits)
        elif o.offset_mode == "recency":
            fc["offset"] = build_recency(o, occ["offset"], o.offset_ctx, offset_ctx, o.offset_recency_new)
        else: raise ValueError(o.offset_mode)
        fc["br"] = build_simple(o, occ["br"], dense=True, nctx=o.br_ctx, ctx_fn=br_ctx, max_bits=o.max_bits)
        fc["brtable"] = build_brtable(o, occ["brtable"])
        fc["block"] = build_simple(o, occ["block"], dense=False, nctx=o.block_ctx, ctx_fn=block_ctx, max_bits=o.max_bits)
        if o.align_keep:
            fc["align"] = build_simple(o, occ["align"], dense=True, nctx=1, max_bits=o.max_bits)
        else:
            fc["align"] = None
        self.fc = fc
        # opcode group map for non-grammar
        self.group_map = None
        if not tspec and o.opcode_groups and o.opcode_groups > 1:
            K = o.opcode_groups
            seqs = [[ins.op for ins in r] for r in runs]
            mp = cluster_opcodes(seqs, K)
            # map opcode -> group; ensure every opcode in opcodes
            for op in opcodes:
                if op not in mp: mp[op] = 1
            self.group_map = [mp[op] for op in opcodes]
            nctx = K
        else:
            nctx = 1
        # build opcode/grammar codebook
        if not tspec:
            # count transitions per context incl END as symbol len(opcodes)
            END = len(opcodes)
            counts = [Counter() for _ in range(nctx)]
            for r in runs:
                prev_ctx = 0
                for ins in r:
                    idx = op_index[ins.op]
                    counts[prev_ctx][idx] += 1
                    if nctx > 1:
                        prev_ctx = self.group_map[idx]
                counts[prev_ctx][END] += 1
            # dense n = len(opcodes)+1 symbols (END index)
            self.opcode_stream = StreamCodec.build(END + 1, counts, dense=True, max_bits=o.max_bits)
        else:
            self.opcode_stream = None
        # ---- serialize header ----
        h = bytearray()
        write_uleb(h, N)
        write_uleb(h, len(opcodes))
        if opcodes:
            write_uleb(h, zigzag(opcodes[0]))
            prev = opcodes[0]
            for x in opcodes[1:]: write_uleb(h, x - prev); prev = x
        # group map packed 4/5 bits if present
        if self.group_map is not None:
            K = o.opcode_groups
            bits = max(1, (K - 1).bit_length())
            self.group_bits = bits
            acc = 0; nb = 0
            for g in self.group_map:
                acc = (acc << bits) | g; nb += bits
                while nb >= 8:
                    nb -= 8; h.append((acc >> nb) & 255); acc &= (1 << nb) - 1
            if nb: h.append((acc << (8 - nb)) & 255)
        else:
            self.group_bits = 0
        if tspec:
            # token table
            mode, keep = tspec
            B = self.grammar["B"]
            if mode == "ops":
                pass  # base = opcode list
            else:
                write_uleb(h, B)
                for t in self.grammar["base_tokens"]:
                    if t[0] == "op":
                        write_uleb(h, op_index[t[1]]); continue
                    _, op, fixed = t
                    write_uleb(h, op_index[op])
                    for kind in field_kinds(op):
                        if kind in fixed:
                            self._write_token_value(h, kind, fixed[kind])
            R = self.grammar["R"]
            write_uleb(h, R)
            # grammar codebook dense B+R+1
            temp = bytearray()
            write_uleb(temp, B + R + 1)
            from codec import table_nibbles
            table_nibbles(temp, self.grammar["cb"].lengths)
            h += temp
            # rule bits using grammar cb
            bw = BitWriter()
            for a, b in self.grammar["rules"]:
                self.grammar["cb"].write(bw, a); self.grammar["cb"].write(bw, b)
            rb = bw.bytes()
            self.rule_bytes = rb
            h += rb
        else:
            self.opcode_stream.write_table(h)
        # immediate codec tables
        for k in FIELD_ORDER:
            codec = self.fc[k]
            if codec is None: continue
            codec.table(h)
        self.header = bytes(h)
        # ---- encode payload ----
        payload = bytearray()
        index = [0]
        for ri, r in enumerate(runs):
            bw = BitWriter()
            if tspec:
                # reduce corresponding seq already in self.grammar['reduced']
                red = self.grammar["reduced"][ri]
                cb = self.grammar["cb"]
                for x in red: cb.write(bw, x)
                cb.write(bw, self.grammar["END"])
                # expanded base tokens for immediate phase = original instruction list
                token_seq = None
            else:
                END = len(opcodes)
                prev_ctx = 0
                for ins in r:
                    idx = op_index[ins.op]
                    self.opcode_stream.write_sym(bw, idx, prev_ctx)
                    if nctx > 1: prev_ctx = self.group_map[idx]
                self.opcode_stream.write_sym(bw, END, prev_ctx)
                token_seq = None
            # states per field
            states = {}
            for k in FIELD_ORDER:
                if self.fc[k] is not None: states[k] = self.fc[k].start()
            # immediate fields in original order
            for ins in r:
                for kind, v in ins.fields:
                    if kind in RAW_KINDS:
                        self._write_raw(bw, kind, v); continue
                    if kind == "align" and not o.align_keep: continue
                    if self.grammar_fields_fixed and self.grammar_fields_fixed(kind): continue
                    self.fc[kind].enc(bw, v, ins.op, states[kind])
            payload += bw.bytes()
            index.append(len(payload))
        self.payload = bytes(payload)
        self.index = index
        if self.opts.index_mode == 'bit':
            # store N offsets (not the final length); width byte at end of header
            n = len(index) - 1
            width = max(1, (len(self.payload) - 1).bit_length()) if self.payload else 1
            ib = BitWriter()
            for x in index[:n]: ib.write(x, width)
            self.index_width = width
            self.index_bytes = ib.bytes()
            self.header = self.header + bytes([width])
        else:
            self.index_width = 0
            self.index_bytes = b"".join(int_to_3(x) for x in index)
        return self.total_size()

    def _write_token_value(self, out, kind, v):
        if kind == "brtable":
            write_uleb(out, len(v))
            for x in v: write_uleb(out, zigzag(x))
        elif kind in ("f32", "f64", "selectt", "memcopy", "memfill"):
            write_uleb(out, len(v)); out += v
        else:
            write_uleb(out, zigzag(v))

    def _read_token_value(self, data, pos, kind):
        if kind == "brtable":
            n, pos = read_uleb(data, pos); vals = []
            for _ in range(n):
                z, pos = read_uleb(data, pos); vals.append(unzigzag(z))
            return tuple(vals), pos
        if kind in ("f32", "f64", "selectt", "memcopy", "memfill"):
            n, pos = read_uleb(data, pos); return bytes(data[pos:pos + n]), pos + n
        z, pos = read_uleb(data, pos); return unzigzag(z), pos

    def _write_raw(self, bw, kind, v):
        if kind == "f32": 
            for b in v: bw.write(b, 8)
        elif kind == "f64" or kind == "memcopy":
            for b in v: bw.write(b, 8)
        elif kind == "memfill":
            for b in v: bw.write(b, 8)
        elif kind == "selectt":
            self._write_varuint(bw, len(v))
            for b in v: bw.write(b, 8)
        elif kind == "heap":
            self._write_varuint(bw, zigzag(v))
        else:
            self._write_varuint(bw, v)

    def _write_varuint(self, bw, v):
        while True:
            b = v & 127; v >>= 7
            bw.write(b | (128 if v else 0), 8)
            if not v: break

    def _read_varuint(self, br):
        r = 0; s = 0
        while True:
            b = br.read(8); r |= (b & 127) << s; s += 7
            if b < 128: return r

    def _read_raw(self, br, kind):
        if kind in ("f32", "f64", "memcopy", "memfill"):
            lens = {"f32": 4, "f64": 8, "memcopy": 2, "memfill": 1}
            return bytes(br.read(8) for _ in range(lens[kind]))
        if kind == "selectt":
            n = self._read_varuint(br); return bytes(br.read(8) for _ in range(n))
        if kind == "heap":
            return unzigzag(self._read_varuint(br))
        return self._read_varuint(br)

    def total_size(self):
        if self.opts.index_mode == 'bit':
            return len(self.header) + len(self.index_bytes) + len(self.payload)
        return len(self.header) + 3 * len(self.index) + len(self.payload)

    def breakdown(self):
        ib = len(self.index_bytes) if self.opts.index_mode == 'bit' else 3 * len(self.index)
        return {"header": len(self.header), "index": ib, "payload": len(self.payload),
                "runs": len(self.index) - 1, "total": self.total_size()}

    # ---------- decode ----------
    @staticmethod
    def decode_blob(blob, opts):
        f = DenseFormat(opts)
        o = opts
        data = blob; pos = 0
        N, pos = read_uleb(data, pos)
        nops, pos = read_uleb(data, pos)
        opcodes = []
        if nops:
            z, pos = read_uleb(data, pos); x = unzigzag(z); opcodes.append(x)
            for _ in range(nops - 1):
                d, pos = read_uleb(data, pos); x += d; opcodes.append(x)
        op_index = {op: i for i, op in enumerate(opcodes)}
        group_map = None
        if not opts.grammar and o.opcode_groups and o.opcode_groups > 1:
            K = o.opcode_groups; bits = max(1, (K - 1).bit_length())
            total_bits = nops * bits
            nbytes = (total_bits + 7) // 8
            raw = data[pos:pos + nbytes]; pos += nbytes
            bitpos = 0; gm = []
            for _ in range(nops):
                v = 0
                for _ in range(bits):
                    v = (v << 1) | ((raw[bitpos >> 3] >> (7 - (bitpos & 7))) & 1); bitpos += 1
                gm.append(v)
            group_map = gm
        f.opcodes = opcodes; f.group_map = group_map
        tspec = f._token_spec(o)
        if tspec:
            mode, keep = tspec
            if mode == "ops":
                B = len(opcodes)
                base_tokens = [{"op": op} for op in opcodes]
            else:
                B, pos = read_uleb(data, pos)
                base_tokens = []
                for _ in range(B):
                    oi, pos = read_uleb(data, pos)
                    op = opcodes[oi]
                    fixed = {}
                    for kind in field_kinds(op):
                        if keep is None or kind in keep:
                            v, pos = f._read_token_value(data, pos, kind)
                            fixed[kind] = v
                    base_tokens.append({"op": op, "fixed": fixed})
            R, pos = read_uleb(data, pos)
            gn, pos = read_uleb(data, pos)
            if gn != B + R + 1: raise ValueError("grammar codebook size")
            lens, pos = read_nibbles_safe(data, pos, B + R + 1)
            cb = Codebook(lens)
            # read rule bits
            br = BitReader(data, pos)
            rules = []
            for _ in range(R):
                a = cb.read(br); b = cb.read(br); rules.append((a, b))
            used = br.pos - pos + (1 if br.bit else 0)
            pos += used
            END = B + R
            f.grammar = {"mode": mode, "keep": keep, "base_tokens": base_tokens, "rules": rules,
                         "END": END, "cb": cb, "B": B, "R": R}
            # expand token id to base token dicts
            def expand(sym):
                if sym < B: return [sym]
                a, b = rules[sym - B]
                return expand(a) + expand(b)
            f._expand = expand
        else:
            f.opcode_stream, pos = StreamCodec.read_table(data, pos, True, o.opcode_groups if (o.opcode_groups and o.opcode_groups > 1) else 1)
            f.grammar = None
        # read immediate codec tables
        local_ctx, br_ctx, block_ctx, offset_ctx = f._ctxs()
        fc = {}
        for k in FIELD_ORDER:
            if k == "align" and not o.align_keep:
                fc[k] = None; continue
            if k == "local":
                if o.local_mode == "first_mtf":
                    fc[k], pos = read_first_mtf(data, pos, o.local_ctx, local_ctx)
                else:
                    fc[k], pos = read_simple(data, pos, True, o.local_ctx, ctx_fn=local_ctx)
            elif k == "global":
                fc[k], pos = read_simple(data, pos, True, 1)
            elif k == "const":
                if o.const_mode == "global": fc[k], pos = read_simple(data, pos, False, 1)
                elif o.const_mode == "split": fc[k], pos = read_split_const(data, pos, o)
                elif o.const_mode == "dict": fc[k], pos = read_dict_const(data, pos, o)
                elif o.const_mode == "recency": fc[k], pos = read_recency(data, pos, 1, lambda op: 0, o.const_recency_new)
            elif k == "const64":
                fc[k], pos = read_simple(data, pos, False, 1)
            elif k == "call":
                if o.call_mode == "global": fc[k], pos = read_simple(data, pos, False, 1)
                elif o.call_mode == "recency": fc[k], pos = read_recency(data, pos, 1, lambda op: 0, o.call_recency_new)
            elif k == "offset":
                if o.offset_mode == "global": fc[k], pos = read_simple(data, pos, False, o.offset_ctx, ctx_fn=offset_ctx)
                elif o.offset_mode == "recency": fc[k], pos = read_recency(data, pos, o.offset_ctx, offset_ctx, o.offset_recency_new)
            elif k == "br":
                fc[k], pos = read_simple(data, pos, True, o.br_ctx, ctx_fn=br_ctx)
            elif k == "brtable":
                fc[k], pos = read_brtable(data, pos, o)
            elif k == "block":
                fc[k], pos = read_simple(data, pos, False, o.block_ctx, ctx_fn=block_ctx)
            elif k == "align":
                fc[k], pos = read_simple(data, pos, True, 1)
        f.fc = fc
        header_end = pos
        # index
        if o.index_mode == 'bit':
            width = data[pos]; pos += 1
            need = (N * width + 7) // 8
            ib = BitReader(data, pos, pos + need)
            index = [ib.read(width) for _ in range(N)]
            pos += need
            payload_len = len(data) - pos
            index.append(payload_len)
        else:
            index = []
            for _ in range(N + 1):
                v = data[pos] | (data[pos + 1] << 8) | (data[pos + 2] << 16); pos += 3
                index.append(v)
        f.index = index
        f.payload_base = pos
        f.N = N
        f.header_end = header_end
        return f

    def decode_all(self, blob):
        f = DenseFormat.decode_blob(blob, self.opts)
        data = blob; runs = []
        for ri in range(f.N):
            start = f.payload_base + f.index[ri]
            end = f.payload_base + f.index[ri + 1]
            br = BitReader(data, start, end)
            token_descs = []
            if self.opts.grammar:
                g = f.grammar; cb = g["cb"]; END = g["END"]
                roots = []
                while True:
                    sym = cb.read(br)
                    if sym == END: break
                    roots.append(sym)
                for sym in roots:
                    for b in f._expand(sym):
                        token_descs.append(g["base_tokens"][b])
            else:
                END = len(f.opcodes)
                cis = 1 if not (self.opts.opcode_groups and self.opts.opcode_groups > 1) else self.opts.opcode_groups
                prev_ctx = 0
                while True:
                    idx = f.opcode_stream.read_sym(br, prev_ctx)
                    if idx == END: break
                    token_descs.append({"op": f.opcodes[idx]})
                    if cis > 1: prev_ctx = f.group_map[idx]
            states = {}
            for k in FIELD_ORDER:
                if f.fc[k] is not None: states[k] = f.fc[k].start()
            r = []
            for td in token_descs:
                op = td["op"]; fixed = td.get("fixed", {})
                fields = []
                for kind in field_kinds(op):
                    if kind in fixed:
                        val = fixed[kind]
                    elif kind == "align" and not self.opts.align_keep:
                        val = 0
                    elif kind in RAW_KINDS:
                        val = f._read_raw(br, kind)
                    else:
                        val = f.fc[kind].dec(br, op, states[kind])
                    fields.append((kind, val))
                r.append(Ins.from_fields(op, tuple(fields)))
            runs.append(r)
        return runs

def read_nibbles_safe(data, pos, n):
    from codec import read_nibbles
    return read_nibbles(data, pos, n)


def int_to_3(x):
    return bytes((x & 255, (x >> 8) & 255, (x >> 16) & 255))

def make_blob(f):
    if getattr(f.opts, "index_mode", "3") == "bit":
        return f.header + f.index_bytes + f.payload
    return f.header + b"".join(int_to_3(x) for x in f.index) + f.payload
