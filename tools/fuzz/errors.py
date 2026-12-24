#!/usr/bin/env python3
"""Damage the test programs at random and compare our first error with javac's.

    tools/fuzz/errors.py syntax|meaning [count] [seed]

`syntax` changes any token and compares syntax errors only. `meaning` replaces names, types, literals and
operators by others of their kind and moves statements, so that most programs still parse, and compares all
errors. Prints each kind of difference with its number of cases and a few example files, which are kept in
target/fuzz-MODE-SEED.
"""
import collections, pathlib, random, re, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
SHOW = 3  # examples for each kind of difference
TOKEN = re.compile(r'"""[\s\S]*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|//[^\n]*|/\*[\s\S]*?\*/|[A-Za-z_$][\w$]*|\d[\w.]*|\s+|>>>?=?|<<=?|->|::|\+\+|--|&&|\|\||[-+*/%&|^!=<>]=|.')
EXTRA = "; , . ( ) { } [ ] = + - * / < > ? : -> :: ++ -- ! ~ @ if else while for do switch case default return break continue int long void class static final new this x 1 2.5 'a' \"s\" true null try catch finally throw yield var".split()


def damage(text, rng):
    tokens = TOKEN.findall(text)
    solid = [i for i, t in enumerate(tokens) if t.strip() and not t.startswith(("//", "/*"))]
    for _ in range(rng.choice([1, 1, 1, 2])):
        i, j = rng.choice(solid), rng.choice(solid)
        kind = rng.randrange(5)
        if kind == 0:
            tokens[i] = ""
        elif kind == 1:
            tokens[i] += " " + tokens[i]
        elif kind == 2:
            tokens[i], tokens[j] = tokens[j], tokens[i]
        elif kind == 3:
            tokens[i] = rng.choice(EXTRA)
        else:
            tokens[i] += " " + rng.choice(EXTRA)
    return "".join(tokens)


KINDS = [
    "int long short byte char float double boolean void var String".split(),
    "+ - * / % & | ^ << >> >>> < > <= >= == != && ||".split(),
    "= += -= *= /= %= &= |= ^= <<= >>= >>>=".split(),
    "++ -- - ~ ! +".split(),
    "0 1 2 -1 127 128 200 40000 70000 1L 1.5 2f 'a' '\\n' true false null \"s\" 1+1 (byte)1 args.length".split(),
    "break; continue; return; return 1; ; {} yield 1; int x; int x = 1; final int x; x = 1; x++;".replace("; ", ";|").split("|"),
    ["", "final ", "static ", "private "],
]


def distort(text, rng):
    """Like damage, but the result usually still parses."""
    for _ in range(rng.choice([1, 1, 2])):
        tokens = TOKEN.findall(text)
        solid = [i for i, t in enumerate(tokens) if t.strip() and not t.startswith(("//", "/*"))]
        names = [i for i in solid if re.match(r"[a-z]\w*$", tokens[i]) and tokens[i] not in EXTRA + KINDS[0] + ["public", "out", "println"]]
        ends = [i for i in solid if tokens[i] in (";", "{", "}")]
        kind = rng.randrange(8)
        if kind == 0 and names:
            tokens[rng.choice(names)] = tokens[rng.choice(names)]
        elif kind <= 4:
            i = rng.choice(solid)
            t = tokens[i]
            if re.match(r"\d|['\"]|true$|false$", t):
                tokens[i] = rng.choice(KINDS[4])
            else:
                same = [k for k in KINDS[:4] if t in k]
                if not same:
                    continue
                tokens[i] = rng.choice(rng.choice(same))
        elif kind == 5:
            tokens[rng.choice(ends)] += " " + rng.choice(KINDS[5])
        elif kind == 6 and len(ends) > 2:
            # Move, copy or delete a statement.
            a = rng.randrange(len(ends) - 1)
            piece = "".join(tokens[ends[a] + 1 : ends[a + 1] + 1])
            if piece.count("{") != piece.count("}") or piece.count("(") != piece.count(")"):
                continue
            if rng.random() < 0.7:
                tokens[ends[a] + 1 : ends[a + 1] + 1] = [" "] * (ends[a + 1] - ends[a])
            if rng.random() < 0.7:
                tokens[rng.choice(ends)] += piece
        else:
            tokens[rng.choice(ends)] += " " + rng.choice(KINDS[6])
        text = "".join(tokens)
    return text


def main():
    mode = sys.argv[1]
    count = int(sys.argv[2]) if len(sys.argv) > 2 else 1000
    seed = int(sys.argv[3]) if len(sys.argv) > 3 else 1
    rng = random.Random(seed)
    OUT = ROOT / f"target/fuzz-{mode}-{seed}"
    text = (ROOT / "compiler/src/errors.rs").read_text().split("// Names and types")[0]
    syntax = {f"compiler.err.{k}" for k in re.findall(r'^    \w+ "([^"]+)"', text, re.M)}
    sources = sorted((ROOT / "tests").glob("*/*.java"))
    sources = [s for s in sources if s.parent.name in (["flow", "numbers"] if mode == "meaning" else ["flow", "numbers", "student"])]
    shutil.rmtree(OUT, ignore_errors=True)
    OUT.mkdir(parents=True)
    paths = []
    for i in range(count):
        s = rng.choice(sources)
        d = OUT / f"{i:05}"
        d.mkdir()
        (d / s.name).write_text((distort if mode == "meaning" else damage)(s.read_text(), rng))
        paths.append(str(d / s.name))
    # A damaged program may loop forever or read input, so javac's answer is all that is wanted here.
    known = {}
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    run = subprocess.run([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java"), *paths], capture_output=True, text=True, check=True)
    for line in run.stdout.splitlines():
        path, _, error = line.partition(" ")
        known[path] = error
    ours = subprocess.run([ROOT / "compiler/target/release/qahwac", "check" if mode == "meaning" else "parse", *paths], capture_output=True, text=True)
    if ours.returncode not in (0, 1):
        sys.exit(f"qahwac ended with status {ours.returncode}\n{ours.stderr[-2000:]}")
    kinds, examples, rejected, skipped = collections.Counter(), {}, 0, 0
    for line in ours.stdout.splitlines():
        path, _, got = line.partition(" ")
        want = known[path]
        if mode == "syntax" and want.split(": ")[-1] not in syntax:
            want = "ok"
        if got.startswith("not supported"):
            skipped += 1
            continue
        rejected += want != "ok"
        if got != want:
            a, b = want.split(": ")[-1], got.split(": ")[-1]
            kind = f"javac {a}, ours {b}" if a != b else f"{a}: other position"
            kinds[kind] += 1
            examples.setdefault(kind, []).append((path, want.split(": ")[0], got.split(": ")[0]))
    for kind, n in kinds.most_common():
        print(f"{n:5}  {kind}")
        for path, want, got in examples[kind][:SHOW]:
            line = int((want if want != "ok" else got).split(":")[0])
            shown = pathlib.Path(path).read_text().split("\n")[line - 1].strip()
            print(f"       {shown}\n         javac {want}, ours {got}, {pathlib.Path(path).relative_to(ROOT)}")
    print(f"{count} programs, {skipped} not supported yet, {rejected} others rejected, {sum(kinds.values())} differences")
    return bool(kinds)


if __name__ == "__main__":
    sys.exit(main())
