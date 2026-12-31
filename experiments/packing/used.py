"""Counts which library classes a compilation reads. Needs a native build that prints `read ID`."""
import collections, os, pathlib, subprocess, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import lib

ROOT = pathlib.Path(__file__).resolve().parents[2]
QAHWAC = ROOT / "compiler/target/release/qahwac"


def reads(path):
    env = os.environ.copy()
    env["QAHWA_READ"] = "1"
    r = subprocess.run([str(QAHWAC), "compile", str(path), "/tmp/qahwa-used.wasm"], capture_output=True, env=env)
    ids = []
    for line in r.stderr.decode().splitlines():
        if line.startswith("read "):
            ids.append(int(line.split()[1]))
    return ids, r.returncode


def main():
    l = lib.load()
    groups = {
        "speed": [ROOT / "tools/speed/Main.java"],
        "student": sorted((ROOT / "tests/student").glob("*.java")),
        "programs6": sorted(p for p in (ROOT / "tests/programs6").glob("*.java") if not p.name.startswith("Bad")),
    }
    usage = collections.Counter()
    nprog = 0
    for g, files in groups.items():
        union = set()
        sizes = []
        for f in files:
            ids, status = reads(f)
            if not ids and status != 0:
                continue
            nprog += 1
            union.update(ids)
            for i in set(ids):
                usage[i] += 1
            mem = sum(l.classes[i].length for i in set(ids) if i < len(l.classes))
            sizes.append((len(set(ids)), mem, f.name))
        mem = sum(l.classes[i].length for i in union)
        print(f"{g}: programs {len(sizes)}, union classes {len(union)}, member bytes {mem}")
        if g == "speed" and sizes:
            print("  speed", sizes[0])
        sizes.sort()
        if sizes:
            print("  least", sizes[0], "most", sizes[-1])
    print("programs counted", nprog)
    half = [i for i in range(len(l.classes)) if usage[i] * 2 >= nprog]
    print("in half", len(half), "member bytes", sum(l.classes[i].length for i in half))
    never = [i for i in range(len(l.classes)) if usage[i] == 0]
    print("never", len(never), "member bytes", sum(l.classes[i].length for i in never))
    print("top:")
    for i, n in usage.most_common(20):
        print(f"  {n:3} {l.name_bytes(l.classes[i].name).decode()} {l.classes[i].length}")
    pathlib.Path("/tmp/qahwa-pack/usage.txt").write_text(
        "\n".join(f"{i} {usage[i]} {l.classes[i].length} {l.name_bytes(l.classes[i].name).decode()}" for i in range(len(l.classes)))
    )


if __name__ == "__main__":
    main()
