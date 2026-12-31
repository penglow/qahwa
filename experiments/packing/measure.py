"""Measures packing ideas on the real stored library. Prints sizes in bytes."""
import collections, lzma, math, pathlib, re, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib, parse, pack

ROOT = pathlib.Path(__file__).resolve().parents[2]


def leb(v):
    n = 1
    while v > 127:
        n += 1
        v >>= 7
    return n


def walk_numbers(l):
    names = collections.Counter()
    types = collections.Counter()
    lines = []
    ops = collections.Counter()

    def add_name(n):
        names[n] += 1

    def add_type(n):
        types[n] += 1

    for c in l.classes:
        add_name(c.name)
        if c.package >= 0:
            add_name(c.package)
        for m in c.members:
            if isinstance(m, tuple):
                continue
            add_type(m["ty"])
            add_name(m["name"])
            for t in m["params"] + m["throws"]:
                add_type(t)
    methods = {m["index"]: len(m["params"]) for c in l.classes for m in c.members if not isinstance(m, tuple) and m["kind"] == "method"}

    def params_of(m):
        return methods[m]

    last_line = 0

    def on_op(op):
        ops[op] += 1

    def on_num(kind, v):
        nonlocal last_line
        if kind == "name":
            add_name(v)
        elif kind == "type":
            add_type(v)
        elif kind == "line":
            lines.append(v)

    for c in l.classes:
        first_field, first_method = c.firsts
        for m in c.members:
            if isinstance(m, tuple) or not m.get("has_code"):
                continue
            w = parse.Walker(m["code"], first_method, first_field, params_of, on_op=on_op, on_num=on_num)
            if m["kind"] == "method":
                if l.name_bytes(m["name"]) == b"<init>":
                    w.number("sup")
                for _ in range(len(m["params"])):
                    w.number("name")
            w.code()
    return names, types, lines, ops


def front(names):
    raw = sum(leb(len(n)) + len(n) for n in names)
    ordered = sorted(names)
    packed = 0
    prev = b""
    for n in ordered:
        i = 0
        while i < len(prev) and i < len(n) and prev[i] == n[i]:
            i += 1
        packed += leb(i) + leb(len(n) - i) + len(n) - i
        prev = n
    return raw, packed, leb(len(names)) + packed


def entropy(counter, total=None):
    total = total or sum(counter.values())
    if not total:
        return 0
    bits = 0
    for c in counter.values():
        if c:
            bits -= c * math.log2(c / total)
    return bits


def class_bytes(l):
    return [c.length for c in l.classes]


def simple_names(l):
    out = {}
    for c in l.classes:
        n = l.name_bytes(c.name)
        if n:
            out.setdefault(n.decode("utf-8", "replace"), []).append(c.id)
    return out


def needed(l, files, names):
    text = b"\n".join(pathlib.Path(f).read_bytes() for f in files)
    words = set(re.findall(rb"[A-Za-z_][A-Za-z0-9_]*", text))
    ids = set()
    for w in words:
        for i in names.get(w.decode(), []):
            ids.add(i)
    # Always: Object, String, and what read_library reads at once.
    for c in l.classes:
        n = l.name_bytes(c.name)
        if n in (b"Object", b"String", b"Iterable", b"Iterator"):
            ids.add(c.id)
    # Inheritance: reading a class reads what is above it.
    changed = True
    while changed:
        changed = False
        for i in list(ids):
            for t in l.directs[i]:
                # directs are type numbers; class types are T_OBJECT + id, T_OBJECT = 11
                if t >= 11 and t - 11 < len(l.classes) and t - 11 not in ids:
                    ids.add(t - 11)
                    changed = True
            outer = l.classes[i].outer
            if outer >= 0 and outer not in ids:
                ids.add(outer)
                changed = True
    return ids


def programs():
    files = [ROOT / "tools/speed/Main.java"]
    groups = {
        "speed": files,
        "student": sorted((ROOT / "tests/student").glob("*.java")),
        "programs6": sorted((ROOT / "tests/programs6").glob("*.java")),
    }
    extra = ROOT / "tests/programs"
    if extra.exists():
        groups["programs"] = sorted(extra.glob("*.java"))
    return groups


def main():
    packed = lib.packed_file().read_bytes()
    raw = lib.unpack(packed)
    l = lib.Library(raw)
    print("packed", len(packed), "unpacked", len(raw), "library", len(l.all), "behind", len(raw) - 12 - len(l.all))
    print("xz whole", len(lzma.compress(raw, preset=9 | lzma.PRESET_EXTREME)))
    print("parts names", l.names_end, "classes", l.made_at - l.names_end, "made", l.made_end - l.made_at,
          "uppers", l.uppers_end - l.uppers_at, "directs", l.directs_end - l.directs_at,
          "texts", l.index_at - l.texts_at, "index", l.index_end - l.index_at, "members", l.members_end - l.members_at)
    print("behind jdk", len(l.jdk), "ids", len(l.identifiers), "keys", len(l.keys))

    names, types, lines, ops = walk_numbers(l)
    name_bytes = sum(names[n] * leb(n) for n in names)
    type_bytes = sum(types[n] * leb(n) for n in types)
    print("name uses", sum(names.values()), "bytes", name_bytes, "two-byte", sum(c for n, c in names.items() if n >= 128))
    print("type uses", sum(types.values()), "bytes", type_bytes, "two-byte", sum(c for n, c in types.items() if n >= 128))

    # Frequent names get the small numbers.
    order = [n for n, _ in names.most_common()]
    remap = {old: i for i, old in enumerate(order)}
    new_name_bytes = sum(c * leb(remap[n]) for n, c in names.items())
    print("names by frequency, number bytes", new_name_bytes, "saved", name_bytes - new_name_bytes)

    order_t = [n for n, _ in types.most_common()]
    remap_t = {old: i for i, old in enumerate(order_t)}
    new_type_bytes = sum(c * leb(remap_t[n]) for n, c in types.items())
    print("types by frequency, number bytes", new_type_bytes, "saved", type_bytes - new_type_bytes)

    raw_n, packed_n, with_count = front(l.names)
    print("names stored", raw_n, "front coded sorted", with_count, "saved", raw_n - with_count)

    deltas = 0
    absb = 0
    prev = 0
    for v in lines:
        absb += leb(v)
        d = v - prev
        deltas += leb(d if d >= 0 else ((-d) << 1 | 1))
        prev = v
    print("lines", len(lines), "absolute", absb, "delta", deltas, "saved", absb - deltas)

    print("ops", sum(ops.values()), "distinct", len(ops), "entropy bits", round(entropy(ops), 1))

    # What a compilation always reads: names, headers, types, texts, index.
    always = l.members_at
    print("always prefix", always, "members", len(l.all) - always)

    names_map = simple_names(l)
    groups = programs()
    usage = collections.Counter()
    per = {}
    for g, files in groups.items():
        ids = set()
        for f in files:
            got = needed(l, [f], names_map)
            ids |= got
            for i in got:
                usage[i] += 1
        per[g] = ids
        mem = sum(l.classes[i].length for i in ids)
        print(f"classes {g}: {len(ids)} of {len(l.classes)}, members {mem}, always+members {always + mem}")

    common = [i for i, n in usage.items() if n >= max(1, sum(len(v) for v in groups.values()) // 2)]
    # Classes used by at least half of the programs.
    nprog = sum(len(v) for v in groups.values())
    half = [i for i in range(len(l.classes)) if usage[i] * 2 >= nprog]
    print("programs", nprog, "classes in half", len(half), "member bytes", sum(l.classes[i].length for i in half))
    rare = [i for i in range(len(l.classes)) if usage[i] == 0]
    print("classes never named", len(rare), "member bytes", sum(l.classes[i].length for i in rare))

    speed = per["speed"]
    print("speed classes", len(speed), "member bytes", sum(l.classes[i].length for i in speed))

    # Size of members of the most used classes.
    top = usage.most_common(15)
    print("top classes:")
    for i, n in top:
        print(" ", n, l.name_bytes(l.classes[i].name).decode(), l.classes[i].length)

    out = pathlib.Path("/tmp/qahwa-pack")
    out.mkdir(exist_ok=True)
    (out / "raw.bin").write_bytes(raw)
    (out / "lib.bin").write_bytes(l.all)
    (out / "always.bin").write_bytes(raw[:12 + always])
    print("wrote", out)


if __name__ == "__main__":
    main()
