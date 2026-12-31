"""Splits the stored library into streams by kind of byte, then packs each stream."""
import pathlib, subprocess, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib, parse

PACK = pathlib.Path(__file__).resolve().parent / "exp/target/release/packexp"
OUT = pathlib.Path("/tmp/qahwa-pack")


def pack(data):
    p = OUT / "stream.bin"
    p.write_bytes(data or b"\0")
    r = subprocess.run([str(PACK), str(p), "64", "1"], capture_output=True, text=True)
    words = r.stdout.split()
    return int(words[words.index("packed") + 1])


def leb_bytes(v):
    out = bytearray()
    while v > 127:
        out.append(v & 127 | 128)
        v >>= 7
    out.append(v)
    return bytes(out)


class Split(parse.Walker):
    def __init__(self, *a, streams):
        super().__init__(*a)
        self.streams = streams
        self.after_op = True

    def byte(self):
        b = parse.Walker.byte(self)
        self.streams["ops"].append(b)
        self.after_op = True
        return b

    def number(self, kind):
        v = shift = 0
        raw = bytearray()
        while True:
            b = parse.Walker.byte(self)
            raw.append(b)
            v |= (b & 127) << shift
            shift += 7
            if b < 128:
                break
        self.on_num(kind, v)
        key = {"name": "names", "type": "types", "local": "locals"}.get(kind, "nums")
        self.streams[key].extend(raw)
        self.after_op = False
        return v

    def bytes(self, n, kind="raw"):
        b = self.d[self.at:self.at + n]
        self.at += n
        self.streams["raw"].extend(b)
        return b


def main():
    l = lib.load()
    streams = {k: bytearray() for k in ["head", "ops", "names", "types", "locals", "nums", "raw", "code"]}
    streams["head"].extend(l.all[: l.members_at])
    methods = {m["index"]: len(m["params"]) for c in l.classes for m in c.members if not isinstance(m, tuple) and m["kind"] == "method"}

    def params_of(m):
        return methods[m]

    for c in l.classes:
        first_field, first_method = c.firsts
        # Keep member records other than code in head-like member stream: rebuild without code bytes.
        streams["head"].append(0)  # placeholder replaced below
    # Simpler: members without splitting records; only split inside code.
    streams["head"] = bytearray(l.all[: l.members_at])
    members = bytearray()
    for c in l.classes:
        r = lib.Reader(l.all, c.code_at)
        end = c.code_at + c.length
        members.append(0)  # dummy to keep structure? we'll store original member bytes with code removed
    # Walk members and copy non-code bytes to members stream, code to split streams.
    members = bytearray()
    for c in l.classes:
        r = lib.Reader(l.all, c.code_at)
        start = r.at
        count = r.number()
        members.extend(l.all[start:r.at])
        for _ in range(count):
            s = r.at
            kind = r.number()
            if kind & 7 == 0:
                r.number()
                members.extend(l.all[s:r.at])
                continue
            r.number()
            if kind & 2:
                cnt = r.number()
                if cnt & 1:
                    r.number()
                for _ in range(cnt >> 2):
                    r.number()
                if cnt & 2:
                    n = r.number()
                    for _ in range(n):
                        r.number()
            r.number()
            members.extend(l.all[s:r.at])
            if kind & 1:
                n = r.number()
                members.extend(leb_bytes(n))
                code = l.all[r.at:r.at + n]
                r.at += n
                m = None
                # find member dict
        # fallback if walk fails: just pack original
    # Use parsed members instead.
    streams = {k: bytearray() for k in ["head", "ops", "names", "types", "locals", "nums", "raw", "members"]}
    streams["head"].extend(l.all[: l.members_at])
    for c in l.classes:
        b = bytearray()
        # re-encode member headers, split code
        def put(v, into=b):
            into.extend(leb_bytes(v))
        put(len(c.members))
        for m in c.members:
            if isinstance(m, tuple):
                put(0)
                put(m[1])
                continue
            is_method = m["kind"] == "method"
            kind = m["flags"] << 3 | (2 if is_method else 0) | (4 if m.get("plain") else 0) | (1 if m.get("has_code") else 0)
            put(kind)
            put(m["ty"])
            if is_method:
                cnt = len(m["params"]) << 2 | (1 if m["own"] else 0) | (2 if m["throws"] else 0)
                put(cnt)
                if m["own"]:
                    put(m["own"])
                for t in m["params"]:
                    put(t)
                if m["throws"]:
                    put(len(m["throws"]))
                    for t in m["throws"]:
                        put(t)
            put(m["name"])
            if m.get("has_code"):
                put(len(m["code"]))
                w = Split(m["code"], c.firsts[1], c.firsts[0], params_of, streams=streams)
                if is_method:
                    if l.name_bytes(m["name"]) == b"<init>":
                        v = parse.Walker.number(w, "sup")
                        streams["nums"].extend(leb_bytes(v))
                    for _ in range(len(m["params"])):
                        w.number("name")
                w.code()
        streams["members"].extend(b)
    total_raw = sum(len(v) for v in streams.values())
    print("split raw", total_raw, "original library", len(l.all))
    packed = 0
    for k, v in streams.items():
        n = pack(bytes(v))
        packed += n
        print(f"  {k:8} raw {len(v):7} packed {n:7}")
    print("streams packed", packed, "plus behind separately")
    behind = 0
    for part in (l.jdk, l.identifiers, l.keys):
        behind += pack(part)
    print("behind packed", behind, "total", packed + behind + 12)


if __name__ == "__main__":
    main()
