#!/usr/bin/env python3
"""Compare `not.exhaustive` with javac for random switches over records with three components and nesting.

    python3 experiments/sealed/triples.py --compiler tools/qahwac [--seed N] [--programs N]
"""
import argparse, pathlib, random, shlex, subprocess, tempfile, time
from families import compiler_answers, javac_answers

DECLS = """sealed interface S permits X, Y, Z {} record X() implements S {} record Y(S in) implements S {} record Z(boolean b, S in) implements S {}
    enum E { P, Q } sealed interface G<T> permits L, M {} record L<T>(T v) implements G<T> {} record M<T>(G<T> a, G<T> b) implements G<T> {}
    record T3(S a, S b, S c) {} record T2(S a, G<S> g) {}"""


def pattern(rng, kind, deep):
    """A pattern for a component of this kind: mostly narrow ones, so that whole sets are likely enough."""
    n = pattern.count = getattr(pattern, "count", 0) + 1
    if deep > 2 or rng.random() < 0.3:
        return rng.choice(["var v%d", {"S": "S v%d", "G": "G<S> v%d"}[kind]]) % n
    if kind == "S":
        return rng.choice([lambda: f"X v{n}", lambda: f"Y v{n}", lambda: f"Z v{n}", lambda: "X()", lambda: f"Y({pattern(rng, 'S', deep + 1)})", lambda: f"Z(boolean v{n}, {pattern(rng, 'S', deep + 1)})"])()
    return rng.choice([lambda: f"L<S> v{n}", lambda: f"M<S> v{n}", lambda: f"L<S>({pattern(rng, 'S', deep + 1)})", lambda: f"M<S>({pattern(rng, 'G', deep + 1)}, {pattern(rng, 'G', deep + 1)})"])()


def split(rng, kind, deep):
    """Patterns that together fit everything."""
    n = pattern.count = getattr(pattern, "count", 0) + 1
    if deep > 1 or rng.random() < 0.4:
        return [rng.choice(["var v%d", {"S": "S v%d", "G": "G<S> v%d"}[kind]]) % n]
    if kind == "S":
        return [f"X v{n}"] + [f"Y({p})" for p in split(rng, "S", deep + 1)] + [f"Z(var v{n}, {p})" for p in split(rng, "S", deep + 1)]
    return [f"L<S>({p})" for p in split(rng, "S", deep + 1)] + rows(rng, "M<S>", "GG", deep + 1)


def rows(rng, name, kinds, deep):
    all = [""]
    for i, k in enumerate(kinds):
        # Another split for each start makes the sets that are hard.
        all = [(a + ", " if i else "") + p for a in all for p in split(rng, k, deep + (len(all) > 6))]
    return [f"{name}({a})" for a in all]


def program(rng, pid):
    name, kinds = rng.choice([("T3", "SSS"), ("T2", "SG")])
    cases = rows(rng, name, kinds, 0)
    while len(cases) > 14:
        # `javac` needs minutes for some larger ones.
        cases = rows(rng, name, kinds, 0)
    rng.shuffle(cases)
    for _ in range(rng.choice([0, 0, 1, 1, 2])):
        if len(cases) > 1:
            cases.pop()
    for _ in range(rng.choice([0, 0, 1])):
        cases.insert(0, f"{name}({', '.join(pattern(rng, k, 0) for k in kinds)})")
    lines = "\n".join(f"            case {c} -> {i};" for i, c in enumerate(cases))
    return pid, "expr", name, f"class {pid} {{\n    {DECLS}\n    static int f({name} s) {{\n        return switch (s) {{\n{lines}\n        }};\n    }}\n}}\n"


parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--seed", type=int, default=1)
parser.add_argument("--programs", type=int, default=300)
parser.add_argument("--compiler", required=True)
args = parser.parse_args()
java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
rng = random.Random(args.seed)
programs = [program(rng, f"T{i:04}") for i in range(args.programs)]
with tempfile.TemporaryDirectory(prefix="qahwa-triples-") as name:
    start = time.time()
    expected = javac_answers(programs, java, pathlib.Path(name))
    middle = time.time()
    got = compiler_answers(programs, shlex.split(args.compiler), pathlib.Path(name))
    print(f"javac {middle - start:.1f} s, compiler {time.time() - middle:.1f} s")
bad = [p for p in programs if expected[p[0]] != got[p[0]]]
for pid, _, _, text in bad[:3]:
    print(f"{text}javac {expected[pid]}, compiler {got[pid]}\n")
kinds = {}
for a in expected.values():
    kinds[a.split(": ")[-1]] = kinds.get(a.split(": ")[-1], 0) + 1
print(f"{len(programs)} programs {kinds}, {len(bad)} differ")
