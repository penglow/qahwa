"""Exact encoder/decoder for candidate dense forms, with exact table and index sizes."""
import heapq, math
from collections import Counter, defaultdict

# ---------- bit streams ----------
class BitWriter:
    __slots__ = ("buf", "acc", "n")
    def __init__(self):
        self.buf = bytearray(); self.acc = 0; self.n = 0
    def write(self, value, bits):
        if bits == 0: return
        self.acc = (self.acc << bits) | (value & ((1 << bits) - 1))
        self.n += bits
        while self.n >= 8:
            self.n -= 8
            self.buf.append((self.acc >> self.n) & 255)
            self.acc &= (1 << self.n) - 1
    def align(self):
        if self.n:
            self.buf.append((self.acc << (8 - self.n)) & 255)
            self.acc = 0; self.n = 0
    def bytes(self):
        self.align()
        return bytes(self.buf)
    def bit_len(self):
        return len(self.buf) * 8 + self.n

class BitReader:
    __slots__ = ("data", "pos", "bit", "end")
    def __init__(self, data, start=0, end=None):
        self.data = data; self.pos = start; self.bit = 0
        self.end = len(data) if end is None else end
    def read(self, bits):
        v = 0
        for _ in range(bits):
            if self.pos >= self.end: raise ValueError("out of bits")
            v = (v << 1) | ((self.data[self.pos] >> (7 - self.bit)) & 1)
            self.bit += 1
            if self.bit == 8: self.bit = 0; self.pos += 1
        return v
    def align(self):
        if self.bit:
            self.bit = 0; self.pos += 1

def write_uleb(out, n):
    while True:
        b = n & 127; n >>= 7
        if n: out.append(b | 128)
        else: out.append(b); return

def read_uleb(data, pos):
    r = 0; s = 0
    while True:
        b = data[pos]; pos += 1; r |= (b & 127) << s; s += 7
        if b < 128: return r, pos

def zigzag(v):
    return v * 2 if v >= 0 else -v * 2 - 1

def unzigzag(z):
    return z // 2 if z % 2 == 0 else -(z // 2) - 1

# ---------- length-limited Huffman (package-merge) ----------
class _Leaf:
    __slots__ = ("w", "sym")
    def __init__(self, w, sym): self.w = w; self.sym = sym
class _Node:
    __slots__ = ("w", "l", "r")
    def __init__(self, w, l, r): self.w = w; self.l = l; self.r = r

def huffman_lengths(weights, max_bits=15):
    """weights: list of nonnegative ints for symbols 0..n-1. Returns lengths (0 if weight 0)."""
    n = len(weights)
    used = [i for i in range(n) if weights[i] > 0]
    m = len(used)
    lens = [0] * n
    if m == 0: return lens
    if m == 1:
        lens[used[0]] = 1; return lens
    leaves = [_Leaf(weights[i], i) for i in used]
    leaves.sort(key=lambda x: (x.w, x.sym))
    if max_bits < 1: raise ValueError("max_bits")
    # package-merge
    level = leaves
    for _ in range(1, max_bits):
        packs = [_Node(level[i].w + level[i+1].w, level[i], level[i+1]) for i in range(0, len(level) - 1, 2)]
        merged = []
        i = j = 0
        while i < len(leaves) and j < len(packs):
            if (leaves[i].w, 0) <= (packs[j].w, 1):
                merged.append(leaves[i]); i += 1
            else:
                merged.append(packs[j]); j += 1
        merged.extend(leaves[i:]); merged.extend(packs[j:])
        level = merged
    need = 2 * m - 2
    if len(level) < need: raise ValueError("max_bits too small for %d symbols" % m)
    counts = [0] * n
    for item in level[:need]:
        stack = [item]
        while stack:
            x = stack.pop()
            if isinstance(x, _Leaf): counts[x.sym] += 1
            else: stack.append(x.l); stack.append(x.r)
    for i in used:
        if counts[i] < 1 or counts[i] > max_bits: raise ValueError("bad length %d" % counts[i])
        lens[i] = counts[i]
    # check Kraft
    k = sum(1 << (max_bits - lens[i]) for i in used)
    if k != (1 << max_bits): raise ValueError("Kraft %d != %d" % (k, 1 << max_bits))
    return lens

class Codebook:
    """Canonical Huffman codebook over a dense symbol list 0..n-1; some lengths may be 0."""
    __slots__ = ("lengths", "codes", "enc", "dec", "syms")
    def __init__(self, lengths):
        self.lengths = tuple(lengths)
        n = len(lengths)
        syms = [i for i in range(n) if lengths[i] > 0]
        syms.sort(key=lambda s: (lengths[s], s))
        codes = [0] * n
        code = 0; prev = 0
        for s in syms:
            l = lengths[s]
            code <<= (l - prev)
            codes[s] = code
            code += 1; prev = l
        self.codes = tuple(codes)
        self.enc = {s: (codes[s], lengths[s]) for s in syms}
        # decode: map length -> (first_code, first_symbol_pos, syms_by_len offset)
        self.dec = []
        # build per-length lists sorted by code
        bylen = defaultdict(list)
        for s in syms: bylen[lengths[s]].append(s)
        # canonical codes of same length are consecutive; map code->sym directly
        self.dec = {}
        for s in syms:
            self.dec[(lengths[s], codes[s])] = s
        self.syms = tuple(syms)

    @staticmethod
    def from_weights(weights, max_bits=15):
        return Codebook(huffman_lengths(weights, max_bits))

    def write(self, bw, sym):
        c, l = self.enc[sym]
        bw.write(c, l)

    def read(self, br):
        code = 0
        for l in range(1, 16):
            code = (code << 1) | br.read(1)
            s = self.dec.get((l, code))
            if s is not None: return s
        raise ValueError("bad code")

    def bits_for(self, counts):
        return sum(n * self.lengths[s] for s, n in counts.items())

def table_nibbles(out, lengths):
    """Pack 4-bit code lengths (0..15), two per byte."""
    n = len(lengths)
    for i in range(0, n, 2):
        a = lengths[i]
        b = lengths[i + 1] if i + 1 < n else 0
        out.append((a << 4) | b)

def read_nibbles(data, pos, n):
    out = []
    for i in range(n):
        b = data[pos + (i >> 1)]
        out.append((b >> 4) if (i & 1) == 0 else (b & 15))
    return out, pos + ((n + 1) >> 1)

def write_values(out, values):
    """Sorted integer values: count uleb, first zigzag uleb, deltas uleb."""
    write_uleb(out, len(values))
    if not values: return
    write_uleb(out, zigzag(values[0]))
    prev = values[0]
    for v in values[1:]:
        d = v - prev
        if d < 0: raise ValueError("values not sorted")
        write_uleb(out, d)
        prev = v

def read_values(data, pos):
    n, pos = read_uleb(data, pos)
    vals = []
    if n == 0: return vals, pos
    z, pos = read_uleb(data, pos)
    v = unzigzag(z); vals.append(v)
    for _ in range(n - 1):
        d, pos = read_uleb(data, pos)
        v += d; vals.append(v)
    return vals, pos

# ---------- serializable stream codec ----------
class StreamCodec:
    """A domain of values, and one or more contexts, each with a codebook.

    dense=True: values are 0..len(values)-1 (values list is just range).
    table serialization: if dense: n uleb; else values list; then for each context the
    packed nibble length array (n symbols each).
    """
    __slots__ = ("values", "dense", "ctx", "index_of", "value_of")
    def __init__(self, values, dense, ctx):
        self.values = list(values) if not dense else None
        self.dense = dense
        self.ctx = ctx
        if dense:
            self.value_of = list(range(len(ctx[0].lengths)))
            self.index_of = {v: v for v in range(len(ctx[0].lengths))}
        else:
            self.value_of = list(values)
            self.index_of = {v: i for i, v in enumerate(values)}

    def write_table(self, out):
        n = len(self.ctx[0].lengths)
        write_uleb(out, n)
        if not self.dense:
            write_values(out, self.values)
        for cb in self.ctx:
            table_nibbles(out, cb.lengths)

    @staticmethod
    def read_table(data, pos, dense, nctx):
        n, pos = read_uleb(data, pos)
        if dense:
            values = None
        else:
            values, pos = read_values(data, pos)
            if len(values) != n: raise ValueError("values length")
        ctx = []
        for _ in range(nctx):
            lens, pos = read_nibbles(data, pos, n)
            ctx.append(Codebook(lens))
        return StreamCodec(values if not dense else range(n), dense, ctx), pos

    @staticmethod
    def build(values_or_n, counts_by_ctx, dense=True, max_bits=15):
        """counts_by_ctx: list of Counter(value -> n) or Counter(index -> n) if dense."""
        if dense:
            n = values_or_n
            values = None
            def idx(v): return v
        else:
            values = sorted(values_or_n)
            n = len(values)
            mp = {v: i for i, v in enumerate(values)}
            def idx(v): return mp[v]
        ctx = []
        for cnt in counts_by_ctx:
            w = [0] * n
            for v, c in cnt.items(): w[idx(v)] += c
            ctx.append(Codebook.from_weights(w, max_bits))
        return StreamCodec(values if not dense else range(n), dense, ctx)

    def write_sym(self, bw, sym_index, ctx=0):
        self.ctx[ctx].write(bw, sym_index)
    def read_sym(self, br, ctx=0):
        return self.ctx[ctx].read(br)

# ---------- helpers ----------
def opcode_bitmap(opcodes):
    """opcodes is sorted list of ints 0..0xfc0b. Bitmap of main opcode space and fc8..15? generic:
    store sorted deltas instead, simple and general."""
    out = bytearray()
    write_uleb(out, len(opcodes))
    if opcodes:
        write_uleb(out, zigzag(opcodes[0]))
        prev = opcodes[0]
        for x in opcodes[1:]: write_uleb(out, x - prev); prev = x
    return bytes(out)

def read_opcode_list(data, pos):
    n, pos = read_uleb(data, pos)
    out = []
    if n:
        z, pos = read_uleb(data, pos)
        x = unzigzag(z); out.append(x)
        for _ in range(n - 1):
            d, pos = read_uleb(data, pos); x += d; out.append(x)
    return out, pos
