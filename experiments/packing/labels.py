"""Writes a context label for each byte of the joined library block."""
import pathlib, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib, parse

OUT = pathlib.Path("/tmp/qahwa-pack")


class Lab(parse.Walker):
    def __init__(self, code, fm, ff, po, base, lab):
        super().__init__(code, fm, ff, po)
        self.base = base
        self.lab = lab

    def byte(self):
        self.lab[self.base + self.at] = 1
        return parse.Walker.byte(self)

    def number(self, kind):
        v = shift = 0
        while True:
            self.lab[self.base + self.at] = 2
            b = parse.Walker.byte(self)
            v |= (b & 127) << shift
            shift += 7
            if b < 128:
                break
        return v

    def bytes(self, n, kind="raw"):
        for i in range(n):
            self.lab[self.base + self.at + i] = 3
        return parse.Walker.bytes(self, n, kind)


def main():
    raw = lib.unpack(lib.packed_file().read_bytes())
    l = lib.Library(raw)
    lab = bytearray(len(raw))  # 0 = header, tables, behind
    methods = {m["index"]: len(m["params"]) for c in l.classes for m in c.members if not isinstance(m, tuple) and m["kind"] == "method"}

    def params_of(m):
        return methods[m]

    base = 12
    for c in l.classes:
        ff, fm = c.firsts
        for m in c.members:
            if isinstance(m, tuple) or not m.get("has_code"):
                continue
            w = Lab(m["code"], fm, ff, params_of, base + m["code_at"], lab)
            if m["kind"] == "method":
                if l.name_bytes(m["name"]) == b"<init>":
                    v = shift = 0
                    while True:
                        lab[base + m["code_at"] + w.at] = 2
                        b = parse.Walker.byte(w)
                        v |= (b & 127) << shift
                        shift += 7
                        if b < 128:
                            break
                for _ in range(len(m["params"])):
                    w.number("name")
            w.code()
    OUT.mkdir(exist_ok=True)
    (OUT / "raw.lab").write_bytes(lab)
    print("labels", len(lab), "ops", lab.count(1), "nums", lab.count(2), "raw", lab.count(3), "other", lab.count(0))


if __name__ == "__main__":
    main()
