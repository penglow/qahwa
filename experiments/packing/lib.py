"""Reads the real stored library: unpacks library.bin and parses its parts."""
import pathlib, struct, subprocess

ROOT = pathlib.Path(__file__).resolve().parents[2]


def packed_file():
    files = sorted((ROOT / "compiler/target").rglob("library.bin"), key=lambda p: p.stat().st_mtime)
    return files[-1]


def unpack(packed):
    bits = "".join(f"{b:08b}" for b in packed)
    pos = 0

    def take(n):
        nonlocal pos
        v = int(bits[pos:pos + n], 2) if n else 0
        pos += n
        return v

    size = take(24)
    L = [take(4) for _ in range(256 + 18 + 41)]

    def table(lengths):
        t = {}
        c = 0
        for ln in range(1, 12):
            c <<= 1
            for i, x in enumerate(lengths):
                if x == ln:
                    t[ln, c] = i
                    c += 1
        return t

    A, B = table(L[:274]), table(L[274:])

    def code(t):
        nonlocal pos
        v = 0
        for ln in range(1, 12):
            v = v << 1 | (1 if bits[pos] == "1" else 0)
            pos += 1
            if (ln, v) in t:
                return t[ln, v]
        raise ValueError("bad code")

    def num(c):
        if c < 4:
            return c
        m = c // 2 - 1
        return (2 | c & 1) << m | take(m)

    out = bytearray()
    back = 1
    while len(out) < size:
        c = code(A)
        if c < 256:
            out.append(c)
            continue
        k = num(c - 256) + 2
        q = code(B)
        if q:
            back = num(q - 1)
        for _ in range(min(k, size - len(out))):
            i = len(out)
            out.append(out[i - min(back, i)])
    return bytes(out)


O_VAR = 106
O_WHOLE, O_INT, O_FLOAT, O_DOUBLE, O_STRING, O_CHAR, O_NULL, O_NUMBER = range(8)
O_LOCAL, O_LOCALS, O_FIELD, O_OF, O_LENGTH, O_INDEX, O_THIS, O_SUPER = range(25, 33)
O_CALL, O_ON, O_CALL_ANY = range(48, 51)
O_CONSTRUCT, O_NEW, O_NEW_ANY = 51, 53, 54
O_ARRAY, O_ARRAYS, O_FILLED = 55, 56, 57
O_UNARY, O_COUNT, O_BINARY, O_ASSIGN = 58, 62, 66, 85
O_COND, O_CHOOSE, O_CAST, O_IS, O_LAMBDA, O_LINE = 97, 99, 101, 102, 103, 104
O_BLOCK, O_VAR, O_VAR_SET, O_VAR_CONST, O_VARS = 105, 106, 107, 108, 109
O_IF, O_IF_ELSE, O_WHILE, O_DO, O_FOR, O_EACH, O_LABEL = 110, 111, 112, 113, 114, 115, 116
O_THROW, O_TRY, O_BREAK, O_CONTINUE, O_YIELD, O_RETURN, O_LEAVE, O_SWITCH, O_DEFAULT, O_EMPTY = 117, 118, 119, 120, 121, 122, 123, 124, 125, 126
N_KEYWORDS = 63


class Reader:
    def __init__(self, data, at=0):
        self.data = data
        self.at = at

    def byte(self):
        b = self.data[self.at] if self.at < len(self.data) else 0
        self.at += 1
        return b

    def number(self):
        v = shift = 0
        while True:
            b = self.byte()
            v |= (b & 127) << shift
            shift += 7
            if b < 128:
                return v

    def maybe(self):
        return self.number() - 1

    def bytes(self, n):
        b = self.data[self.at:self.at + n]
        self.at += n
        return b

    def text(self):
        n = self.number()
        return self.bytes(n)


class Class:
    pass


class Library:
    """The library slice and the parts behind it, as stored::open sees them."""
    def __init__(self, raw):
        self.raw = raw
        self.jdk_at, self.ids_at, self.keys_at = struct.unpack_from("<III", raw, 0)
        self.all = raw[12:self.jdk_at]
        self.jdk = raw[self.jdk_at:self.ids_at]
        self.identifiers = raw[self.ids_at:self.keys_at]
        self.keys = raw[self.keys_at:]
        self.parse()

    def name_bytes(self, n):
        if n < N_KEYWORDS:
            return b""
        return self.names[n - N_KEYWORDS] if n - N_KEYWORDS < len(self.names) else b""

    def parse(self):
        r = Reader(self.all)
        self.names_at = []
        self.names = []
        for _ in range(r.number()):
            at = r.at
            self.names_at.append(at)
            self.names.append(r.text())
        self.names_end = r.at
        count = r.number()
        self.classes = []
        for i in range(count):
            c = Class()
            c.id = i
            c.name = r.maybe()
            c.package = r.maybe()
            c.flags = r.number()
            c.outer = r.maybe()
            c.own = r.number()
            c.line = r.number()
            self.classes.append(c)
        self.vars = r.number()
        # Lengths of the type parameters of each class.
        self.class_params = []
        for c in self.classes:
            n = c.own
            if c.outer >= 0 and c.flags & 1 == 0:
                n += self.class_params[c.outer]
            self.class_params.append(n)
        self.made_at = r.at
        made = r.number()
        self.made_count = made
        self.made = []
        for _ in range(made):
            first = r.number()
            kind = first & 3
            parts = []
            if kind == 2:
                parts = [r.number() for _ in range(self.class_params[first >> 2])]
            elif kind == 3:
                parts = [r.number() for _ in range(first >> 2)]
            self.made.append((first, parts))
        self.made_end = r.at
        self.uppers_at = r.at
        self.var_uppers = [r.number() for _ in range(self.vars)]
        self.uppers_end = r.at
        self.directs_at = r.at
        self.directs = []
        for i in range(count):
            n = r.number()
            d = [r.number() for _ in range(n)]
            self.directs.append(d)
        self.directs_end = r.at
        self.texts_at = r.at
        self.texts = r.text()
        self.index_at = r.at
        self.index = []
        methods = fields = var = at = 0
        for c in self.classes:
            c.firsts = (fields, methods)
            c.unread_at = at
            c.unread_var = var
            methods += r.number()
            fields += r.number()
            var += r.number()
            n = r.number()
            c.length = n
            at += n
        self.index_end = r.at
        self.members_at = r.at
        pos = self.members_at
        for c in self.classes:
            c.code_at = pos
            pos += c.length
        self.members_end = pos
        assert pos == len(self.all), (pos, len(self.all))
        self.read_members()

    def read_members(self):
        (methods, fields) = (0, 0)
        for c in self.classes:
            c.members = []
            r = Reader(self.all, c.code_at)
            end = c.code_at + c.length
            count = r.number()
            c.count = count
            for _ in range(count):
                kind = r.number()
                if kind & 7 == 0:
                    cid = r.number()
                    c.members.append(("class", cid))
                    continue
                flags, ty = kind >> 3, r.number()
                is_method = bool(kind & 2)
                params = []
                throws = []
                own = 0
                if is_method:
                    cnt = r.number()
                    if cnt & 1:
                        own = r.number()
                    params = [r.number() for _ in range(cnt >> 2)]
                    if cnt & 2:
                        throws = [r.number() for _ in range(r.number())]
                name = r.number()
                code_at = code_len = None
                code = None
                if kind & 1:
                    n = r.number()
                    code_at = r.at
                    code = self.all[r.at:r.at + n]
                    r.at += n
                    code_len = n
                m = {"kind": "method" if is_method else "field", "flags": flags, "ty": ty, "params": params, "throws": throws, "own": own,
                     "name": name, "code_at": code_at, "code_len": code_len, "code": code, "has_code": bool(kind & 1), "plain": bool(kind & 4)}
                if is_method:
                    m["index"] = methods
                    methods += 1
                else:
                    m["index"] = fields
                    fields += 1
                c.members.append(m)
            assert r.at == end, (c.id, r.at, end)

    def rebuild(self):
        """Writes the library in the stored form, with the parsed values."""
        out = bytearray()

        def num(v):
            while v > 127:
                out.append(v & 127 | 128)
                v >>= 7
            out.append(v)

        def maybe(v):
            num(0 if v < 0 else v + 1)

        def text(t):
            num(len(t))
            out.extend(t)

        num(len(self.names))
        for n in self.names:
            text(n)
        num(len(self.classes))
        for c in self.classes:
            maybe(c.name)
            maybe(c.package)
            num(c.flags)
            maybe(c.outer)
            num(c.own)
            num(c.line)
        num(self.vars)
        num(len(self.made))
        for first, parts in self.made:
            num(first)
            for p in parts:
                num(p)
        for t in self.var_uppers:
            num(t)
        for c, d in zip(self.classes, self.directs):
            num(len(d))
            for t in d:
                num(t)
        text(self.texts)
        method_total = field_total = 0
        for c in self.classes:
            methods = sum(1 for m in c.members if not isinstance(m, tuple) and m["kind"] == "method")
            fields = sum(1 for m in c.members if not isinstance(m, tuple) and m["kind"] == "field")
            ownvars = sum(m["own"] for m in c.members if not isinstance(m, tuple) and m["kind"] == "method")
            # Write the index after the member records are built, because part length is needed.
            c._index = (methods, fields, ownvars)
            method_total += methods
            field_total += fields
        member_bytes = []
        for c in self.classes:
            b = bytearray()

            def cnum(v, b=b):
                while v > 127:
                    b.append(v & 127 | 128)
                    v >>= 7
                b.append(v)

            cnum(len(c.members))
            for m in c.members:
                if isinstance(m, tuple):
                    cnum(0)
                    cnum(m[1])
                    continue
                is_method = m["kind"] == "method"
                kind = m["flags"] << 3 | (2 if is_method else 0) | (4 if m.get("plain") else 0) | (1 if m.get("has_code") else 0)
                cnum(kind)
                cnum(m["ty"])
                if is_method:
                    cnt = len(m["params"]) << 2 | (1 if m["own"] else 0) | (2 if m["throws"] else 0)
                    cnum(cnt)
                    if m["own"]:
                        cnum(m["own"])
                    for t in m["params"]:
                        cnum(t)
                    if m["throws"]:
                        cnum(len(m["throws"]))
                        for t in m["throws"]:
                            cnum(t)
                cnum(m["name"])
                if m.get("has_code"):
                    cnum(len(m["code"]))
                    b.extend(m["code"])
            member_bytes.append(bytes(b))
        for c, b in zip(self.classes, member_bytes):
            methods, fields, ownvars = c._index
            num(methods)
            num(fields)
            num(ownvars)
            num(len(b))
        for b in member_bytes:
            out.extend(b)
        return bytes(out)


def load():
    return Library(unpack(packed_file().read_bytes()))


if __name__ == "__main__":
    lib = load()
    print("unpacked", len(lib.raw), "packed", len(packed_file().read_bytes()))
    print("library", len(lib.all), "jdk", len(lib.jdk), "identifiers", len(lib.identifiers), "keys", len(lib.keys))
    print("names", len(lib.names), "names bytes", lib.names_end)
    print("class records", len(lib.classes))
    print("header", lib.vars)
    print("made", lib.made_count, "area", lib.made_end - lib.made_at)
    print("uppers", lib.uppers_end - lib.uppers_at, "directs", lib.directs_end - lib.directs_at)
    print("texts", len(lib.texts), "area", len(lib.texts) + (lib.texts_at and (lib.index_at - lib.texts_at - len(lib.texts))))
    print("index", lib.index_end - lib.index_at)
    print("members", lib.members_end - lib.members_at)
    print("first class code", lib.classes[0].code_at, lib.classes[0].length)
