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
    raw types, and values of type variables."""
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
            types = [r.choice(few[c] + (["U", "U", "Box<U>"] if own else [])) for _ in range(r.choice([0, 1, 1, 1, 2]))]
            called = r.choice("mmmn")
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
    if clean and made:
        # Values that probably fit one of the methods.
        place, called, types = r.choice(made)
        fits = {"Object": values, "String": ['"s"'], "Integer": ["1"], "Number": ["1", "2L", "(Number) 1"], "int": ["1", "'c'"], "Object[]": ["ts", "new Object[1]", "new String[1]"], "Comparable<String>": ['"s"', "(Comparable<String>) null"], "Box": ["w", "b", "o", "new Box()", "new Sub()"], "Box<?>": ["w", "b", "o", "new Box()", "new Sub()"], "Box<String>": ["new Sub()", "new Box<String>()", "new Box()"], "Box<Integer>": ["new Box<Integer>()", "new Box()"], "Box<? extends Number>": ["b", "new Box<Integer>()"], "Box<? super Integer>": ["new Box<Integer>()", "new Box<Object>()"], "Sub": ["new Sub()"]}
        args = [r.choice([*fits.get(t, values), "null"]) for t in types]
        site, want = r.choice([place.lower() + ".", place.lower() + ".", "f.", ""]) if place != "D" else "", r.choice(["R", "R", "Object", "R0"])
    text += f"abstract class {name}<T{r.choice(['', ' extends Number', ' extends Comparable<T>'])}> extends {named('F', ['T'])} {{\n{methods('D', False)}"
    text += f"  void run(boolean x, T t, T[] ts, Box<T> o, Box<?> w, Box<? extends Number> b, {', '.join(named(c, ['T'], True) + ' ' + c.lower() for c in 'AEFIJ')}) {{\n    {want} v = {site}{called}({', '.join(args)});\n  }}\n}}\n"
    return text


def inferring_program(r, name):
    """Calls whose type arguments are left out, inside each other and in every place that can say something about
    them. The type of a `var` shows what was found, when it is given to something else."""
    kinds = [["T"], ["T"], ["T", "U"], ["T extends Number"], ["T extends Comparable<T>"], ["T extends Comparable<? super T>"], ["T", "U extends T"], ["T", "U extends Box<T>"], ["T extends Object & Comparable<? super T>"], ["T extends Number & Comparable<T>"], ["T extends Box<U>", "U"], ["T extends Box<? extends T>"]]
    simple = ["String", "Integer", "Object", "Number", "Long", "Box<String>", "Box<Integer>", "Box<?>", "Box<? extends Number>", "Box", "Sub", "int[]", "Integer[]", "Comparable<String>", "Pair<String, Integer>", "Box<Box<String>>", "int", "long", "boolean"]

    def shape(vars, deep=0):
        """A type made of these type variables."""
        t = r.choice(vars) if vars and r.random() < 0.85 else r.choice(simple[:16])
        k = r.random()
        if deep < 2 and k < 0.6:
            t = shape(vars, deep + 1) if k < 0.2 else t
            return r.choice([f"Box<{t}>", f"Box<{t}>", f"Box<? extends {t}>", f"Box<? super {t}>", f"Pair<{t}, {r.choice(vars or simple[:5])}>", f"Num<{t}>" if vars == ["T"] and "Number" in own else f"Box<{t}>"])
        return f"{t}[]" if k > 0.93 and not t.endswith(">") else t

    names = {}
    text = "class Box<V> {\n  V v;\n  Box() { }\n  Box(V v) { }\n  Box(V v, Box<? extends V> b) { }\n  V get() { return v; }\n  <U> Box<U> to(U u) { return null; }\n  <U extends V> void put(Box<U> b) { }\n  Box<V> with(V v) { return this; }\n  static <V> Box<V> of(V v) { return null; }\n}\n"
    text += "class Sub extends Box<String> { }\nclass Num<N extends Number> extends Box<N> { Num(N n) { } <M extends N> Num(M m, Box<? super M> b) { } }\nclass Pair<A, B> { A a; B b; Pair(A a, B b) { } static <A, B> Pair<B, A> swap(Pair<A, B> p) { return null; } }\n"
    body = ""
    for k in range(r.randint(1, 5)):
        head = r.choice(kinds) if r.random() < 0.85 else []
        own = " ".join(head)
        vars = [v.split()[0] for v in head]
        types = [shape(vars) for _ in range(r.choice([0, 1, 1, 1, 2, 2, 3]))]
        called = r.choice("mmno")
        if (called, *types) in names:
            continue
        names[called, *types] = 1
        parts = [f"{t} p{i}" for i, t in enumerate(types)]
        if parts and r.random() < 0.1:
            parts[-1] = f"{types[-1]}... p{len(types) - 1}"
        body += f"  static {'<' + ', '.join(head) + '> ' if head else ''}{shape(vars)} {called}({', '.join(parts)}) {{ return null; }}\n"
    values = ["1", "2L", '"s"', "null", "'c'", "2.5", "true", "o", "t", "i", "raw", "any", "num", "sup", "bs", "bi", "sub", "p", "ts", "is", "new int[1]", "bbs", "new Object()", "box[0]", "bt", "nums"]
    counts = {}
    for called, *types in names:
        counts.setdefault(called, []).append(len(types))

    def value(deep):
        k = r.random()
        if deep > 2 or k < 0.3 + deep * 0.15:
            return r.choice(values)
        inner = lambda: value(deep + 1)
        if k < 0.72 and counts:
            called = r.choice(list(counts))
            given = r.choice(["<String>", "<Integer>", "<Object>", "<Number>", "<String, Integer>", "<Object, String>", "<Box<String>>"]) if r.random() < 0.06 else ""
            return f"{name + '.' + given if given or r.random() < 0.2 else ''}{called}({', '.join(inner() for _ in range(r.choice(counts[called])))})"
        return r.choice([lambda: "new Box<>()", lambda: f"new Box<>({inner()})", lambda: f"new Box<>({inner()}, {inner()})", lambda: f"new Pair<>({inner()}, {inner()})", lambda: f"new Num<>({inner()})", lambda: f"Box.of({inner()})", lambda: f"Pair.swap({inner()})", lambda: f"new Num<>({inner()}, {inner()})",
            lambda: f"x ? {inner()} : {inner()}" if deep == 0 else f"(x ? {inner()} : {inner()})", lambda: f"x ? {inner()} : {inner()}" if deep == 0 else f"(x ? {inner()} : {inner()})", lambda: f"({inner()})", lambda: f"switch (k) {{ case 1 -> {inner()}; default -> {inner()}; }}",
            lambda: f"bs.to({inner()})", lambda: f"raw.to({inner()})", lambda: f"Box.of({inner()}).get()", lambda: f"num.with({inner()})", lambda: f"new Box<>({inner()}).v", lambda: f"any.to({inner()})"])()

    want = lambda: r.choice([*simple, "T", "Box<T>", "Box<Number>", "Box<Object>", "Num<Integer>", "Box<? super Integer>", "double", "Pair<?, ?>"])
    e = value(0)
    # What a value certainly fits follows a `var` often, so that later mistakes count too.
    use = r.choice([lambda: f"var v = {e};\n    {want()} w = v;", lambda: f"var v = {e};\n    {want()} w = v;", lambda: f"{want()} w = {e};", lambda: f"{want()} w = {e};", lambda: f"Object w = {e};", lambda: f"var v = {e};", lambda: f"if ({e}) {{ }}", lambda: f"Object w = {e} + 1;", lambda: f"Object[] w = {{ {e} }};", lambda: f"{want()} w = o; w = {e};", lambda: f"Object w = ({want()}) {e if e[0] not in 'xs' else 'null'};"])()
    if r.random() < 0.3:
        use += f"\n    {want()} z = {value(1)};"
    text += f"class {name}<T> {{\n{body}  void run(boolean x, int k, Object o, T t, Integer i, Box raw, Box<?> any, Box<? extends Number> num, Box<? super Integer> sup, Box<String> bs, Box<Integer> bi, Sub sub, Pair<String, Integer> p, T[] ts, Integer[] is, Box<Box<String>> bbs, Box<? extends Number>[] box, Box<T> bt, Num<Integer> nums) {{\n    {use}\n  }}\n}}\n"
    return text


def answers(command, paths):
    run = subprocess.run([*command, *paths], capture_output=True, text=True)
    if run.returncode not in (0, 1):
        sys.exit(f"{command[0]} ended with status {run.returncode}\n{run.stderr[-2000:]}")
    return [line.split(" ", 1)[1].replace("compiler.err.", "") for line in run.stdout.splitlines()]


def reported(java, path, error):
    """Is this one of javac's errors for a program about inference? In a call with mistakes in several arguments, the
    order of javac's errors depends on why each method did not fit; see docs/status.md."""
    text = pathlib.Path(path).read_text()
    if "Num<Integer> nums" not in text:
        return False
    run = subprocess.run([f"{java}/bin/javac", "-XDrawDiagnostics", "-Xlint:none", "-d", f"{path}.out", path], capture_output=True, text=True)
    place, key = error.split(": ")
    return f":{place}: compiler.err.{key}:" in run.stdout + run.stderr


r = random.Random(SEED)
keep = ROOT / "target/calls"
keep.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as d:
    paths = []
    for i in range(COUNT):
        path = pathlib.Path(d, f"T{i}.java")
        path.write_text((program, generic_program, inferring_program)[i % 3](r, f"T{i}"))
        paths.append(str(path))
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    theirs = answers([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java")], paths)
    ours = answers([str(ROOT / "compiler/target/release/qahwac"), "check"], paths)
    different = later = fine = order = 0
    for path, a, b in zip(paths, theirs, ours, strict=True):
        fine += a == "ok"
        if b.startswith("not supported"):
            later += 1
        elif a != b and "ok" not in (a, b) and reported(java, path, b):
            order += 1
        elif a != b:
            different += 1
            if different <= 10:
                kept = keep / pathlib.Path(path).name
                kept.write_text(pathlib.Path(path).read_text())
                print(f"{kept}\n    javac {a}\n    ours  {b}")
print(f"seed {SEED}: {COUNT} programs, {fine} correct, {later} not supported yet, {order} with their errors in another order, {different} different")
sys.exit(different > 0)
