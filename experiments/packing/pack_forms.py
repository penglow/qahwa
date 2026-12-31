"""Packs rewritten libraries and a few block layouts with the experiment packer."""
import os, pathlib, subprocess, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = pathlib.Path(__file__).resolve().parent / "exp/target/release/packexp"
OUT = pathlib.Path("/tmp/qahwa-pack")
QAHWAC = ROOT / "compiler/target/release/qahwac"


def pack(path, cand=64, contexts=1):
    r = subprocess.run([str(PACK), str(path), str(cand), str(contexts)], capture_output=True, text=True)
    words = r.stdout.split()
    return int(words[words.index("packed") + 1])


def joined(library_bytes):
    raw = lib.unpack(lib.packed_file().read_bytes())
    L = lib.Library(raw)
    jdk_at = 12 + len(library_bytes)
    ids_at = jdk_at + len(L.jdk)
    keys_at = ids_at + len(L.identifiers)
    out = bytearray()
    for n in (jdk_at, ids_at, keys_at):
        out.extend(n.to_bytes(4, "little"))
    out.extend(library_bytes)
    out.extend(L.jdk)
    out.extend(L.identifiers)
    out.extend(L.keys)
    return bytes(out)


def speed_ids():
    env = os.environ.copy()
    env["QAHWA_READ"] = "1"
    r = subprocess.run([str(QAHWAC), "compile", str(ROOT / "tools/speed/Main.java"), "/tmp/qahwa-used.wasm"], capture_output=True, env=env)
    ids = []
    for line in r.stderr.decode().splitlines():
        if line.startswith("read "):
            ids.append(int(line.split()[1]))
    return sorted(set(ids))


def gather(L, ids):
    b = bytearray()
    for i in ids:
        c = L.classes[i]
        b.extend(L.all[c.code_at : c.code_at + c.length])
    return bytes(b)


def main():
    raw = lib.unpack(lib.packed_file().read_bytes())
    L = lib.Library(raw)
    print("baseline packed", len(lib.packed_file().read_bytes()))
    whole = OUT / "raw.bin"
    whole.write_bytes(raw)
    for cand, ctx in [(64, 1), (128, 1), (64, 2), (64, 4), (256, 1)]:
        print("whole", "cand", cand, "ctx", ctx, pack(whole, cand, ctx))

    for name in ["same", "freq-names", "freq-types", "line-delta", "front-names", "freq-both", "dense"]:
        lib_bytes = (OUT / f"{name}.bin").read_bytes()
        block = joined(lib_bytes)
        p = OUT / f"{name}.block"
        p.write_bytes(block)
        print(name, "unpacked", len(block), "packed", pack(p))

    always = raw[: 12 + L.members_at]
    (OUT / "always.bin").write_bytes(always)
    print("always unpacked", len(always), "packed", pack(OUT / "always.bin"))
    members = L.all[L.members_at :]
    (OUT / "members.bin").write_bytes(members)
    print("members unpacked", len(members), "packed", pack(OUT / "members.bin"))
    for part, data in [("jdk", L.jdk), ("ids", L.identifiers), ("keys", L.keys)]:
        p = OUT / f"{part}.bin"
        p.write_bytes(data)
        print(part, "unpacked", len(data), "packed", pack(p))

    ids = speed_ids()
    print("speed classes", len(ids), "members", sum(L.classes[i].length for i in ids))
    (OUT / "speed-members.bin").write_bytes(gather(L, ids))
    print("speed members packed alone", pack(OUT / "speed-members.bin"))
    rest = [i for i in range(len(L.classes)) if i not in set(ids)]
    (OUT / "rest-members.bin").write_bytes(gather(L, rest))
    print("rest classes", len(rest), "members packed alone", pack(OUT / "rest-members.bin"))
    # Dictionary approximation: pack always+speed members, subtract always.
    both = always + (OUT / "speed-members.bin").read_bytes()
    (OUT / "always-speed.bin").write_bytes(both)
    print("always+speed packed", pack(OUT / "always-speed.bin"), "minus always", pack(OUT / "always-speed.bin") - pack(OUT / "always.bin"))

    usage = {}
    text = pathlib.Path("/tmp/qahwa-pack/usage.txt").read_text().splitlines()
    for line in text:
        i, n, length, name = line.split(" ", 3)
        usage[int(i)] = int(n)
    used = [i for i in range(len(L.classes)) if usage.get(i, 0) > 0]
    never = [i for i in range(len(L.classes)) if usage.get(i, 0) == 0]
    (OUT / "used-members.bin").write_bytes(gather(L, used))
    (OUT / "never-members.bin").write_bytes(gather(L, never))
    print("used classes", len(used), "members", (OUT / "used-members.bin").stat().st_size, "packed", pack(OUT / "used-members.bin"))
    print("never classes", len(never), "members", (OUT / "never-members.bin").stat().st_size, "packed", pack(OUT / "never-members.bin"))

    sample = 0
    raw_s = 0
    for c in L.classes[:20]:
        p = OUT / "one.bin"
        data = L.all[c.code_at : c.code_at + c.length] or b"\0"
        p.write_bytes(data)
        sample += pack(p)
        raw_s += len(data)
    print("first 20 classes packed alone", sample, "raw", raw_s)

    # Groups of 8 classes in library order.
    grouped = 0
    for i in range(0, len(L.classes), 8):
        p = OUT / "group.bin"
        p.write_bytes(gather(L, range(i, min(i + 8, len(L.classes)))) or b"\0")
        grouped += pack(p)
    print("groups of 8 classes, packed members", grouped)


if __name__ == "__main__":
    main()
