"""Rewrites the unpacked library in denser forms and writes them for the packer."""
import collections, pathlib, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib, parse

OUT = pathlib.Path("/tmp/qahwa-pack")


def put(out, v):
    while v > 127:
        out.append(v & 127 | 128)
        v >>= 7
    out.append(v)


def rewrite_numbers(data, mapping_at):
    """mapping_at(kind, at) is unused; we walk and replace name/type numbers."""
    raise NotImplementedError


class Rewriter(parse.Walker):
    def __init__(self, code, first_method, first_field, params_of, names, types, line_delta):
        super().__init__(code, first_method, first_field, params_of)
        self.out = bytearray()
        self.names = names
        self.types = types
        self.line_delta = line_delta
        self.prev_line = 0
        self.src_at = 0

    def byte(self):
        b = parse.Walker.byte(self)
        self.out.append(b)
        return b

    def number(self, kind):
        v = shift = 0
        while True:
            b = parse.Walker.byte(self)
            v |= (b & 127) << shift
            shift += 7
            if b < 128:
                break
        self.on_num(kind, v)
        if kind == "name":
            v = self.names.get(v, v)
        elif kind == "type":
            v = self.types.get(v, v)
        elif kind == "line" and self.line_delta:
            d = v - self.prev_line
            self.prev_line = v
            v = d if d >= 0 else 0
        put(self.out, v)
        return v

    def bytes(self, n, kind="raw"):
        b = self.d[self.at:self.at + n]
        self.at += n
        self.on_raw(kind)
        self.out.extend(b)
        return b


def name_map(l):
    counts = collections.Counter()
    # reuse measure.walk_numbers
    import measure
    names, types, lines, ops = measure.walk_numbers(l)
    order = [n for n, _ in names.most_common()]
    for n in range(max(names) + 1 if names else 0):
        if n not in names:
            order.append(n)
    # names in the table are ids after keywords; numbers in the form are the intern ids.
    return names, types


def encode_library(l, names, types, line_delta, front_names):
    """Rebuilds the library bytes with remapped name and type numbers. Types remap is incomplete for made types."""
    # For a first size check we only remap numbers that the walker sees, and rewrite the name table order
    # only when names is a permutation of stored name ids.
    raw = bytearray(l.all)
    return bytes(raw)


def main():
    l = lib.load()
    import measure
    names, types, lines, ops = measure.walk_numbers(l)
    OUT.mkdir(exist_ok=True)

    # Frequency remap of name ids that appear. Keywords keep their numbers.
    used = [n for n, _ in names.most_common()]
    remap_n = {}
    nxt = 0
    # Keep keyword ids as they are: they are below N_KEYWORDS.
    for n in used:
        if n < lib.N_KEYWORDS:
            remap_n[n] = n
    nxt = lib.N_KEYWORDS
    for n in used:
        if n >= lib.N_KEYWORDS:
            remap_n[n] = nxt
            nxt += 1
    for n in range(lib.N_KEYWORDS, lib.N_KEYWORDS + len(l.names)):
        if n not in remap_n:
            remap_n[n] = nxt
            nxt += 1

    used_t = [n for n, _ in types.most_common()]
    remap_t = {n: i for i, n in enumerate(used_t)}
    nxt = len(remap_t)
    max_t = max(types) if types else 0
    for n in range(max_t + 1):
        if n not in remap_t:
            remap_t[n] = nxt
            nxt += 1

    methods = {m["index"]: len(m["params"]) for c in l.classes for m in c.members if not isinstance(m, tuple) and m["kind"] == "method"}

    def params_of(m):
        return methods[m]

    def rewrite_code(code, c, m, rn, rt, delta):
        w = Rewriter(code, c.firsts[1], c.firsts[0], params_of, rn, rt, delta)
        w.prev_line = 0
        if m["kind"] == "method":
            if l.name_bytes(m["name"]) == b"<init>":
                v = parse.Walker.number(w, "sup")
                put(w.out, v)
            for _ in range(len(m["params"])):
                w.number("name")
        w.code()
        if w.at != len(code):
            raise SystemExit(f"rewrite walk {w.at}/{len(code)}")
        return bytes(w.out)

    def rebuild(rn, rt, delta, front):
        # names
        out = bytearray()
        if front:
            ordered = sorted(range(len(l.names)), key=lambda i: l.names[i])
        elif rn:
            # table in the order of new ids
            inv = [0] * len(l.names)
            for old, new in rn.items():
                if old >= lib.N_KEYWORDS:
                    inv[new - lib.N_KEYWORDS] = old - lib.N_KEYWORDS
            ordered = inv
        else:
            ordered = list(range(len(l.names)))
        put(out, len(l.names))
        prev = b""
        for i in ordered:
            n = l.names[i]
            if front:
                k = 0
                while k < len(prev) and k < len(n) and prev[k] == n[k]:
                    k += 1
                put(out, k)
                put(out, len(n) - k)
                out.extend(n[k:])
                prev = n
            else:
                put(out, len(n))
                out.extend(n)
        # class records
        r = lib.Reader(l.all, l.names_end)
        put(out, len(l.classes))
        for c in l.classes:
            def mn(v):
                return rn.get(v, v) if rn and v >= 0 else v
            def mt(v):
                return rt.get(v, v) if rt else v
            put(out, 0 if c.name < 0 else mn(c.name) + 1)
            put(out, 0 if c.package < 0 else mn(c.package) + 1)
            put(out, c.flags)
            put(out, 0 if c.outer < 0 else c.outer + 1)
            put(out, c.own)
            put(out, c.line)
        put(out, l.vars)
        put(out, len(l.made))
        for first, parts in l.made:
            kind = first & 3
            if rt and kind in (0, 1, 2):
                # type numbers inside made forms: keep as stored; remapping made forms needs the reader to change with them.
                pass
            put(out, first)
            for p in parts:
                put(out, mt(p) if rt else p)
        for t in l.var_uppers:
            put(out, mt(t) if rt else t)
        for d in l.directs:
            put(out, len(d))
            for t in d:
                put(out, mt(t) if rt else t)
        put(out, len(l.texts))
        out.extend(l.texts)
        member_bytes = []
        for c in l.classes:
            b = bytearray()
            put(b, len(c.members))
            for m in c.members:
                if isinstance(m, tuple):
                    put(b, 0)
                    put(b, m[1])
                    continue
                is_method = m["kind"] == "method"
                kind = m["flags"] << 3 | (2 if is_method else 0) | (4 if m.get("plain") else 0) | (1 if m.get("has_code") else 0)
                put(b, kind)
                put(b, mt(m["ty"]) if rt else m["ty"])
                if is_method:
                    cnt = len(m["params"]) << 2 | (1 if m["own"] else 0) | (2 if m["throws"] else 0)
                    put(b, cnt)
                    if m["own"]:
                        put(b, m["own"])
                    for t in m["params"]:
                        put(b, mt(t) if rt else t)
                    if m["throws"]:
                        put(b, len(m["throws"]))
                        for t in m["throws"]:
                            put(b, mt(t) if rt else t)
                put(b, rn.get(m["name"], m["name"]) if rn else m["name"])
                if m.get("has_code"):
                    code = rewrite_code(m["code"], c, m, rn or {}, rt or {}, delta) if (rn or rt or delta) else m["code"]
                    put(b, len(code))
                    b.extend(code)
            member_bytes.append(bytes(b))
        for c, b in zip(l.classes, member_bytes):
            methods_n = sum(1 for m in c.members if not isinstance(m, tuple) and m["kind"] == "method")
            fields_n = sum(1 for m in c.members if not isinstance(m, tuple) and m["kind"] == "field")
            ownvars = sum(m["own"] for m in c.members if not isinstance(m, tuple) and m["kind"] == "method")
            put(out, methods_n)
            put(out, fields_n)
            put(out, ownvars)
            put(out, len(b))
        for b in member_bytes:
            out.extend(b)
        return bytes(out)

    forms = {
        "same": rebuild(None, None, False, False),
        "freq-names": rebuild(remap_n, None, False, False),
        "freq-types": rebuild(None, remap_t, False, False),
        "line-delta": rebuild(None, None, True, False),
        "front-names": rebuild(None, None, False, True),
        "freq-both": rebuild(remap_n, remap_t, False, False),
        "dense": rebuild(remap_n, remap_t, True, False),
    }
    same = forms["same"]
    print("rebuild same", len(same), "original", len(l.all), "equal", same == l.all)
    for k, v in forms.items():
        (OUT / f"{k}.bin").write_bytes(v)
        print(k, len(v), "saved", len(l.all) - len(v))


if __name__ == "__main__":
    main()
