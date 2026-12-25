#!/usr/bin/env python3
"""Random class families with overloaded methods and calls of them, checked by javac and by our compiler.

    tools/fuzz/calls.py [programs] [seed]

Each overload has a result class of its own, and the program expects one of them, so choosing another overload
than javac shows up as an error on one side only. Programs that differ are kept in target/calls.
"""
import pathlib, random, subprocess, sys, tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
COUNT = int(sys.argv[1]) if len(sys.argv) > 1 else 3000
SEED = int(sys.argv[2]) if len(sys.argv) > 2 else random.randrange(10**6)
PRIMITIVES = ["byte", "short", "char", "int", "long", "float", "double", "boolean"]
BOXES = ["Byte", "Short", "Character", "Integer", "Long", "Float", "Double", "Boolean", "Number"]
VALUES = ["1", "'c'", "1L", "2.5", "2.5f", "true", "null", '"s"', "(byte) 1", "(short) 1", "1 + 1", "new int[1]", "new String[1]", "new B()", "new C()", "new Object()", "(I) null", "(J) null", "(A) null", "(Object) null", "new B[1]", "new A[0]", "new int[1][1]", "new StringBuilder()", "true ? 1 : 'c'", 'x ? "a" : null', "x ? new B() : new C()", "x ? 1 : 2L", "null + \"\"", "(CharSequence) \"a\"", "this", "super.toString()", "switch (k) { case 1 -> 1; default -> 'c'; }", 'switch (k) { case 1 -> "a"; default -> null; }']
VALUES += [f"({b}) null" for b in BOXES] + ["Integer.valueOf(1)", "x ? 1 : null", "x ? (Integer) 1 : (Integer) null", "x ? 1 : (Long) 2L", "x ? 1 : true", "x ? (Byte) null : 1", "x ? 1 : \"a\"", "switch (k) { case 1 -> 1; default -> null; }", "switch (k) { case 1 -> (Integer) 1; default -> 2L; }", "(Integer) 1 + 1", "new Integer[1]", "(Object) 1", "new int[(Integer) 1]"]


def program(r, name):
    types = [*PRIMITIVES, "Object", "String", "CharSequence", "A", "B", "C", "I", "J", "int[]", "Object[]", "String[]", "A[]", "B[]", "I[]", "int[][]", "StringBuilder", *BOXES, "Integer[]", "Number[]"]
    few = r.sample(types, r.randint(2, 7))
    results = []
    # Most programs replace methods without a mistake, so that the call decides.
    clean = r.random() < 0.7
    known = {}

    def method(place, k):
        params = [r.choice(few) for _ in range(r.choice([0, 1, 1, 1, 2, 2, 3]))]
        parts = [f"{t} p{i}" for i, t in enumerate(params)]
        if params and r.random() < 0.2:
            parts[-1] = f"{params[-1]}... p{len(params) - 1}"
        name = r.choice(["m", "m", "m", "n"])
        result = f"R{k}"
        if clean:
            result, home = known.setdefault((name, *params), (result, place))
            if home == place and result != f"R{k}":
                return ""
            if result == f"R{k}":
                results.append(result)
            return f"  {'default' if place in 'IJ' else 'public'} {result} {name}({', '.join(parts)}) {{ return null; }}\n"
        results.append(result)
        if place == "I":
            head = r.choice(["", "", "default ", "static ", "private "])
        elif place == "A":
            head = r.choice(["public ", "public ", "", "protected ", "private ", "static ", "public static ", "public abstract ", "final "])
        else:
            head = r.choice(["public ", "public ", "public ", "", "protected ", "private ", "static ", "final "])
        body = ";" if "abstract" in head or place == "I" and not head else f" {{ return null; }}"
        return f"  {head}{result} {name}({', '.join(parts)}){body}\n"

    k = 0
    bodies = {}
    for place in "IJABCD":
        text = ""
        for _ in range(r.choice([0, 1, 2, 3]) if place != "D" else r.randint(0, 3)):
            text += method("I" if place in "IJ" else place, k)
            k += 1
        bodies[place] = text
    concrete = " abstract" if r.random() < 0.9 else ""
    text = f"interface I {{\n{bodies['I']}}}\ninterface J extends I {{\n{bodies['J']}}}\n"
    text += f"abstract class A {r.choice(['', 'implements I '])}{{\n{bodies['A']}}}\n"
    text += f"class B {{\n}}\nclass C extends B implements CharSequence {{ public int length() {{ return 0; }} public char charAt(int i) {{ return 'a'; }} public CharSequence subSequence(int a, int b) {{ return this; }} }}\n"
    text += f"abstract class E extends A {r.choice(['', 'implements J '])}{{\n{bodies['B']}}}\nabstract class F extends E {r.choice(['', 'implements I ', 'implements J '])}{{\n{bodies['C']}}}\n"
    args = ", ".join(r.choice(VALUES) for _ in range(r.choice([0, 1, 1, 1, 2, 2, 3])))
    site = r.choice(["", "", "", "this.", "super.", "a.", "e.", "i.", "j.", "f.", "E.", "I.", "((A) this).", "J.super."])
    want = r.choice(results or ["Object"])
    text += f"{concrete} class {name} extends F {{\n{bodies['D']}  {r.choice(['', '', 'static '])}void run(boolean x, int k, A a, E e, F f, I i, J j) {{\n    {want} v = {site}{r.choice(['m', 'm', 'm', 'n'])}({args});\n  }}\n}}\n"
    # The result classes are related, so that covariant results occur too.
    text += "class R { }\n" + "".join(f"class {x} extends {r.choice(['R', *results[:i]])} {{ }}\n" for i, x in enumerate(results))
    return text


def generic_program(r, name):
    """The same with type parameters: methods that differ only in type arguments, supertypes with arguments,
    raw types, and values of type variables. Calls have no generic methods, whose arguments need inference."""
    # Most programs have a call as their only possible mistake.
    clean = r.random() < 0.75
    made = []
    # The type parameters of each class, and what it extends; the arguments are chosen below.
    params = {c: r.choice([[], ["T"], ["T"], ["T", "S"]]) for c in "IJAEF"}
    bounds = {c: [r.choice(["", "", "", " extends Number", " extends CharSequence", " extends Comparable<T>", " extends Box<?>"]) for _ in params[c]] for c in params}
    simple = ["String", "Integer", "Object", "Number", "Box<String>", "Long", "StringBuilder"]

    def argument(vars, bound, first=""):
        if clean and bound == " extends Comparable<T>":
            return first if first in ("String", "Integer", "Long") else "?"
        fits = {" extends Number": ["Integer", "Long", "Number"], " extends CharSequence": ["String", "StringBuilder"], " extends Comparable<T>": ["String", "Integer"], " extends Box<?>": ["Box<String>", "Sub"]}
        return r.choice(fits[bound]) if bound and (clean or r.random() < 0.9) else r.choice([*simple, *vars, *vars])

    def named(c, vars, wild=False, raw=0.08):
        if not params[c] or r.random() < raw:
            return c
        args = []
        for b in bounds[c]:
            args.append("?" if wild and r.random() < 0.2 else r.choice(["? extends Number", "? super Integer"]) if wild and not (clean and b) and r.random() < 0.2 else argument(vars, b, *args[:1]))
        # Only a value can have a type with a wildcard.
        return c if "?" in args and not wild else f"{c}<{', '.join(args)}>"

    def boxed(vars):
        return r.choice(["Box", "Box<?>", "Box<String>", "Box<Integer>", "Box<? extends Number>", "Box<? super Integer>", "Sub", "Box<Box<?>>", *[f"Box<{v}>" for v in vars], *[f"Box<? extends {v}>" for v in vars]])

    few = {c: [r.choice([*params[c], *params[c], "Object", "String", "Integer", "Number", "int", "Object[]", "Comparable<String>", boxed(params[c]), boxed(params[c]), *[f"{v}[]" for v in params[c]]]) for _ in range(3)] for c in [*params, "D"] if c != "D"}
    few["D"] = [r.choice(["Object", "String", "Integer", "Number", boxed([])]) for _ in range(3)]

    def methods(c, face):
        text = ""
        for _ in range(r.choice([0, 1, 1, 2])):
            own = r.random() < 0.08
            types = [r.choice(few[c] + (["U", "U"] if own else [])) for _ in range(r.choice([0, 1, 1, 1, 2]))]
            called = "g" if own else r.choice("mmmn")
            if clean and any(m[1:] == (called, types) for m in made if m[0] == c):
                continue
            made.append((c, called, types))
            parts = [f"{t} p{i}" for i, t in enumerate(types)]
            if parts and r.random() < 0.1:
                parts[-1] = f"{types[-1]}... p{len(types) - 1}"
            result = "R" if clean else r.choice(["R", "R0", "R1", "Object", *params.get(c, [])])
            head = r.choice(["default ", "default ", "" if not clean else "default "]) if face else r.choice(["public ", "public ", "public ", "public static " if not clean else "public "])
            body = ";" if face and not head else " { return null; }"
            text += f"  {head}{'<U> ' if own else ''}{result} {called}({', '.join(parts)}){body}\n"
        return text

    def head(c):
        return c + (f"<{', '.join(v + b for v, b in zip(params[c], bounds[c]))}>" if params[c] else "")

    text = "class Box<V> { V v; }\nclass Sub extends Box<String> { }\nclass R { }\nclass R0 extends R { }\nclass R1 extends R0 { }\n"
    text += f"interface {head('I')} {{\n{methods('I', True)}}}\ninterface {head('J')} extends {named('I', params['J'])} {{\n{methods('J', True)}}}\n"
    text += f"abstract class {head('A')} {r.choice(['', 'implements ' + named('I', params['A'])])} {{\n{methods('A', False)}}}\n"
    again = clean and " implements " in text
    text += f"abstract class {head('E')} extends {named('A', params['E'])} {r.choice(['', '' if again else 'implements ' + named('J', params['E'])])} {{\n{methods('E', False)}}}\n"
    text += f"abstract class {head('F')} extends {named('E', params['F'])} {r.choice(['', '', '' if clean else 'implements ' + named('I', params['F'])])} {{\n{methods('F', False)}}}\n"
    values = ["1", "2L", '"s"', "null", "new Object()", "new Box<String>()", "new Box<Integer>()", "new Sub()", "new Box()", "(Number) 1", "w", "b", "t", "t", "o.v", "new StringBuilder()", "new Object[1]", "x ? 1 : \"a\"", "x ? w : b", "(CharSequence) \"a\"", "ts", "(Comparable<String>) null"]
    args = [r.choice(values) for _ in range(r.choice([0, 1, 1, 1, 2]))]
    site = r.choice(["", "this.", "super.", "a.", "e.", "f.", "i.", "j.", "f.", "e."])
    want = r.choice(["R", "R", "R0", "Object", "T", "String"])
    called = r.choice("mmmn")
    calls = [m for m in made if m[1] != "g"]
    if clean and calls:
        # Values that probably fit one of the methods.
        place, called, types = r.choice(calls)
        fits = {"Object": values, "String": ['"s"'], "Integer": ["1"], "Number": ["1", "2L", "(Number) 1"], "int": ["1", "'c'"], "Object[]": ["ts", "new Object[1]", "new String[1]"], "Comparable<String>": ['"s"', "(Comparable<String>) null"], "Box": ["w", "b", "o", "new Box()", "new Sub()"], "Box<?>": ["w", "b", "o", "new Box()", "new Sub()"], "Box<String>": ["new Sub()", "new Box<String>()", "new Box()"], "Box<Integer>": ["new Box<Integer>()", "new Box()"], "Box<? extends Number>": ["b", "new Box<Integer>()"], "Box<? super Integer>": ["new Box<Integer>()", "new Box<Object>()"], "Sub": ["new Sub()"]}
        args = [r.choice([*fits.get(t, values), "null"]) for t in types]
        site, want = r.choice([place.lower() + ".", place.lower() + ".", "f.", ""]) if place != "D" else "", r.choice(["R", "R", "Object", "R0"])
    text += f"abstract class {name}<T{r.choice(['', ' extends Number', ' extends Comparable<T>'])}> extends {named('F', ['T'])} {{\n{methods('D', False)}"
    text += f"  void run(boolean x, T t, T[] ts, Box<T> o, Box<?> w, Box<? extends Number> b, {', '.join(named(c, ['T'], True) + ' ' + c.lower() for c in 'AEFIJ')}) {{\n    {want} v = {site}{called}({', '.join(args)});\n  }}\n}}\n"
    return text


def answers(command, paths):
    run = subprocess.run([*command, *paths], capture_output=True, text=True)
    if run.returncode not in (0, 1):
        sys.exit(f"{command[0]} ended with status {run.returncode}\n{run.stderr[-2000:]}")
    return [line.split(" ", 1)[1].replace("compiler.err.", "") for line in run.stdout.splitlines()]


r = random.Random(SEED)
keep = ROOT / "target/calls"
keep.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as d:
    paths = []
    for i in range(COUNT):
        path = pathlib.Path(d, f"T{i}.java")
        path.write_text((generic_program if i % 2 else program)(r, f"T{i}"))
        paths.append(str(path))
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    theirs = answers([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java")], paths)
    qahwac = str(ROOT / "compiler/target/release/qahwac")
    ours = answers([qahwac, "check"], paths)
    # The checker knows generics before the code for them works.
    waiting = [i for i, a in enumerate(ours) if a.endswith(": generics")]
    text = subprocess.run([qahwac, "types", *(paths[i] for i in waiting)], capture_output=True, text=True, check=True).stdout if waiting else ""
    for i, part in zip(waiting, text.split("== ")[1:], strict=True):
        errors = [l.replace(" ", ": ", 1) for l in part.splitlines()[1:] if l[0].isdigit() and ":" in l.split(" ")[0]]
        ours[i] = [*(l for l in part.splitlines()[1:] if l.startswith("not supported")), *errors, "ok"][0]
    different = later = fine = 0
    for path, a, b in zip(paths, theirs, ours, strict=True):
        fine += a == "ok"
        if b.startswith("not supported"):
            later += 1
        elif a != b:
            different += 1
            if different <= 10:
                kept = keep / pathlib.Path(path).name
                kept.write_text(pathlib.Path(path).read_text())
                print(f"{kept}\n    javac {a}\n    ours  {b}")
print(f"seed {SEED}: {COUNT} programs, {fine} correct, {later} not supported yet, {different} different")
sys.exit(different > 0)
