#!/usr/bin/env python3
"""Random questions about types, answered by javac and by `qahwac types`.

    tools/fuzz/questions.py FILES [SEED]

Each file has a few generic classes and 60 methods with one question each: may this value be given to that
variable, cast to that type, compared, tested with `instanceof`, and what is the type of `var x = ...`. Every
method is on a line of its own, so that each question has its own answer. Differences are printed by line.
The files in tests/types are asked first; there every answer counts.
"""
import pathlib, random, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

ROOT = pathlib.Path(__file__).resolve().parents[2]
JAVA = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip() + "/bin/java"
PLAIN = ["String", "Integer", "Number", "Object", "Double", "Character", "Boolean", "CharSequence", "Long", "StringBuilder"]


class Family:
    """Random generic classes: for each its name, the bounds of its parameters, and whether it is an interface."""

    def __init__(self, r):
        self.r, self.classes, self.text = r, [("Comparable", [None], True)], []
        for i in range(r.randint(3, 6)):
            name, face = f"{'IC'[i % 2]}{i}", i % 2 == 0
            params = [f"{p}{i}" for p in "PQ"[: r.choice([0, 1, 1, 1, 2])]]
            bounds = [r.choice([None, None, None, "Number", f"Comparable<{p}>", "Object & Comparable<? super {0}>".format(p)]) for p in params]
            ups = []
            others = [c for c in self.classes if c[2] and c[0] != "Comparable"]
            for c in r.sample(others, min(len(others), r.randint(0, 2))):
                ups.append(self.of(c, params, 1, False))
            above = [c for c in self.classes if not c[2]]
            sup = f" extends {self.of(r.choice(above), params, 1, False)}" if not face and above and r.random() < 0.6 else ""
            if ups:
                sup += (" extends " if face else " implements ") + ", ".join(ups)
            head = "<" + ", ".join(p + (f" extends {b}" if b else "") for p, b in zip(params, bounds)) + ">" if params else ""
            own = params or ["Object"]
            last = r.choice(own)
            body = f"{last} get{i}();" if face else f"{last} f{i}; {own[0]}[] a{i};"
            self.text.append(f"{'interface' if face else 'abstract class'} {name}{head}{sup} {{ {body} }}")
            self.classes.append((name, bounds, face))

    def of(self, c, vars, deep, wild=True):
        """A type of class `c`; raw once in a while."""
        name, bounds, _ = c
        if not bounds or wild and self.r.random() < 0.08:
            return name
        return name + "<" + ", ".join(self.argument(b, vars, deep, wild) for b in bounds) + ">"

    def argument(self, bound, vars, deep, wild):
        r = self.r
        if wild and r.random() < 0.4:
            how = r.choice(["?", "? extends ", "? super "])
            return how if how == "?" else how + self.type(vars, deep - 1)
        if bound and r.random() < 0.8:
            return r.choice(["Integer", "Double", "Long"])
        return self.type(vars, deep - 1)

    def type(self, vars, deep=2):
        r = self.r
        x = r.random()
        if x < 0.1 and deep > 0:
            return self.type(vars, deep - 1) + "[]"
        if vars and x < 0.35:
            return r.choice(vars)
        if deep > 0 and x < 0.8:
            return self.of(r.choice(self.classes), vars, deep)
        return r.choice(PLAIN)


def program(seed):
    r = random.Random(seed)
    f = Family(r)
    lines = [*f.text, "class Q {"]
    fields = {"IC"[i % 2] + str(i): [f"get{i}()"] if i % 2 == 0 else [f"f{i}", f"a{i}", f"a{i}[0]"] for i in range(6)}
    for i in range(60):
        bounds = [r.choice(["", "", " extends Number", " extends Comparable<T>", " extends Object & Comparable<? super T>", " extends " + f.type([], 1).replace("[]", "")])]
        if r.random() < 0.4:
            bounds.append(r.choice(["", " extends T"]))
        vars = ["T", "S"][: len(bounds)]
        a, b = f.type(vars), f.type(vars)
        if r.random() < 0.5:
            # Closer to each other than two random types.
            c = r.choice(f.classes)
            a, b = f.of(c, vars, 2), f.of(r.choice([c, c, r.choice(f.classes)]), vars, 2)
        head = f"<{', '.join(v + b for v, b in zip(vars, bounds))}>"
        member = r.choice(fields.get(a.split("<")[0].split("[")[0], ["hashCode()"])) if "[" not in a else "length"
        ask = r.choice(
            [
                "b = a;",
                "b = a;",
                f"Object o = ({b}) a;",
                f"Object o = ({b}) a;",
                "boolean o = a == b;",
                f"boolean o = a instanceof {b};",
                "var x = c ? a : b;",
                "var x = c ? a : b;",
                "var x = a;",
                f"var x = a.{member};",
                f"b = a.{member};",
                f"a.{member} = b;" if "(" not in member else f"var x = c ? a.{member} : b;",
            ]
        )
        lines.append(f"  {head} void m{i}(boolean c, {a} a, {b} b) {{ {ask} }}")
    return "\n".join([*lines, "}"]) + "\n"


def answers(command, paths):
    run = subprocess.run([*command, *paths], capture_output=True, text=True)
    if run.returncode:
        sys.exit(f"{command[0]} stopped: {run.stderr[:500]}")
    out = run.stdout
    return [[l for l in part.splitlines()[1:] if not l.startswith("not supported yet: generics")] for part in out.split("== ")[1:]]


def compare(paths):
    theirs = answers([JAVA, str(ROOT / "tools/fuzz/Types.java")], paths)
    ours = answers([str(ROOT / "compiler/target/release/qahwac"), "types"], paths)
    found = asked = 0
    for path, a, b in zip(paths, theirs, ours):
        text = pathlib.Path(path).read_text().splitlines()
        if any(int(l.split(":")[0]) <= text.index("class Q {") for l in a if ":" in l):
            continue  # The classes themselves are wrong.
        asked += 60
        # Only the first error of a line counts.
        at = lambda l: int(l.split(":")[0].split(" ")[0]) if l[0].isdigit() else 0
        for n in sorted({at(l) for l in a + b}):
            x, y = [l for l in a if at(l) == n], [l for l in b if at(l) == n]
            if any("bounds" in l and l in y for l in x):
                continue  # The types of what follows such a mistake do not matter.
            if x[:1] != y[:1]:
                found += 1
                if found < 5:
                    print(f"{path}:{n}\n  {text[n - 1].strip() if n else ''}\n  javac: {x[:2]}\n  ours:  {y[:2]}")
    return asked, found


def fixed():
    """How many answers for the files in tests/types differ."""
    paths = [str(p) for p in sorted((ROOT / "tests/types").glob("*.java"))]
    theirs = answers([JAVA, str(ROOT / "tools/fuzz/Types.java")], paths)
    ours = answers([str(ROOT / "compiler/target/release/qahwac"), "types"], paths)
    found = [(p, l) for p, a, b in zip(paths, theirs, ours, strict=True) for l in sorted(set(a) ^ set(b))]
    for p, l in found:
        print(f"{p}: only one of the two says {l}")
    return len(found)


def main():
    count, seed = int(sys.argv[1]), int(sys.argv[2]) if len(sys.argv) > 2 else random.randrange(10**6)
    folder = pathlib.Path(tempfile.mkdtemp(prefix="types-"))
    paths = []
    for i in range(count):
        path = folder / f"Q{i}.java"
        path.write_text(program(f"{seed} {i}"))
        paths.append(str(path))
    with ThreadPoolExecutor(6) as pool:
        results = list(pool.map(compare, [paths[i::6] for i in range(6) if paths[i::6]]))
    asked, found = (sum(x) for x in zip(*results))
    found += fixed()
    print(f"seed {seed}: {count} files, {asked} questions, {found} different")
    return found > 0


if __name__ == "__main__":
    sys.exit(main())
