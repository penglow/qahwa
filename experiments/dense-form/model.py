"""Read the compiler module, cut out its cold runs, and parse every instruction into fields."""
import os, struct, sys
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "cold-code"))
from wasm import sections, bodies, split, uleb, sleb, enc

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
WASM = os.path.join(ROOT, "compiler/target/qahwa.wasm")
COUNTS = os.path.join(ROOT, "target/cold-code")
PROGRAMS = 82

# kinds of immediate; an instruction has zero or more fields as (kind, value)
NO_IMM = set([0, 1, 5, 0xb, 0xf, 0x1a, 0x1b, 0xd1, 0xd3, 0xd4]) | set(range(0x45, 0xc5)) | {0xfc00, 0xfc01, 0xfc02, 0xfc03, 0xfc04, 0xfc05, 0xfc06, 0xfc07}
BLOCK_BYTES = (0x40, 0x7f, 0x7e, 0x7d, 0x7c, 0x7b, 0x70, 0x6f)

def read_uleb(raw, i):
    return uleb(raw, i)

def read_sleb(raw, i):
    return sleb(raw, i)

def parse_fields(op, raw):
    """-> tuple of (kind, value). value is int, bytes, or tuple of ints."""
    if op in NO_IMM:
        return ()
    if op in (2, 3, 4):
        x = raw[1]
        if x in BLOCK_BYTES:
            return (("block", x),)
        v, _ = sleb(raw, 1)
        return (("block", v),)
    if op in (0x20, 0x21, 0x22):
        return (("local", uleb(raw, 1)[0]),)
    if op in (0x23, 0x24):
        return (("global", uleb(raw, 1)[0]),)
    if op in (0x25, 0x26):
        return (("table", uleb(raw, 1)[0]),)
    if op in (0xc, 0xd, 0xd5, 0xd6):
        return (("br", uleb(raw, 1)[0]),)
    if op in (0x10, 0x12):
        return (("call", uleb(raw, 1)[0]),)
    if op in (0x14, 0x15):
        return (("type", uleb(raw, 1)[0]),)
    if op == 0xd2:
        return (("func", uleb(raw, 1)[0]),)
    if op == 0x11:
        t, p = uleb(raw, 1)
        tb, _ = uleb(raw, p)
        return (("type", t), ("table", tb))
    if op == 0xe:
        n, p = uleb(raw, 1)
        vs = []
        for _ in range(n + 1):
            v, p = uleb(raw, p)
            vs.append(v)
        return (("brtable", tuple(vs)),)
    if 0x28 <= op <= 0x3e:
        a, p = uleb(raw, 1)
        o, _ = uleb(raw, p)
        return (("align", a), ("offset", o))
    if op in (0x3f, 0x40):
        return (("mem", raw[1]),)
    if op == 0x41:
        return (("const", sleb(raw, 1)[0]),)
    if op == 0x42:
        return (("const64", sleb(raw, 1)[0]),)
    if op == 0x43:
        return (("f32", raw[1:5]),)
    if op == 0x44:
        return (("f64", raw[1:9]),)
    if op == 0x1c:
        n, p = uleb(raw, 1)
        return (("selectt", raw[p:p + n]),)
    if op == 0xd0:
        v, _ = sleb(raw, 1)
        return (("heap", v),)
    if op == 0xfc0a:
        return (("memcopy", raw[2:4]),)
    if op == 0xfc0b:
        return (("memfill", raw[2:3]),)
    if op == 0xfc08:
        a, p = uleb(raw, 2)
        b, _ = uleb(raw, p)
        return (("data", a), ("mem", b))
    if op == 0xfc09:
        return (("data", uleb(raw, 2)[0]),)
    raise ValueError("opcode %#x raw %s" % (op, raw.hex()))

def encode_fields(op, fields):
    """Build the exact bytes from opcode and fields (for decoder checks)."""
    o = bytes([op]) if op < 0xfc00 else bytes([0xfc]) + enc(op - 0xfc00)
    if not fields:
        return o
    out = bytearray(o)
    for kind, v in fields:
        if kind == "block":
            if v in BLOCK_BYTES:
                out.append(v)
            else:
                out.append(0) if False else None
                out += sleb_bytes(v)
        elif kind in ("local", "global", "table", "br", "call", "type", "func", "data"):
            out += enc(v)
        elif kind == "brtable":
            out += enc(len(v) - 1)
            for x in v: out += enc(x)
        elif kind == "align" or kind == "offset" or kind == "mem":
            out += enc(v)
        elif kind == "const" or kind == "const64" or kind == "heap":
            out += sleb_bytes(v)
        elif kind == "f32" or kind == "f64" or kind == "selectt" or kind == "memcopy" or kind == "memfill":
            out += v
        else:
            raise ValueError(kind)
    return bytes(out)

def sleb_bytes(n):
    o = bytearray()
    while True:
        b = n & 0x7f
        n >>= 7
        if (n == 0 and not (b & 0x40)) or (n == -1 and (b & 0x40)):
            o.append(b)
            return bytes(o)
        o.append(b | 0x80)

def field_kinds(op):
    if op in NO_IMM: return ()
    if op in (2, 3, 4): return ("block",)
    if op in (0x20, 0x21, 0x22): return ("local",)
    if op in (0x23, 0x24): return ("global",)
    if op in (0x25, 0x26): return ("table",)
    if op in (0xc, 0xd, 0xd5, 0xd6): return ("br",)
    if op in (0x10, 0x12): return ("call",)
    if op in (0x14, 0x15): return ("type",)
    if op == 0xd2: return ("func",)
    if op == 0x11: return ("type", "table")
    if op == 0xe: return ("brtable",)
    if 0x28 <= op <= 0x3e: return ("align", "offset")
    if op in (0x3f, 0x40): return ("mem",)
    if op == 0x41: return ("const",)
    if op == 0x42: return ("const64",)
    if op == 0x43: return ("f32",)
    if op == 0x44: return ("f64",)
    if op == 0x1c: return ("selectt",)
    if op == 0xd0: return ("heap",)
    if op == 0xfc0a: return ("memcopy",)
    if op == 0xfc0b: return ("memfill",)
    if op == 0xfc08: return ("data", "mem")
    if op == 0xfc09: return ("data",)
    raise ValueError("opcode %#x" % op)

class Ins:
    __slots__ = ("op", "raw", "fields")
    def __init__(self, op, raw):
        self.op = op; self.raw = raw
        self.fields = parse_fields(op, raw)
    @staticmethod
    def from_fields(op, fields):
        raw = encode_fields(op, fields)
        x = Ins.__new__(Ins)
        x.op = op; x.raw = raw; x.fields = tuple(fields)
        return x
    def __repr__(self):
        return "Ins(%#x,%s)" % (self.op, self.fields)

def load_module():
    with open(WASM, "rb") as f:
        b = f.read()
    code = [d for k, d in sections(b) if k == 10][0]
    return bodies(code)

def load_counts():
    with open(os.path.join(COUNTS, "corpus.cnt"), "rb") as f:
        raw = f.read()
    return struct.unpack("<%dd" % (1 << 18), raw)

def runs(limit, counters=None, module=None):
    """Maximal runs of instructions whose block ran at most `limit` times per program."""
    if counters is None: counters = load_counts()
    if module is None: module = load_module()
    pid = -1; out = []; cur = []
    for body in module:
        _, ins = split(body)
        want = True
        for op, s, e in ins:
            if want and op not in (5, 0xb):
                pid += 1; want = False
            if counters[pid] / PROGRAMS <= limit:
                cur.append(Ins(op, body[s:e]))
            elif cur:
                out.append(cur); cur = []
            if op in (2, 3, 4, 5, 0xb, 0xc, 0xd, 0xe, 0xf, 0):
                want = True
        if cur:
            out.append(cur); cur = []
    return out

def cold_bytes(limit, counters=None, module=None):
    rs = runs(limit, counters, module)
    return sum(len(i.raw) for r in rs for i in r), rs

if __name__ == "__main__":
    for t in (1, 2, 5, 10, 20):
        nbytes, rs = cold_bytes(t)
        print("limit %2d: %5d runs %7d instructions %7d bytes" % (t, len(rs), sum(len(r) for r in rs), nbytes))
    # check parse/encode round trip for every instruction in the module
    mod = load_module(); bad = 0; n = 0
    for body in mod:
        _, ins = split(body)
        for op, s, e in ins:
            raw = body[s:e]
            if encode_fields(op, parse_fields(op, raw)) != raw:
                bad += 1
                if bad < 5: print("round trip failed", hex(op), raw.hex())
            n += 1
    print("round trip", n, "instructions,", bad, "failures")
