#!/usr/bin/env python3
"""Damage the test programs at random and compare our first syntax error with javac's.

    tools/fuzz/syntax.py [count] [seed]

Prints each kind of difference with its number of cases and a few example files, kept in target/fuzz-syntax.
"""
import collections, pathlib, random, re, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
SHOW = 3  # examples for each kind of difference
OUT = ROOT / "target/fuzz-syntax"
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


def main():
    count = int(sys.argv[1]) if len(sys.argv) > 1 else 1000
    rng = random.Random(int(sys.argv[2]) if len(sys.argv) > 2 else 1)
    text = (ROOT / "compiler/src/errors.rs").read_text().split("// Names and types")[0]
    syntax = {f"compiler.err.{k}" for k in re.findall(r'^    \w+ "([^"]+)"', text, re.M)}
    sources = sorted((ROOT / "tests").glob("*/*.java"))
    sources = [s for s in sources if s.parent.name != "selftest"]
    shutil.rmtree(OUT, ignore_errors=True)
    OUT.mkdir(parents=True)
    paths = []
    for i in range(count):
        s = rng.choice(sources)
        d = OUT / f"{i:05}"
        d.mkdir()
        (d / s.name).write_text(damage(s.read_text(), rng))
        paths.append(str(d / s.name))
    # A damaged program may loop forever or read input, so javac's answer is all that is wanted here.
    known = {}
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    run = subprocess.run([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java"), *paths], capture_output=True, text=True, check=True)
    for line in run.stdout.splitlines():
        path, _, error = line.partition(" ")
        known[path] = error
    ours = subprocess.run([ROOT / "compiler/target/release/qahwac", "parse", *paths], capture_output=True, text=True)
    if ours.returncode not in (0, 1):
        sys.exit(f"qahwac ended with status {ours.returncode}\n{ours.stderr[-2000:]}")
    kinds, examples, rejected = collections.Counter(), {}, 0
    for line in ours.stdout.splitlines():
        path, _, got = line.partition(" ")
        want = known[path]
        if want.split(": ")[-1] not in syntax:
            want = "ok"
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
    print(f"{count} programs, {rejected} with a syntax error, {sum(kinds.values())} differences")
    return bool(kinds)


if __name__ == "__main__":
    sys.exit(main())
