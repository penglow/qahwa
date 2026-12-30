#!/usr/bin/env python3
"""Random sealed families with random switches, and javac's exhaustiveness answer.

    python3 experiments/sealed/families.py [--seed N] [--programs N]
    python3 experiments/sealed/families.py --compiler COMMAND [--seed N] [--programs N]

Every printed line is `<id> <form> <family> => <answer>`: `ok`, `not.exhaustive`,
`not.exhaustive.statement`, or another javac key.  With --compiler, compiles every generated
program with `COMMAND compile FILE.java OUT.wasm` (same contract as tools/tests check) and
prints the programs whose first error differs from javac's.
"""
import argparse
import concurrent.futures
import pathlib
import random
import re
import shlex
import subprocess
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
ERROR = re.compile(r"^([^:]+\.java):(\d+):(\d+): compiler\.err\.([\w.-]+)", re.M)


def cand(text, guard=True, broad=False):
    return {"text": text, "guard": guard, "broad": broad}


def family_iface(rng):
    kinds = rng.sample(["class", "record", "enum"], rng.randint(2, 3))
    decls, names = [], []
    for kind in kinds:
        if kind == "class":
            decls.append("    static final class A implements I {}")
            names.append("A")
        elif kind == "record":
            decls.append("    record R(int x) implements I {}")
            names.append("R")
        else:
            if rng.random() < 0.4:
                decls.append("    enum E implements I { X { }, Y }")
            else:
                decls.append("    enum E implements I { X, Y }")
            names.append("E")
    decls.insert(0, f"    sealed interface I permits {', '.join(names)} {{}}")
    cases = []
    for n in names:
        if n == "E" and rng.random() < 0.5:
            cases += [cand("E.X", False), cand("E.Y", False)]
        else:
            var = {"A": "a", "R": "r", "E": "e"}[n]
            cases.append(cand(f"{n} {var}"))
    cases += [cand("I i", broad=True), cand("Object o", broad=True)]
    return "iface", decls, [{"type": "I", "cases": cases}]


def family_abstract_class(rng):
    decls = [
        "    sealed abstract static class S permits A, B, NS {}",
        "    static final class A extends S {}",
        "    static final class B extends S {}",
        "    static non-sealed class NS extends S {}",
        "    static final class NSub extends NS {}",
    ]
    cases = [cand("A a"), cand("B b"), cand("NS n"), cand("NSub m"), cand("S s", broad=True), cand("Object o", broad=True)]
    return "abstract-class", decls, [{"type": "S", "cases": cases}]


def family_concrete_class(rng):
    decls = [
        "    sealed static class S permits A, B {}",
        "    static final class A extends S {}",
        "    static final class B extends S {}",
    ]
    cases = [cand("A a"), cand("B b"), cand("S s", broad=True), cand("Object o", broad=True)]
    return "concrete-class", decls, [{"type": "S", "cases": cases}]


def family_record_box(rng):
    leaves = rng.sample(["A", "B", "C"], rng.randint(2, 3))
    decls = [f"    sealed interface I permits {', '.join(leaves)} {{}}"]
    for n in leaves:
        decls.append(f"    static final class {n} implements I {{}}")
    decls.append("    record Box(I i) {}")
    cases = [cand(f"Box({n} x{n})") for n in leaves]
    cases += [cand("Box(I i)", broad=True), cand("Box b", broad=True), cand("Object o", broad=True)]
    return "record-box", decls, [{"type": "Box", "cases": cases}]


def family_record_deep(rng):
    decls = [
        "    sealed interface I permits A, B {}",
        "    static final class A implements I {}",
        "    static final class B implements I {}",
        "    record Box(I i) {}",
        "    record Wrap(Box b) {}",
        "    record Outer(Wrap w) {}",
    ]
    box = [cand("Box(A a)"), cand("Box(B b)"), cand("Box(I i)", broad=True), cand("Box box", broad=True)]
    wrap = [cand("Wrap(Box(A a))"), cand("Wrap(Box(B b))"), cand("Wrap(Box(I i))", broad=True),
            cand("Wrap(Box box)", broad=True), cand("Wrap w", broad=True)]
    outer = [cand("Outer(Wrap(Box(A a)))"), cand("Outer(Wrap(Box(B b)))"), cand("Outer(Wrap(Box(I i)))", broad=True),
             cand("Outer(Wrap(Box box))", broad=True), cand("Outer(Wrap w)", broad=True), cand("Outer o", broad=True)]
    return "record-deep", decls, [
        {"type": "Box", "cases": box},
        {"type": "Wrap", "cases": wrap},
        {"type": "Outer", "cases": outer},
    ]


def family_record_pair(rng):
    decls = [
        "    sealed interface I permits A, B {}",
        "    static final class A implements I {}",
        "    static final class B implements I {}",
        "    record Pair(I a, I b) {}",
    ]
    cases = [cand("Pair(A a, A b)"), cand("Pair(A a, B b)"), cand("Pair(B a, A b)"), cand("Pair(B a, B b)"),
             cand("Pair(A a, I y)"), cand("Pair(B b, I y)"), cand("Pair(I x, I y)", broad=True), cand("Pair p", broad=True)]
    return "record-pair", decls, [{"type": "Pair", "cases": cases}]


def family_record_generic(rng):
    decls = ["    record Test<X>(Object o, X x) {}"]
    cases = [cand("Test<String>(Object o, String s)", broad=True), cand("Test(var o, var s)", broad=True),
             cand("Test(Object o, String s)", broad=True), cand("Test<?>(Object o, String s)"),
             cand("Test<String>(String o, String s)")]
    return "record-generic", decls, [{"type": "Test<String>", "cases": cases}]


def family_generic(rng):
    decls = [
        "    sealed interface G<T> permits GA, GB, GC {}",
        "    static final class GA implements G<String> {}",
        "    static final class GB implements G<Integer> {}",
        "    record GC<X>(X x) implements G<X> {}",
    ]
    selectors = [
        {"type": "G<String>", "cases": [cand("GA a"), cand("GC(var x)"), cand("GC<?> c"), cand("Object o", broad=True)] + ([cand("GB b")] if rng.random() < 0.3 else [])},
        {"type": "G<Integer>", "cases": [cand("GB b"), cand("GC(var x)"), cand("GC<?> c"), cand("Object o", broad=True)] + ([cand("GA a")] if rng.random() < 0.3 else [])},
        {"type": "G<?>", "cases": [cand("GA a"), cand("GB b"), cand("GC(var x)"), cand("GC<?> c"), cand("Object o", broad=True)]},
        {"type": "G<? extends Number>", "cases": [cand("GB b"), cand("GC(var x)"), cand("GC<?> c"), cand("Object o", broad=True)]},
        {"type": "G<? super String>", "cases": [cand("GA a"), cand("GC(var x)"), cand("GC<?> c"), cand("Object o", broad=True)]},
    ]
    return "generic", decls, selectors


def family_enum_sealed(rng):
    decls = [
        "    sealed interface I permits E, A {}",
        "    enum E implements I { X, Y }",
        "    static final class A implements I {}",
    ]
    cases = [cand("E.X", False), cand("E.Y", False), cand("E e"), cand("A a"), cand("I i", broad=True), cand("Object o", broad=True)]
    return "enum-sealed", decls, [{"type": "I", "cases": cases}]


def family_diamond(rng):
    nonsealed = rng.random() < 0.4
    a = "static non-sealed class" if nonsealed else "static final class"
    decls = [
        "    sealed interface I permits A {}",
        "    sealed interface J permits A {}",
        f"    {a} A implements I, J {{}}",
    ]
    cases = [cand("A a"), cand("J j", broad=True), cand("I i", broad=True), cand("Object o", broad=True)]
    return ("diamond-nonsealed" if nonsealed else "diamond"), decls, [
        {"type": "I", "cases": cases},
        {"type": "J", "cases": cases},
    ]


def family_intersection(rng):
    decls = [
        "    sealed interface S1 permits A, B {}",
        "    interface J {}",
        "    static final class A implements S1, S2, J {}",
        "    static final class B implements S1 {}",
        "    sealed interface S2 permits A {}",
    ]
    sealed_cases = [cand("A a", broad=True), cand("S2 s", broad=True), cand("S1 s", broad=True), cand("Object o", broad=True), cand("B b")]
    j_cases = [cand("A a"), cand("B b"), cand("S1 s", broad=True), cand("J j", broad=True), cand("Object o", broad=True)]
    return "intersection", decls, [
        {"type": "T", "cases": sealed_cases, "bound": "S1 & S2"},
        {"type": "T", "cases": j_cases, "bound": "S1 & J"},
    ]


def family_abstract_chain(rng):
    decls = [
        "    sealed abstract static class S permits A, AS {}",
        "    static final class A extends S {}",
        "    sealed abstract static class AS extends S permits G {}",
        "    static final class G extends AS {}",
    ]
    return "abstract-chain", decls, [
        {"type": "S", "cases": [cand("A a"), cand("AS a"), cand("G g"), cand("S s", broad=True), cand("Object o", broad=True)]},
        {"type": "AS", "cases": [cand("G g"), cand("AS a", broad=True), cand("Object o", broad=True)]},
    ]


def family_typevar(rng):
    decls = [
        "    sealed interface I permits A, B {}",
        "    static final class A implements I {}",
        "    static final class B implements I {}",
    ]
    cases = [cand("A a"), cand("B b"), cand("I i", broad=True), cand("Object o", broad=True)]
    return "typevar", decls, [
        {"type": "T", "cases": cases, "bound": "I"},
        {"type": "U", "cases": [cand("Object o", broad=True), cand("String s")], "bound": ""},
    ]


FAMILIES = [family_iface, family_abstract_class, family_concrete_class, family_record_box,
            family_record_deep, family_record_pair, family_record_generic, family_generic,
            family_enum_sealed, family_diamond, family_intersection, family_abstract_chain,
            family_typevar]


def render_switch(family_kind, family_decls, selector, cases, rng, pid):
    lines = [f"class {pid} {{", *family_decls, "    static boolean flag;"]
    is_generic = selector["type"] in ("T", "U")
    bound = selector.get("bound", "")
    sel_type = selector["type"]
    if is_generic:
        type_decl = f"<{sel_type} extends {bound}> " if bound else f"<{sel_type}> "
    else:
        type_decl = ""
    labels = []
    for c in cases:
        text = c["text"]
        if c["guard"]:
            r = rng.random()
            if r < 0.14:
                text += " when true"
            elif r < 0.22:
                text += " when flag"
            elif r < 0.24:
                text += " when false"
        labels.append(text)
    use_default = rng.random() < 0.15
    form = rng.choice(["expr/arrow", "expr/colon", "stmt/arrow", "stmt/colon"])
    expr = form.startswith("expr")
    arrow = form.endswith("arrow")
    entries = [("case " + t) for t in labels]
    if use_default:
        pos = rng.choice([0, len(entries), rng.randint(0, len(entries))])
        entries.insert(pos, "default")
    if expr:
        lines.append(f"    static {type_decl}int f({sel_type} sel) {{")
        lines.append("        return switch (sel) {")
    else:
        lines.append(f"    static {type_decl}void f({sel_type} sel) {{")
        lines.append("        switch (sel) {")
    for e in entries:
        value = "0" if e == "default" else str(rng.randint(1, 9))
        if arrow:
            lines.append(f"            {e} -> {value};" if expr else f"            {e} -> {{}}")
        else:
            lines.append(f"            {e}: " + (f"yield {value};" if expr else "break;"))
    lines.append("        };")
    lines.append("    }")
    lines.append("}")
    return form, "\n".join(lines) + "\n"


def build_programs(seed, count):
    rng = random.Random(seed)
    pool = []
    for i, maker in enumerate(FAMILIES):
        for _ in range(2):
            pool.append(maker(rng))
    programs = []
    for i in range(count):
        kind, decls, selectors = rng.choice(pool)
        selector = rng.choice(selectors)
        all_cases = list(selector["cases"])
        narrow = [c for c in all_cases if not c.get("broad")]
        broad = [c for c in all_cases if c.get("broad")]
        r = rng.random()
        if r < 0.5 and narrow:
            candidates = narrow
        elif r < 0.7 and broad:
            candidates = broad + rng.sample(narrow, min(len(narrow), rng.randint(0, 2)))
        else:
            candidates = all_cases
        if rng.random() < 0.45:
            chosen = list(candidates)
        else:
            k = len(candidates)
            drop = rng.randint(1, max(1, min(2, k - 1))) if k > 1 else 0
            chosen = rng.sample(candidates, k - drop) if drop else list(candidates)
        if rng.random() < 0.25:
            rng.shuffle(chosen)
        pid = f"F{i:03d}"
        form, text = render_switch(kind, decls, selector, chosen, rng, pid)
        programs.append((pid, form, kind, text))
    return programs


def javac_answers(programs, java, directory):
    paths = []
    for pid, _, _, text in programs:
        path = directory / f"{pid}.java"
        path.write_text(text)
        paths.append(str(path))
    done = subprocess.run([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java"), *paths],
                          capture_output=True, text=True, timeout=180)
    if done.returncode != 0:
        sys.exit("Javac ended with status %d\n%s" % (done.returncode, done.stderr[-2000:]))
    answers = {}
    for line in done.stdout.splitlines():
        m = re.match(r"^(.+) (ok|(\d+:\d+): compiler\.err\.([\w.-]+)|crash)$", line)
        if not m:
            sys.exit(f"unexpected answer line: {line}")
        pid = pathlib.Path(m.group(1)).stem
        answers[pid] = "ok" if m.group(2) == "ok" else ("crash" if m.group(2) == "crash" else f"{m.group(3)}: {m.group(4)}")
    return {pid: answers.get(pid, "missing") for pid, *_ in programs}

def compiler_answers(programs, command, directory):
    (directory / "out").mkdir(exist_ok=True)
    def one(program):
        pid, _, _, text = program
        path = directory / f"{pid}.java"
        module = directory / "out" / f"{pid}.wasm"
        try:
            done = subprocess.run([*command, "compile", str(path), str(module)], capture_output=True, text=True, timeout=20)
        except subprocess.TimeoutExpired:
            return pid, "timeout"
        if done.returncode == 2:
            return pid, "not supported yet"
        if done.returncode in (0, 4):
            return pid, "ok"
        if done.returncode == 4:
            # There is no `main` to start, but the program is right.
            return pid, "ok"
        if done.returncode == 1:
            first = done.stderr.splitlines()[0].strip() if done.stderr.splitlines() else ""
            m = re.match(r"^(\d+:\d+|-): (?:compiler\.err\.)?([\w.-]+)$", first)
            if m:
                return pid, f"{m.group(1)}: {m.group(2)}"
        return pid, f"compiler status {done.returncode}"
    with concurrent.futures.ThreadPoolExecutor(4) as pool:
        return dict(pool.map(one, programs))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--seed", type=int, default=20261230)
    parser.add_argument("--programs", type=int, default=200)
    parser.add_argument("--compiler", help="compiler command, as in tools/tests check")
    parser.add_argument("--print-source", action="store_true")
    args = parser.parse_args()
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    programs = build_programs(args.seed, args.programs)
    with tempfile.TemporaryDirectory(prefix="qahwa-families-") as name:
        directory = pathlib.Path(name)
        expected = javac_answers(programs, java, directory)
        if args.print_source:
            for pid, form, kind, text in programs:
                print(f"// {pid} {form} {kind} => {expected[pid]}")
                print(text)
        if not args.compiler:
            for pid, form, kind, _ in programs:
                print(f"{pid} {form} {kind} => {expected[pid]}")
            return 0
        got = compiler_answers(programs, shlex.split(args.compiler), directory)
    bad = 0
    for pid, form, kind, _ in programs:
        if expected[pid] != got[pid]:
            bad += 1
            print(f"{pid} {form} {kind}: javac {expected[pid]}, compiler {got[pid]}")
    print(f"{len(programs)} programs, {bad} differ")
    return bad > 0


if __name__ == "__main__":
    sys.exit(main())
