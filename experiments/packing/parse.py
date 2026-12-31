"""Walks the stored library, counts operands by kind, and can rewrite code with changes."""
import pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib

WITH_OBJECT = 4


class Walker:
    def __init__(self, code, first_method, first_field, params_of, on_op=None, on_num=None, on_raw=None):
        self.d = code
        self.at = 0
        self.first_method = first_method
        self.first_field = first_field
        self.params_of = params_of
        self.on_op = on_op or (lambda v: None)
        self.on_num = on_num or (lambda kind, v: None)
        self.on_raw = on_raw or (lambda v: None)

    def byte(self):
        b = self.d[self.at]
        self.at += 1
        return b

    def number(self, kind):
        v = shift = 0
        while True:
            b = self.byte()
            v |= (b & 127) << shift
            shift += 7
            if b < 128:
                break
        self.on_num(kind, v)
        return v

    def bytes(self, n, kind="raw"):
        b = self.d[self.at:self.at + n]
        self.at += n
        self.on_raw(kind)
        return b

    def member(self):
        v = self.number("member")
        return v >> 1 if v & 1 else self.first_method + (v >> 1)

    def field(self):
        v = self.number("member")
        return v >> 1 if v & 1 else self.first_field + (v >> 1)

    def switch(self):
        self.code()
        n = self.number("count")
        for _ in range(n):
            head = self.number("count")
            for _ in range(head >> 1):
                self.code()
            if head & 1:
                self.code()
            else:
                for _ in range(self.number("count")):
                    self.code()

    def variable(self, op):
        self.number("name")
        self.number("type")
        if op != lib.O_VAR:
            self.code()

    def code(self):
        op = self.byte()
        self.on_op(op)
        if op == 104:  # O_LINE
            self.number("line")
            self.code()
        elif op == 0:  # O_WHOLE
            self.number("type")
            self.number("const")
        elif op == 1:  # O_INT
            self.number("const")
        elif op == 2:
            self.bytes(4, "float")
        elif op == 3:
            self.bytes(8, "double")
        elif op == 4:
            self.number("text")
        elif op == 5:
            self.number("const")
        elif 7 <= op < 25 or 26 <= op < 42:
            pass
        elif op == 25:
            self.number("local")
        elif op == 42:
            self.field()
        elif op == 43:
            self.code()
            self.field()
        elif op == 44:
            self.code()
        elif op == 45:
            self.code()
            self.code()
        elif op == 48 or op == 49 or op == 50:
            m = self.member()
            how = self.number("count") if op == 50 else 0
            if op == 49 or (op == 50 and how & WITH_OBJECT):
                self.code()
            n = (how >> 3) if op == 50 else self.params_of(m)
            for _ in range(n):
                self.code()
        elif op == 51 or op == 52:
            m = self.member()
            for _ in range(self.params_of(m)):
                self.code()
        elif op == 53:
            m = self.member()
            for _ in range(self.params_of(m)):
                self.code()
        elif op == 54:
            self.member()
            for _ in range(self.number("count")):
                self.code()
        elif op == 55:
            self.number("type")
            self.code()
        elif op == 56:
            self.number("type")
            for _ in range(self.number("count")):
                self.code()
        elif op == 57:
            self.number("type")
            for _ in range(self.number("count")):
                self.code()
        elif 58 <= op < 66:
            self.code()
        elif 66 <= op < 97:
            self.code()
            self.code()
        elif 97 <= op < 99:
            self.number("type")
            for _ in range(3):
                self.code()
        elif 99 <= op < 101:
            self.number("type")
            self.switch()
        elif op == 101 or op == 102:
            self.number("type")
            self.code()
        elif op == 103:
            self.number("type")
            self.number("name")
            for _ in range(self.number("count")):
                self.number("name")
                self.number("type")
            self.code()
        elif op == 105:
            for _ in range(self.number("count")):
                self.code()
        elif op in (106, 107, 108):
            self.variable(op)
        elif op == 109:
            for _ in range(self.number("count")):
                vop = self.byte()
                self.on_op(vop)
                self.variable(vop)
        elif op == 110:
            self.code()
            self.code()
        elif op == 111:
            for _ in range(3):
                self.code()
        elif op in (112, 113):
            self.code()
            self.code()
        elif op == 114:
            head = self.number("count")
            for _ in range(head >> 1):
                self.code()
            if head & 1:
                self.code()
            for _ in range(self.number("count")):
                self.code()
            self.code()
        elif op == 115:
            self.number("name")
            self.number("type")
            self.code()
            self.code()
        elif op == 116:
            self.code()
        elif op in (117, 122):
            self.code()
        elif op == 118:
            shape = self.number("count")
            self.code()
            for _ in range(shape >> 1):
                self.number("name")
                self.number("type")
                self.code()
            if shape & 1:
                self.code()
        elif op == 119 or op == 120:
            self.number("count")
        elif op == 121:
            self.number("count")
            self.code()
        elif op == 124:
            self.switch()
        elif op in (46, 47, 6, 123, 125, 126):
            pass
        else:
            raise ValueError(f"unknown op {op} at {self.at}")


def walk_all(l):
    """Yields (class, member, walker) after fully walking every code block."""
    methods = {}
    for c in l.classes:
        for m in c.members:
            if not isinstance(m, tuple) and m["kind"] == "method":
                methods[m["index"]] = len(m["params"])

    def params_of(m):
        return methods[m]

    for c in l.classes:
        first_field, first_method = c.firsts
        for m in c.members:
            if isinstance(m, tuple) or not m.get("has_code"):
                continue
            w = Walker(m["code"], first_method, first_field, params_of)
            if m["kind"] == "method":
                # Constructor check by name id of `<init>`.
                ctor = l.name_bytes(m["name"]) == b"<init>"
                if ctor:
                    w.number("sup")
                for _ in range(len(m["params"])):
                    w.number("name")
            w.code()
            if w.at != len(m["code"]):
                raise ValueError(f"code not consumed: class {c.id} member {m.get('name')} {w.at}/{len(m['code'])}")
            yield c, m, w


if __name__ == "__main__":
    l = lib.load()
    counts = {}
    def add(k):
        counts[k] = counts.get(k, 0) + 1
    for c in l.classes:
        for m in c.members:
            if isinstance(m, tuple):
                continue
            if m.get("has_code"):
                pass
    # walk with counting
    methods = {}
    for c in l.classes:
        for m in c.members:
            if not isinstance(m, tuple) and m["kind"] == "method":
                methods[m["index"]] = len(m["params"])
    def params_of(m):
        return methods[m]
    for c in l.classes:
        first_field, first_method = c.firsts
        for m in c.members:
            if isinstance(m, tuple) or not m.get("has_code"):
                continue
            w = Walker(m["code"], first_method, first_field, params_of,
                       on_op=lambda op: add("op"),
                       on_num=lambda k, v: add("num_" + k),
                       on_raw=lambda k: add("raw_" + k))
            if m["kind"] == "method":
                ctor = l.name_bytes(m["name"]) == b"<init>"
                if ctor:
                    w.number("sup")
                for _ in range(len(m["params"])):
                    w.number("name")
            w.code()
    print(counts)
