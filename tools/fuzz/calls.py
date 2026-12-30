#!/usr/bin/env python3
"""Random class families with overloaded methods and calls of them, checked by javac and by our compiler.

    tools/fuzz/calls.py [programs] [seed] [stream_program]

Each overload has a result class of its own, and the program expects one of them, so choosing another overload
than javac shows up as an error on one side only. Programs that differ are kept in target/calls.
"""
import pathlib, random, re, subprocess, sys, tempfile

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


def function_program(r, name):
    """Lambdas and method references as arguments of overloaded and generic methods, inside each other and in every
    place that gives them a type. What was found for a `var` shows when it is given to something else."""
    # Most programs try to be right, so that what was found counts.
    clean = r.random() < 0.7
    kinds = {"Fun": 2, "Bi": 3, "Op": 1, "Sup": 1, "Eat": 1, "Test": 1, "ToInt": 1, "OfInt": 1, "Run": 0, "IntOp": 0, "Thr": 1}
    counts = {"Fun": 1, "Bi": 2, "Op": 1, "Sup": 0, "Eat": 1, "Test": 1, "ToInt": 1, "OfInt": 1, "Run": 0, "IntOp": 1, "Thr": 0}
    simple = ["String", "Integer", "Object", "Number", "Long", "Box<String>", "Box<Integer>", "int[]"]
    text = """interface Fun<A, B> { B on(A a); default <C> Fun<A, C> then(Fun<? super B, ? extends C> f) { return null; } static <A> Fun<A, A> same() { return x -> x; } }
interface Bi<A, B, C> { C on(A a, B b); }
interface Op<A> extends Fun<A, A> { }
interface Sup<A> { A get(); }
interface Eat<A> { void eat(A a); }
interface Test<A> { boolean test(A a); }
interface ToInt<A> { int of(A a); }
interface OfInt<B> { B of(int i); }
interface IntOp { int of(int i); }
interface Run { void run(); }
interface Thr<A> { A get() throws Exception; }
class Box<V> {
  V v;
  Box() { }
  Box(V v) { }
  V get() { return v; }
  int size() { return 0; }
  void put(V v) { }
  <W> Box<W> map(Fun<? super V, ? extends W> f) { return null; }
  <W> Box<W> flat(Fun<? super V, Box<W>> f) { return null; }
  Box<V> only(Test<? super V> t) { return this; }
  V fold(V v, Op<V> f) { return v; }
  <W> W fold(W w, Bi<W, ? super V, W> f) { return w; }
  <K extends Comparable<? super K>> Box<V> by(Fun<? super V, ? extends K> f) { return this; }
  void each(Eat<? super V> e) { }
  static <V> Box<V> of(V v) { return null; }
  static <V> Box<V> make(Sup<? extends V> s) { return null; }
}
"""

    def shape(vars):
        t = r.choice(vars) if vars and r.random() < 0.8 else r.choice(simple)
        return r.choice([t, t, t, t, f"Box<{t}>", f"? super {t}", f"? extends {t}"])

    def functional(vars):
        """The type of a parameter for a function."""
        k = r.choice(["Fun", "Fun", "Fun", *kinds])
        args = [shape(vars) for _ in range(kinds[k])]
        return k + (f"<{', '.join(args)}>" if args else "")

    methods = {}
    body = ""
    for i in range(r.randint(1, 5)):
        head = r.choice([[], [], ["T"], ["T"], ["T", "U"], ["T", "U"], ["T extends Comparable<T>"], ["T", "U extends T"], ["T extends Number", "U"], ["E extends Exception"]])
        vars = [v.split()[0] for v in head]
        types = [functional(vars) if r.random() < 0.65 else shape(vars) for _ in range(r.choice([1, 1, 1, 2, 2, 3]))]
        types = [t.split(" ")[-1] if t.startswith("?") else t for t in types]
        called = r.choice("mmmno")
        if tuple(t.split("<")[0] for t in types) in [k[1] for k in methods if k[0] == called]:
            continue
        methods[called, tuple(t.split("<")[0] for t in types)] = types
        result = r.choice(["R%d" % i, "R%d" % i, shape(vars).split(" ")[-1]]) if r.random() < 0.9 else "void"
        parts = [f"{t} p{k}" for k, t in enumerate(types)]
        if r.random() < 0.06:
            parts[-1] = f"{types[-1]}... p{len(types) - 1}"
        body += f"  static {'<' + ', '.join(head) + '> ' if head else ''}{result} {called}({', '.join(parts)}) {'throws E ' if 'E' in vars else ''}{{ {'' if result == 'void' else 'return null; '}}}\n"
        if result[0] == "R":
            text += f"class {result} {{ }}\n"
    refs = ["String::length", "String::trim", "String::valueOf", "String::isEmpty", "String::compareTo", "String::concat", "Integer::valueOf", "Integer::parseInt", "Integer::intValue", "Integer::compare", "Integer::compareTo", "Integer::sum", "Object::toString", "Object::hashCode", "Object::new", "Box::new", "Box<String>::new", "Box::of", "Box::get", "Box::size", "Box<Integer>::get", "int[]::new", "String[]::new", "int[]::clone", "s::concat", "s::length", "bs::put", "bs::get", "bi::map", "this::one", "this::two", "super::equals", f"{name}::stat", f"{name}::both", f"{name}::gen", f"{name}::<String>gen", f"{name}::nope", f"{name}::thrower", f"{name}::nothing", "Number::intValue", "Fun::same", "Box::make"]
    names = [0]
    fits = {"String": ["s", '"s"', "s.trim()", "bs.get()", "null", "i.toString()", "gen(s)", 's + 1'], "Integer": ["1", "i", "s.length()", "bi.get()", "null", "stat(s)", "gen(i)", "i + 1"], "Number": ["1", "2L", "i", "bn.get()"], "Object": ["o", "s", "1", "bs", "t", "new Object()"], "Long": ["2L", "null"], "T": ["t", "bt.get()", "null"], "int[]": ["new int[1]"], "Box<String>": ["bs", "new Box<>()", "new Box<>(s)", "Box.of(s)", 'bi.map(q -> "")', "bi.map(Integer::toString)"], "Box<Integer>": ["bi", "new Box<>(1)", "bs.map(String::length)", "bs.map(q -> q.length())"]}
    refs_of = {(): ["String::new", "Box::new", "s::length", "bs::get", "() -> s", "() -> i", "() -> new Box<>()", "() -> { throw new RuntimeException(); }", "() -> bs"],
        ("String",): ["String::length", "String::trim", "String::isEmpty", "Integer::valueOf", "Object::toString", "this::one", "Box::new", "Box::of", f"{name}::both", f"{name}::gen", f"{name}::stat", "s::concat", "s::equals", "q -> q.length()", "q -> q.isEmpty()", "q -> q", "q -> new Box<>(q)", "(String q) -> q.trim()", "q -> { return q.length(); }", "q -> z -> q", "q -> bi.map(z -> q)", "q -> bs.map(z -> z + q)", "q -> { }"],
        ("Integer",): ["Integer::intValue", "String::valueOf", "Object::toString", "bi::equals", "Box::new", "int[]::new", f"{name}::both", f"{name}::gen", "q -> q + 1", "q -> q > 1", "q -> q", "(Integer q) -> q", "q -> new Box<>(q)", "q -> s", "q -> { return q == 1 ? s : null; }", "q -> z -> q + 1", "q -> { }"],
        ("Box<String>",): ["Box::get", "Box::size", "Box<String>::get", "q -> q.get()", "q -> q.map(String::length)", "q -> q.get().length()", "Object::hashCode", "q -> q.size() > 1"],
        ("Object",): ["Object::toString", "Object::hashCode", "String::valueOf", "q -> q", "q -> q == null", "o::equals", "q -> { }"],
        ("String", "String"): ["String::concat", "String::compareTo", "(q, z) -> q + z", "(q, z) -> q", "(q, z) -> z.length()", "String::equals", "(q, z) -> { return z; }"],
        ("Integer", "Integer"): ["Integer::sum", "Integer::compare", "Integer::compareTo", "(q, z) -> q + z", "(q, z) -> q", "Math::max", "Integer::equals"],
        ("String", "Integer"): ["this::two", "(q, z) -> q + z", "String::charAt", "(q, z) -> z", "(q, z) -> q.length() + z", "String::substring", "(q, z) -> new Box<>(q)"],
        ("Integer", "String"): ["(q, z) -> q + z.length()", "(q, z) -> z", "(q, z) -> q"]}

    def fitting(t):
        """A value for a parameter of the type `t`, if every type variable is `String` or `Integer`."""
        t = t.replace("? extends ", "").replace("? super ", "")
        for v in "TUE":
            if v in own:
                t = re.sub(rf"\b{v}\b", own[v], t)
        k = t.split("<")[0]
        if k not in kinds:
            return r.choice(fits.get(t, ["null"]))
        inside = t[len(k) + 1:-1]
        args = re.findall(r"[\w\[\]]+(?:<[^<>]*>)?", inside)
        params = {"Fun": args[:1], "Bi": args[:2], "Op": args, "Eat": args, "Test": args, "ToInt": args, "OfInt": ["Integer"], "IntOp": ["Integer"]}.get(k, [])
        e = r.choice(refs_of.get(tuple(params), ["null"]))
        names[0] += 1
        e = re.sub(r"\b([qz])\b", rf"\g<1>{names[0]}", e)
        return e if r.random() < 0.9 else f"(x ? {e} : null)"

    own = {}

    def value(vars, deep):
        """An expression that is no function; `vars` are the parameters of the lambdas around it."""
        k = r.random()
        if vars and k < 0.45:
            v = r.choice(vars)
            return r.choice([v, v, v, f"{v}.length()", f"{v}.get()", f"{v} + 1", f'{v} + ""', f"{v}.hashCode()", f"{v} == null", f"stat({v})", f"gen({v})", f"{v}.intValue()"])
        if k < 0.8 or deep > 2:
            return r.choice(["1", "2L", '"s"', "null", "true", "o", "s", "i", "bs", "bi", "t", "'c'", "new Object()", "s.length()", "new Box<>()", "any", "num", "raw", "new Box<>(1)"])
        return call(vars, deep + 1)

    def function(vars, deep, count=None):
        k = r.random()
        if k < 0.3:
            return r.choice(refs)
        if k < 0.36 and deep < 3:
            return r.choice([f"(x ? {function(vars, deep + 1, count)} : {function(vars, deep + 1, count)})", f"({function(vars, deep + 1, count)})", f"switch (k) {{ case 1 -> {function(vars, deep + 1, count)}; default -> {function(vars, deep + 1, count)}; }}", f"(x ? {function(vars, deep + 1, count)} : {value(vars, deep + 1)})"])
        count = count if count is not None and r.random() < 0.95 else r.choice([0, 1, 1, 1, 2])
        own = []
        for _ in range(count):
            names[0] += 1
            own.append(f"a{names[0]}")
        head = f"({', '.join(own)})" if count != 1 or r.random() < 0.2 else own[0]
        if count and r.random() < 0.25:
            head = f"({', '.join(r.choice(['String', 'String', 'Integer', 'Object', 'int', 'Box<String>', 'var']) + ' ' + v for v in own)})"
            head = head if "var" not in head else f"({', '.join('var ' + v for v in own)})"
        inner = [*vars, *own, *own]
        k = r.random()
        if k < 0.12 and deep < 3:
            return f"{head} -> {function(inner, deep + 1)}"
        if k < 0.7:
            return f"{head} -> {value(inner, deep)}"
        return f"{head} -> " + r.choice([lambda: "{ }", lambda: f"{{ {call(inner, deep + 1)}; }}", lambda: f"{{ return {value(inner, deep)}; }}", lambda: f"{{ if (x) return {value(inner, deep)}; return {value(inner, deep)}; }}", lambda: "{ throw new RuntimeException(); }", lambda: "{ throw new Exception(); }", lambda: f"{{ var z{names[0]} = {value(inner, deep)}; return z{names[0]}; }}", lambda: f"{{ while (true) {{ }} }}", lambda: "{ k++; }", lambda: "{ return; }", lambda: f"{{ if (x) return {value(inner, deep)}; }}"])()

    def call(vars, deep):
        if clean and deep == 0 or r.random() < 0.5:
            if r.random() < 0.6:
                (called, _), types = r.choice(list(methods.items()))
                own.clear()
                own.update(T=r.choice(["String", "Integer"]), U=r.choice(["String", "Integer", "Box<String>"]), E="RuntimeException")
                return f"{called}({', '.join(map(fitting, types))})"
            chain = r.choice(["bs", "Box.of(s)", "new Box<>(s)", "Box.make(() -> s)"])
            for _ in range(r.randint(1, 4)):
                names[0] += 1
                q = f"q{names[0]}"
                chain += r.choice([".map(String::trim)", f".map({q} -> {q}.trim())", f".map({q} -> {q} + 1)", f".only({q} -> {q}.isEmpty())", ".only(String::isEmpty)", ".by(String::length)", f".by({q} -> {q}.length())", f".map({q} -> {q}.length()).map(String::valueOf)", f".map(String::length).map({q} -> s + {q})", f".flat({q} -> Box.of({q}))", ".flat(Box::new)", ".map(Box::new).map(Box::get)", f".map({q} -> new Box<>({q})).map({q} -> {q}.get())", f".map({q} -> x ? {q} : null)", f".map((String {q}) -> {{ if (x) return {q}; return s; }})", f".map({q} -> bi.map(w -> {q} + w)).map(Box::get)", f".map({q} -> (Fun<String, String>) w -> w + {q}).map({q} -> {q}.on(s))"])
            return chain + r.choice(["", "", ".map(String::length)", ".get()", ".fold(s, String::concat)", ".fold(1, (a, b) -> a + b.length())", ".fold(s, (a, b) -> a + b)", ".map(w -> w.charAt(0))", ".map(w -> w.length() > 1)", ".map(w -> w.length() + 0.5)", ".each(w -> { })", f".by({name}::gen)", ".map(w -> z -> w)", ".map(w -> x ? 1 : 2L)", ".map(w -> x ? 1 : w)"])
        if r.random() < 0.55:
            (called, _), types = r.choice(list(methods.items()))
            args = [function(vars, deep, counts[t.split("<")[0]]) if t.split("<")[0] in kinds else value(vars, deep) for t in types]
            return f"{called}({', '.join(args)})"
        on = r.choice(["bs", "bs", "bi", "bi", "bt", "bn", "Box.of(s)", "Box.of(1)", "raw"] + [v for v in vars])
        if deep < 3 and r.random() < 0.4:
            on = call(vars, deep + 1)
        which, count = r.choice([("map", 1), ("map", 1), ("map", 1), ("flat", 1), ("only", 1), ("by", 1), ("each", 1), ("fold", 2), ("make", 0), ("then", 1)])
        if which == "fold":
            return f"{on}.fold({value(vars, deep)}, {function(vars, deep, r.choice([1, 2, 2]))})"
        if which == "make":
            return f"Box.make({function(vars, deep, 0)})"
        if which == "then":
            return f"fs.then({function(vars, deep, 1)})"
        return f"{on}.{which}({function(vars, deep, count)})"

    def want():
        k = r.choice(["Fun", "Fun", *kinds])
        args = [r.choice(["String", "Integer", "Object", "T", "Number", "? super String", "?", "? extends Number", "Box<String>"]) for _ in range(kinds[k])]
        return k + (f"<{', '.join(args)}>" if args else ""), counts[k]

    plain = lambda: r.choice(["Object", "String", "Integer", "int", "Box<String>", "Box<Integer>", "Box<?>", "Box<? extends Number>", "Box<T>", "Number", "T"])

    def statement(i):
        k = r.random()
        if k < 0.2:
            t, count = want()
            return r.choice([f"{t} w{i} = {function([], 0, count)};", f"{t} w{i} = {function([], 0, count)};", f"Object w{i} = ({t}) {function([], 1, count)};", f"{t} w{i} = null; w{i} = {function([], 0, count)};"])
        e = call([], 0)
        return r.choice([f"var v{i} = {e};\n    {plain()} w{i} = v{i};", f"var v{i} = {e};\n    {plain()} w{i} = v{i};", f"{plain()} w{i} = {e};", f"{plain()} w{i} = {e};", f"Object w{i} = {e};", f"{e};", f"{e};", f"Object w{i} = {e} + \"\";"])

    text += f"class {name}<T> {{\n{body}  static int stat(String s) {{ return 0; }}\n  static Integer both(Integer a) {{ return a; }}\n  static String both(String a) {{ return a; }}\n  static <G> G gen(G g) {{ return g; }}\n  static String thrower(String s) throws Exception {{ return s; }}\n  static void nothing(Object o) {{ }}\n  int one(String s) {{ return 0; }}\n  String two(String a, Integer b) {{ return a; }}\n"
    text += f"  void go(boolean x, int k, Object o, T t, String s, Integer i, Box raw, Box<?> any, Box<? extends Number> num, Box<String> bs, Box<Integer> bi, Box<T> bt, Box<Number> bn, Fun<String, Integer> fs) {{\n    "
    text += "\n    ".join(statement(i) for i in range(r.choice([1, 1, 2]))) + "\n  }\n}\n"
    return text


def stream_program(r, name):
    """Chains of streams with collectors inside collectors. The generator knows the type of everything, so most
    programs are right, and `same` shows exactly which type was found for a `var`."""
    count = [0]
    simple = ["String", "Integer", "Long", "Double", "Boolean", "Item"]
    known = {"Integer": {"to_int": ["{}", "{} * 2", "{}.intValue()"]}, "String": {"to_int": ["{}.length()", "{}.charAt(0)"]}, "Item": {"to_int": ["{}.size()", "{}.name().length()"]}}

    def fresh():
        count[0] += 1
        return f"a{count[0]}"

    def lam(body):
        v = fresh()
        e = body(v)
        return r.choice([f"{v} -> {e}", f"{v} -> {e}", f"{v} -> {e}", f"({v}) -> {e}", f"{v} -> {{ return {e}; }}", f"{v} -> {{ if (x) return {e}; return {e}; }}"])

    def body(t, v, deep):
        """What a function makes of `v` of the type `t`: the expression and its type."""
        options = [(v, t), ("s", "String"), (f"{v} + s", "String"), (f"{v}.hashCode()", "Integer"), (f"{v} == null", "Boolean"), (f"List.of({v})", f"List<{t}>"), (f"Optional.of({v})", f"Optional<{t}>"), (f"new ArrayList<>(List.of({v}))", f"ArrayList<{t}>"), (f"Map.entry({v}, s)", f"Map.Entry<{t}, String>"), (f"x ? {v} : null", t)]
        if t == "Item":
            options += [(f"{v}.name()", "String"), (f"{v}.size()", "Integer"), (f"{v}.tags()", "List<String>"), (f"{v}.price()", "Double"), (f"{v}.kind()", "String"), (f"{v}.big()", "Long")] * 2
        if t == "Integer":
            options += [(f"{v} + 1", "Integer"), (f"{v} * 2L", "Long"), (f"{v} / 2.0", "Double"), (f"x ? {v} : 1", "Integer")]
        if t == "String":
            options += [(f"{v}.length()", "Integer"), (f"{v}.trim()", "String"), (f"{v}.isEmpty()", "Boolean"), (f"{v}.split(s)", "String[]"), (f"new Item({v})", "Item")]
        if t.startswith("List<"):
            options += [(f"{v}.get(0)", t[5:-1]), (f"{v}.size()", "Integer")] * 2
        if t.startswith("Map.Entry<") and t.endswith(", String>"):
            options += [(f"{v}.getKey()", t[10:-9]), (f"{v}.getValue()", "String")] * 2
        if deep < 2 and t.startswith("List<"):
            c, u = collector(t[5:-1], deep + 1)
            options += [(f"{v}.stream().collect({c})", u)] * 3
        return r.choice(options)

    def function(t, deep):
        """A function from `t`, as an argument, and the type of its result."""
        refs = {"Item": [("Item::name", "String"), ("Item::size", "Integer"), ("Item::tags", "List<String>"), ("Item::price", "Double"), ("Item::kind", "String")], "String": [("String::length", "Integer"), ("String::trim", "String"), ("Item::new", "Item"), ("String::toUpperCase", "String")], "Integer": [("String::valueOf", "String"), ("Integer::doubleValue", "Double")], "Long": [("Long::intValue", "Integer")]}.get(t, []) + [("Object::toString", "String"), ("Function.identity()", t), ("Optional::of", f"Optional<{t}>"), ("List::of", f"List<{t}>")]
        if r.random() < 0.35:
            return r.choice(refs)
        v = fresh()
        e, u = body(t, v, deep)
        return r.choice([f"{v} -> {e}", f"{v} -> {e}", f"{v} -> {e}", f"({v}) -> {e}", f"({t} {v}) -> {e}", f"{v} -> {{ return {e}; }}"]), u

    def key(t):
        for _ in range(20):
            f, u = function(t, 9)
            if u in simple and u != "Item" and "null" not in f.split(":")[-1]:
                return f, u
        return "Object::toString", "String"

    def test(t):
        return r.choice([lam(lambda v: f"{v} != null"), lam(lambda v: f"{v}.hashCode() > 3"), "Objects::nonNull", "Predicate.not(Objects::isNull)", "Predicate.isEqual(null)"])

    def number(t):
        return lam(lambda v: r.choice(known.get(t, {"to_int": ["{}.hashCode()"]})["to_int"]).format(v))

    def order(t):
        f, _ = key(t)
        g, _ = key(t)
        typed = lam(lambda v: f"{v}.hashCode()")
        plain = [f"Comparator.comparing({f})", f"Comparator.comparingInt({typed})", f"(p{count[0]}, q{count[0]}) -> p{count[0]}.hashCode() - q{count[0]}.hashCode()", f"Comparator.<{t}, String>comparing(z -> z.toString()).reversed()", f"Comparator.comparing({f}, Comparator.reverseOrder())"]
        if t == "Item":
            plain += [f"Comparator.comparing(Item::name).thenComparing({g})", "Comparator.comparing(Item::size).reversed().thenComparing(Item::name)", "Comparator.comparingInt(Item::size).thenComparing(Item::name, Comparator.reverseOrder())"]
        if t in ("String", "Integer", "Long", "Double"):
            plain += ["Comparator.reverseOrder()", "Comparator.naturalOrder()", f"{t}::compareTo", "Collections.reverseOrder()"]
        return r.choice(plain)

    def collector(t, deep):
        """A collector of elements of the type `t`, and the type of its result."""
        c = "Collectors."
        k = r.random()
        if deep > 3 or k < 0.3:
            options = [(c + "toList()", f"List<{t}>"), (c + "toSet()", f"Set<{t}>"), (c + "counting()", "Long"), (c + "toCollection(TreeSet::new)", f"TreeSet<{t}>"), (c + "toCollection(() -> new ArrayList<>())", f"ArrayList<{t}>"), (c + f"summingInt({number(t)})", "Integer"), (c + f"averagingInt({number(t)})", "Double"), (c + f"summingLong({number(t)})", "Long"), (c + f"summarizingInt({number(t)})", "IntSummaryStatistics"), (c + f"maxBy({order(t)})", f"Optional<{t}>"), (c + "toUnmodifiableList()", f"List<{t}>"), (c + "reducing((p, q) -> q)", f"Optional<{t}>"), (c + f"reducing(0, {number(t)}, Integer::sum)", "Integer"), (c + "reducing(0, z -> 1, (p, q) -> p + q)", "Integer")]
            if t == "String":
                options += [(c + 'joining(", ")', "String"), (c + "joining()", "String")] * 2
            return r.choice(options)
        k = r.randrange(10)
        if k < 2:
            f, u = key(t)
            d, w = collector(t, deep + 1)
            return r.choice([(c + f"groupingBy({f})", f"Map<{u}, List<{t}>>"), (c + f"groupingBy({f}, {d})", f"Map<{u}, {w}>"), (c + f"groupingBy({f}, {d})", f"Map<{u}, {w}>"), (c + f"groupingBy({f}, TreeMap::new, {d})", f"TreeMap<{u}, {w}>"), (c + f"groupingBy({f}, () -> new LinkedHashMap<>(), {d})", f"LinkedHashMap<{u}, {w}>")])
        if k < 4:
            f, u = function(t, deep)
            d, w = collector(u, deep + 1)
            return c + f"mapping({f}, {d})", w
        if k == 4:
            f, u = key(t)
            g, w = function(t, deep)
            merge = r.choice(["(p, q) -> p", "(p, q) -> q", "(p, q) -> { return x ? p : q; }"])
            return r.choice([(c + f"toMap({f}, {g})", f"Map<{u}, {w}>"), (c + f"toMap({f}, {g}, {merge})", f"Map<{u}, {w}>"), (c + f"toMap({f}, {g}, {merge}, LinkedHashMap::new)", f"LinkedHashMap<{u}, {w}>"), (c + f"toMap({f}, {g}, {merge}, TreeMap::new)", f"TreeMap<{u}, {w}>")])
        d, w = collector(t, deep + 1)
        if k == 5:
            return c + f"partitioningBy({test(t)}, {d})", f"Map<Boolean, {w}>"
        if k == 6:
            return c + f"filtering({test(t)}, {d})", w
        if k == 7:
            f, u = function(w, 9)
            return c + f"collectingAndThen({d}, {f})", u
        if k == 8:
            e, u = collector(t, deep + 1)
            return r.choice([(c + f"teeing({d}, {e}, Map::entry)", f"Map.Entry<{w}, {u}>"), (c + f"teeing({d}, {e}, (p, q) -> List.of(p))", f"List<{w}>"), (c + f"teeing({d}, {e}, (p, q) -> q)", u)])
        e, u = collector("String", deep + 1)
        return c + f"flatMapping({lam(lambda v: f'Stream.of({v} + s)')}, {e})", u

    def chain():
        e, t = r.choice([("items.stream()", "Item"), ("items.stream()", "Item"), ("names.stream()", "String"), ("numbers.stream()", "Integer"), ("IntStream.range(0, 9).boxed()", "Integer"), ('Stream.of("a", s)', "String"), ("Stream.of(1, 2)", "Integer"), ("Arrays.stream(s.split(s))", "String"), ("Stream.iterate(1, z -> z + 1)", "Integer"), ("s.chars().mapToObj(z -> (char) z + s)", "String"), ("Stream.<Item>empty()", "Item"), ("ages.entrySet().stream().map(z -> z.getKey())", "String"), ("Stream.concat(names.stream(), Stream.of(s))", "String"), ("IntStream.of(1).mapToObj(Integer::toString)", "String")])
        for _ in range(r.choice([0, 1, 1, 2, 2, 3, 4])):
            k = r.randrange(9)
            if k < 4:
                f, u = function(t, 0)
                e, t = f"{e}.map({f})", u
            elif k == 4:
                e = f"{e}.filter({test(t)})"
            elif k == 5:
                e = f"{e}.sorted({order(t)})"
            elif k == 6:
                e, t = r.choice([(f"{e}.flatMap({lam(lambda v: f'Stream.of({v}, {v})')})", t), (f"{e}.flatMap(z -> names.stream())", "String"), (f"{e}.map(List::of).flatMap(List::stream)", t), (f"{e}.flatMap(z -> names.stream().map(w -> z + w))", "String"), (f"{e}.<String>mapMulti((z, w) -> w.accept(s))", "String")])
            elif k == 7:
                e, t = r.choice([(f"{e}.mapToInt({number(t)}).boxed()", "Integer"), (f"{e}.mapToInt({number(t)}).mapToObj(z -> s + z)", "String"), (f"{e}.mapToDouble({number(t)}).map(z -> z / 2).boxed()", "Double"), (f"{e}.mapToLong({number(t)}).filter(z -> z > 1).mapToObj(z -> z)", "Long")])
            else:
                e = r.choice([f"{e}.distinct()", f"{e}.limit(3)", f"{e}.skip(1)", f"{e}.peek(z -> {{ }})", f"{e}.takeWhile({test(t)})", f"{e}.sorted()", f"{e}.peek(System.out::println)"])
        k = r.random()
        if k < 0.6:
            c, u = collector(t, 0)
            return f"{e}.collect({c})", u
        return r.choice([(f"{e}.toList()", f"List<{t}>"), (f"{e}.findFirst()", f"Optional<{t}>"), (f"{e}.max({order(t)})", f"Optional<{t}>"), (f"{e}.count()", "Long"), (f"{e}.reduce((p, q) -> p)", f"Optional<{t}>"), (f"{e}.reduce(0, (p, q) -> p + 1, Integer::sum)", "Integer"), (f"{e}.mapToInt({number(t)}).sum()", "Integer"), (f"{e}.anyMatch({test(t)})", "Boolean"), (f"{e}.findFirst().orElse(null)", t), (f"{e}.map(z -> s).toArray(String[]::new)", "String[]"), (f"{e}.collect(ArrayList<{t}>::new, ArrayList::add, ArrayList::addAll)", f"ArrayList<{t}>"), (f"{e}.findAny().map(z -> s).orElseGet(() -> s)", "String")])

    lines = []
    for i in range(r.choice([1, 1, 2, 3])):
        e, t = chain()
        wrong = r.random()
        if wrong < 0.1:
            t = t.replace(*r.choice([("String", "Integer"), ("List<", "Set<"), ("Integer", "Long"), ("Map<", "HashMap<")]))
        if wrong > 0.93:
            e = e.replace(*r.choice([("z -> ", ""), ("Integer::sum", "String::concat"), ("toList()", "toLists()"), ("Item::name", "Item::nam"), (".map(", ".mapToInt("), ("s)", "1)")]), 1)
        lines.append(r.choice([f"{t} v{i} = {e};", f"var v{i} = {e};\n    var u{i} = same(v{i});\n    Same<{t}> w{i} = u{i};", f"var v{i} = {e};\n    var u{i} = same(v{i});\n    Same<{t}> w{i} = u{i};", f"System.out.println({e});", f"for (var v{i} : List.of({e})) {{ var u{i} = same(v{i}); Same<{t}> w{i} = u{i}; }}"]))
    text = "\n    ".join(lines)
    return f"""import java.util.*;
import java.util.function.*;
import java.util.stream.*;
class Same<T> {{ }}
class Item {{
  Item(String s) {{ }}
  String name() {{ return ""; }}
  String kind() {{ return ""; }}
  int size() {{ return 0; }}
  Long big() {{ return 0L; }}
  double price() {{ return 0; }}
  List<String> tags() {{ return null; }}
}}
class {name} {{
  static <T> Same<T> same(T t) {{ return null; }}
  void go(boolean x, String s, List<Item> items, List<String> names, List<Integer> numbers, Map<String, Integer> ages) {{
    {text}
  }}
}}
"""


def answers(command, paths):
    run = subprocess.run([*command, *paths], capture_output=True, text=True)
    if run.returncode not in (0, 1):
        sys.exit(f"{command[0]} ended with status {run.returncode}\n{run.stderr[-2000:]}")
    return [line.split(" ", 1)[1].replace("compiler.err.", "") for line in run.stdout.splitlines()]


def reported(java, path, error):
    """Is this one of javac's errors for a program about inference or lambdas? In a call with mistakes in several arguments, the
    order of javac's errors depends on why each method did not fit; see docs/status.md."""
    text = pathlib.Path(path).read_text()
    if "Num<Integer> nums" not in text and "interface Fun<" not in text:
        return False
    run = subprocess.run([f"{java}/bin/javac", "-XDrawDiagnostics", "-Xlint:none", "-d", f"{path}.out", path], capture_output=True, text=True)
    place, key = error.split(": ")
    return f":{place}: compiler.err.{key}:" in run.stdout + run.stderr


def refused(java, path):
    """Does javac refuse this only because it finds no type for variables that lean on each other? We find one; see docs/status.md."""
    run = subprocess.run([f"{java}/bin/javac", "-XDrawDiagnostics", "-Xlint:none", "-d", f"{path}.out", path], capture_output=True, text=True)
    first = (run.stdout + run.stderr).split("\n")[0]
    return "incompatible.upper.bounds" in first and "Comparable<? super" in first


PROGRAMS = [program, generic_program, inferring_program, function_program, stream_program]
if len(sys.argv) > 3:
    PROGRAMS = [f for f in PROGRAMS if f.__name__ == sys.argv[3]]
r = random.Random(SEED)
keep = ROOT / "target/calls"
keep.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as d:
    paths = []
    for i in range(COUNT):
        path = pathlib.Path(d, f"T{i}.java")
        path.write_text(PROGRAMS[i % len(PROGRAMS)](r, f"T{i}"))
        paths.append(str(path))
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    theirs = answers([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java")], paths)
    ours = answers([str(ROOT / "compiler/target/release/qahwac"), "check"], paths)
    different = later = fine = order = known = 0
    for path, a, b in zip(paths, theirs, ours, strict=True):
        fine += a == "ok"
        if b.startswith("not supported"):
            later += 1
        elif a != b and "ok" not in (a, b) and reported(java, path, b):
            order += 1
        elif a != b == "ok" and refused(java, path):
            known += 1
        elif a != b:
            different += 1
            if different <= 10:
                kept = keep / pathlib.Path(path).name
                kept.write_text(pathlib.Path(path).read_text())
                print(f"{kept}\n    javac {a}\n    ours  {b}")
print(f"seed {SEED}: {COUNT} programs, {fine} correct, {later} not supported yet, {order} with their errors in another order, {known} that only javac refuses, {different} different")
sys.exit(different > 0)
