#!/usr/bin/env python3
"""Write random programs with lambdas and method references, and compare what they do with the JDK.

    tools/fuzz/functions.py [seconds] [seed]

It works like programs.py. Values fail now and then; the message and the trace of that must be the same too, with the
names that javac gives to the methods of lambdas.
"""
import random, sys
import programs

BOX = {"int": "Integer", "long": "Long", "char": "Character", "boolean": "Boolean", "double": "Double"}
FACES = """
interface Get<T> { T get(); }
interface Map<A, B> { B map(A a); default <C> Map<A, C> then(Map<? super B, ? extends C> g) { return a -> g.map(map(a)); } }
interface Two<A, B, C> { C two(A a, B b); static <T> Two<T, T, T> first() { return (a, b) -> a; } }
interface Str extends Map<String, String> { }
interface Same<T> extends Map<T, T> { T map(T t); }
interface Num { int num(int a, int b); default Num swap() { return (a, b) -> num(b, a); } }
interface Test<T> { int MADE = Main.note("Test"); boolean test(T t); default Test<T> not() { return t -> !test(t); } }
interface Act { void act(); }
interface Eat<T> { void eat(T t); }
interface Big<T extends Number & Comparable<T>> { T big(T a, T b); }
interface Wide { long wide(int i); }
interface Any { Object any(Object... xs); }
""".strip().splitlines()
# The parameters and the result of each interface, and its method; the letters are its type arguments.
SHAPES = {
    "Get": ("", "A", "get"), "Map": ("A", "B", "map"), "Two": ("AB", "C", "two"), "Same": ("A", "A", "map"),
    "Str": (["String"], "String", "map"), "Num": (["int", "int"], "int", "num"), "Test": ("A", "boolean", "test"),
    "Act": ("", "void", "act"), "Eat": ("A", "void", "eat"), "Big": ("AA", "A", "big"), "Wide": (["int"], "long", "wide"),
    "Function": ("A", "B", "apply"), "Supplier": ("", "A", "get"), "BiFunction": ("AB", "C", "apply"),
    "UnaryOperator": ("A", "A", "apply"), "BinaryOperator": ("AA", "A", "apply"), "Predicate": ("A", "boolean", "test"),
    "Consumer": ("A", "void", "accept"), "IntFunction": (["int"], "A", "apply"), "ToIntFunction": ("A", "int", "applyAsInt"),
    "IntBinaryOperator": (["int", "int"], "int", "applyAsInt"), "IntUnaryOperator": (["int"], "int", "applyAsInt"),
    "IntPredicate": (["int"], "boolean", "test"), "Runnable": ("", "void", "run"), "ToLongFunction": ("A", "long", "applyAsLong"),
}
COUNT = {"Get": 1, "Map": 2, "Two": 3, "Same": 1, "Test": 1, "Eat": 1, "Big": 1, "Function": 2, "Supplier": 1, "BiFunction": 3, "UnaryOperator": 1, "BinaryOperator": 1, "Predicate": 1, "Consumer": 1, "IntFunction": 1, "ToIntFunction": 1, "ToLongFunction": 1}
# The methods of objects that a reference can name: the object, the other parameters, the result, the name.
METHODS = [
    ("String", [], "int", "length"), ("String", [], "String", "trim"), ("String", ["String"], "String", "concat"), ("String", ["String"], "int", "compareTo"),
    ("String", ["int"], "char", "charAt"), ("String", ["int"], "String", "substring"), ("String", ["Object"], "boolean", "equals"), ("String", [], "boolean", "isEmpty"),
    ("Integer", [], "int", "intValue"), ("Integer", [], "long", "longValue"), ("Integer", ["Integer"], "int", "compareTo"), ("Integer", [], "String", "toString"),
    ("Long", [], "int", "intValue"), ("Object", [], "String", "toString"), ("Object", ["Object"], "boolean", "equals"), ("Object", [], "int", "hashCode"),
    ("K", [], "int", "size"), ("K", ["int"], "K", "more"), ("K", ["K"], "K", "join"), ("K", [], "String", "toString"), ("K", ["Integer"], "Object", "boxed"), ("int[]", [], "int[]", "clone"),
]
STATICS = [
    (["int"], "Integer", "Integer::valueOf"), (["String"], "int", "Integer::parseInt"), (["int", "int"], "int", "Integer::sum"), (["int", "int"], "int", "Math::max"), (["Object"], "String", "String::valueOf"),
    (["int"], "K", "K::new"), (["K"], "K", "K::new"), ([], "K", "K::new"), (["int"], "int[]", "int[]::new"), (["int"], "Integer[]", "Integer[]::new"), (["long", "long"], "int", "Long::compare"),
]
BASE = ["int", "int", "long", "String", "String", "boolean", "Integer", "Integer", "Long", "Object", "K", "int[]", "char", "Character", "double"]
REFS = ["Integer", "Integer", "String", "String", "Long", "Object", "K", "int[]", "Character", "Boolean"]


def written(t):
    return t if isinstance(t, str) else t[0] + (f"<{', '.join(written(a) for a in t[1:])}>" if len(t) > 1 else "")


def shape(t):
    params, result, name = SHAPES[t[0]]
    fill = lambda x: t["ABC".index(x) + 1] if x in "ABC" and len(x) == 1 else x
    return [fill(p) for p in params], fill(result), name


class Program:
    expected = ()
    mistaken = False

    def __init__(self, seed):
        self.r = random.Random(seed)
        self.count = 0
        self.helpers = []  # the static methods for references
        self.size = 0

    def chance(self, p):
        return self.r.random() < p

    def fresh(self, letter):
        self.count += 1
        return f"{letter}{self.count}"

    def function_type(self, depth=0):
        name = self.r.choice(list(SHAPES))
        args = []
        for _ in range(COUNT.get(name, 0)):
            args.append(self.r.choice(["Integer", "Long"]) if name == "Big" else self.function_type(depth + 1) if depth < 1 and self.chance(0.12) else self.r.choice(REFS))
        return (name, *args)

    def type(self):
        return self.function_type() if self.chance(0.3) else self.r.choice(BASE)

    # ---- values ----

    def expr(self, scope, t, d):
        self.size += 1
        if self.size > 700:
            d = 0
        if not isinstance(t, str):
            return self.function(scope, t, d)
        known = [v for v, x in scope if x == t]
        if known and self.chance(0.45 if d > 0 else 0.8):
            return self.r.choice(known)
        if d <= 0 or self.chance(0.15):
            return self.simple(t)
        if self.chance(0.4):
            called = self.called(scope, t, d)
            if called:
                return called
        e = lambda x: self.expr(scope, x, d - 1)
        r = self.r
        options = {
            "int": [lambda: f"({e('int')} {r.choice('+-*&|^')} {e('int')})", lambda: f"({e('int')} {r.choice('/%')} {e('int')})", lambda: f"{self.object(scope, 'K', d)}.size()", lambda: f"{self.object(scope, 'String', d)}.length()", lambda: f"n[{r.randrange(3)}]++", lambda: f"{self.object(scope, 'int[]', d)}[{r.randrange(3)}]",
                    lambda: f"{self.object(scope, 'K', d)}.many({', '.join(e('int') for _ in range(r.randrange(3)))})", lambda: f"(switch ({e('int')} + 0) {{ case 1 -> id({e('Integer')}); case 2 -> {e('int')}; default -> id({e('int')}); }})", lambda: f"(n[{r.randrange(3)}] += {e('int')})", lambda: e("Integer")],
            "long": [lambda: f"({e('long')} + {e('int')})", lambda: e("int"), lambda: f"n[{r.randrange(3)}]--"],
            "String": [lambda: f"({e('String')} + {e(r.choice(['int', 'String', 'Object', 'K', 'char', 'Long']))})", lambda: f"String.valueOf({e('Object')})", lambda: f"{self.object(scope, 'K', d)}.toString()"],
            "boolean": [lambda: f"{e('int')} {r.choice(['<', '==', '>='])} {e('int')}", lambda: f"({e('boolean')} {r.choice(['&&', '||', '^'])} {e('boolean')})", lambda: f"{self.object(scope, 'Object', d)}.equals({e('Object')})"],
            "Integer": [lambda: e("int"), lambda: f"({e('boolean')} ? {e('Integer')} : {e('Integer')})"],
            "Long": [lambda: f"Long.valueOf({e('long')})"],
            "Object": [lambda: e(r.choice(["String", "Integer", "K", "int", "Long", "char"]))],
            "K": [lambda: f"new K({e('int')})", lambda: f"{self.object(scope, 'K', d)}.more({e('int')})", lambda: f"new K({e('int')}) {{ public String toString() {{ return \"sub\" + {e('int')} + super.toString(); }} }}"],
            "int[]": [lambda: f"new int[] {{{e('int')}, {e('int')}, {e('int')}}}", lambda: "n"],
            "char": [lambda: f"{self.object(scope, 'String', d)}.charAt({r.randrange(2)})"],
            "Character": [lambda: e("char")],
            "Boolean": [lambda: e("boolean")],
            "double": [lambda: f"({e('double')} * {e('int')})"],
            "Integer[]": [lambda: f"new Integer[] {{{e('Integer')}, {e('int')}}}"],
        }
        return r.choice(options[t])()

    def object(self, scope, t, d):
        """A value with something behind it."""
        e = self.expr(scope, t, d - 1)
        if e == "null" or e[-1] == "]" and "{" not in e and e != "n" and "[" not in t or e[0].isdigit() or e[0] in "-'" or t == "Object" and not e.startswith("("):
            return f"(({t}) {e})"
        return f"({e})" if e.startswith("new ") or e.startswith("(") else e

    def simple(self, t):
        r = self.r
        if self.chance(0.04) and t not in ("int", "long", "boolean", "char", "double"):
            return "null"
        return {
            "int": lambda: str(r.choice([0, 1, 1, 2, 3, 5, 7, 40, -1])), "long": lambda: f"{r.randint(-3, 9)}L", "String": lambda: r.choice(['"a"', '"bc"', '" d "', '"12"', '"xyz"', '""']),
            "boolean": lambda: r.choice(["true", "false", "n[0] > 1", "n[1] < 3"]), "Integer": lambda: str(r.choice([1, 2, 3, 200])), "Long": lambda: f"{r.randint(1, 300)}L", "Object": lambda: r.choice(['"o"', "5", "'c'", "new K(3)"]),
            "K": lambda: f"new K({r.randint(1, 9)})", "int[]": lambda: r.choice(["n", "new int[] {4, 5, 6}"]), "char": lambda: r.choice(["'q'", "'r'"]), "Character": lambda: "'s'", "Boolean": lambda: "true", "double": lambda: r.choice(["0.5", "2.0"]),
            "Integer[]": lambda: "new Integer[2]",
        }[t]()

    def fits(self, have, want):
        """Can a method that gives a `have` stand where a `want` is needed?"""
        if want == have or want == "void":
            return True
        if not isinstance(have, str) or not isinstance(want, str):
            return False
        small = {"int": ["char", "Integer", "Character"], "long": ["int", "char", "Integer", "Long"], "double": ["int", "long", "char"]}
        return have in small.get(want, []) or BOX.get(have) == want or BOX.get(want) == have or want == "Object" and have != "void" and have[-1] != "]"

    def called(self, scope, t, d):
        """A call of a function that gives a `t`."""
        known = [(v, x) for v, x in scope if not isinstance(x, str) and shape(x)[1] == t]
        if known and self.chance(0.75):
            v, x = self.r.choice(known)
        else:
            for _ in range(6):
                x = self.function_type(1)
                if shape(x)[1] == t:
                    break
            else:
                return None
            v = f"(({written(x)}) {self.function(scope, x, d - 1, True)})"
        params, _, name = shape(x)
        return f"{v}.{name}({', '.join(self.argument(scope, p, d - 1) for p in params)})"

    def argument(self, scope, t, d):
        e = self.expr(scope, t, d)
        return e

    # ---- functions ----

    def function(self, scope, t, d, cast=False):
        known = [v for v, x in scope if x == t]
        if known and self.chance(0.3):
            return self.r.choice(known)
        params, result, name = shape(t)
        if d > 0 and self.chance(0.25):
            more = self.combined(scope, t, d, cast)
            if more:
                return more
        if self.chance(0.4):
            ref = self.reference(scope, t, params, result, d)
            if ref:
                return ref
        if self.chance(0.03):
            return "null"
        return self.lambda_(scope, params, result, d)

    def combined(self, scope, t, d, cast):
        f = lambda x: self.function(scope, x, d - 1)
        on = lambda x: f"(({written(x)}) {self.function(scope, x, d - 1, True)})"
        r = self.r
        if not cast and self.chance(0.3):
            a, b = f(t), f(t)
            return f"({self.expr(scope, 'boolean', 0)} ? {a} : {b})"
        name = t[0]
        if name in ("Map", "Function"):
            x = r.choice(REFS)
            first, second = (name, t[1], x), (name, x, t[2])
            if name == "Map":
                return f"{on(first)}.then({f(second)})"
            return f"{on(first)}.andThen({f(second)})" if self.chance(0.5) else f"{on(second)}.compose({f(first)})"
        return {
            "Predicate": lambda: r.choice([f"{on(t)}.negate()", f"{on(t)}.and({f(t)})", f"{on(t)}.or({f(t)})"]),
            "Test": lambda: f"{on(t)}.not()", "Num": lambda: f"{on(t)}.swap()", "Consumer": lambda: f"{on(t)}.andThen({f(t)})",
            "IntUnaryOperator": lambda: f"{on(t)}.{r.choice(['andThen', 'compose'])}({f(t)})", "UnaryOperator": lambda: "UnaryOperator.identity()",
            "Get": lambda: f"id({on(t)})", "Runnable": lambda: f"id({on(t)})", "Two": lambda: "Two.first()" if t[1] == t[2] == t[3] else None,
            "BinaryOperator": lambda: f"id({on(t)})",
        }.get(name, lambda: None)()

    def lambda_(self, scope, params, result, d):
        names = [self.fresh("x") for _ in params]
        inside = scope + list(zip(names, params))
        if params and self.chance(0.3):
            head = "(" + ", ".join(f"{written(p)} {n}" for p, n in zip(params, names)) + ")"
        elif params and self.chance(0.1):
            head = "(" + ", ".join(f"var {n}" for n in names) + ")"
        else:
            head = names[0] if len(names) == 1 and self.chance(0.7) else f"({', '.join(names)})"
        if self.chance(0.3) and self.size < 500:
            body = self.block(inside, d - 1, self.r.randint(0, 2), False)
            if result != "void":
                if self.chance(0.2):
                    body.append(f"if ({self.expr(inside, 'boolean', 0)}) return {self.expr(inside, result, d - 1)};")
                body.append(f"return {self.expr(inside, result, d - 1)};")
            return f"{head} -> {{ {' '.join(body)} }}"
        if result == "void":
            return f"{head} -> {self.effect(inside, d - 1)}"
        return f"{head} -> {self.expr(inside, result, d - 1)}"

    def effect(self, scope, d):
        """An expression that can be a statement."""
        if self.chance(0.2):
            called = self.called(scope, "void", d)
            if called:
                return called
        if self.chance(0.15):
            return f"n[{self.r.randrange(3)}]++"
        return f"print({self.shown(scope, d)})"

    def shown(self, scope, d):
        return self.expr(scope, self.r.choice(["int", "String", "Integer", "Object", "long", "char", "boolean", "K", "Long"]), d)

    def reference(self, scope, t, params, result, d):
        r = self.r
        fits = []
        for own, more, gives, name in METHODS:
            if self.fits(gives, result) and all(isinstance(p, str) for p in params):
                if params and (params[0] == own or own == "Object" and params[0] in ("String", "K", "Object")) and len(params) == len(more) + 1 and all(self.fits(p, m) for p, m in zip(params[1:], more)):
                    if name != "toString" or own != "Integer":
                        fits += [lambda own=own, name=name: f"{own}::{name}"] * 2
                if len(params) == len(more) and all(self.fits(p, m) for p, m in zip(params, more)):
                    fits.append(lambda own=own, name=name: f"{self.object(scope, own, d)}::{name}")
        for more, gives, text in STATICS:
            if self.fits(gives, result) and len(params) == len(more) and all(isinstance(p, str) and self.fits(p, m) for p, m in zip(params, more)):
                fits += [lambda text=text: text] * 2
        if fits and self.chance(0.6):
            return r.choice(fits)()
        if d <= 0 or self.size > 500:
            return None
        return self.helper(t, params, result, d)

    def helper(self, t, params, result, d):
        """A reference to a new method with parameters and a result that fit."""
        def loose(t):
            if not isinstance(t, str) or self.chance(0.5):
                return t
            return self.r.choice([x for x in ["int", "long", "Integer", "Long", "Object", "double", "String", "char", "Character", "K"] if self.fits(t, x) and not (t in BOX.values() and x in ("long", "double"))] or [t])
        own = [loose(p) for p in params]
        gives = result
        if result == "void":
            gives = self.r.choice(["void", "int", "String"])
        elif isinstance(result, str) and self.chance(0.4):
            gives = self.r.choice([x for x in BASE if self.fits(x, result)] or [result])
        names = [self.fresh("p") for _ in own]
        spread = own and isinstance(own[-1], str) and self.chance(0.25)
        name = self.fresh("s")
        inside = list(zip(names, own))
        if spread:
            inside[-1] = (names[-1] + "[0]", own[-1])
        head = ", ".join(f"{written(x)}{'...' if spread and i + 1 == len(own) else ''} {n}" for i, (x, n) in enumerate(zip(own, names)))
        scope = [("n", "int[]"), *inside]
        kind = self.r.choice(["static", "static", "bound", "super"])
        body = self.block(scope, d - 1, self.r.randint(0, 1), False)
        if gives != "void":
            body.append(f"return {self.expr(scope, gives, d - 1)};")
        text = f"{written(gives)} {name}({head}) {{ {' '.join(body)} }}"
        if kind == "static":
            self.helpers.append(("static " + text, None))
            return f"Main::{name}"
        self.helpers.append((None, text))
        if kind == "bound":
            return f"new M()::{name}"
        self.helpers.append((None, None, f"{written(t)} {name}_() {{ return super::{name}; }}"))
        return f"new L().{name}_()"

    # ---- statements ----

    def block(self, scope, d, count, top):
        lines = []
        for _ in range(count):
            lines += self.statement(scope, d, top)
        return lines

    def list(self, scope, d):
        """Calls of the methods of a list that take functions."""
        r = self.r
        t, v = r.choice(["String", "Integer", "Long", "K"]), self.fresh("l")
        values = ", ".join(self.simple(t) for _ in range(r.randint(1, 4)))
        lines = [f"{r.choice(['List', 'ArrayList'])}<{t}> {v} = new ArrayList<>(Arrays.asList({values}));"]
        f = lambda *x: self.function(scope, x, d - 1)
        key = r.choice(["String", "Integer", "Long", "Character"])
        first = r.choice([
            lambda: f"Comparator.comparing(({written(('Function', t, key))}) {self.function(scope, ('Function', t, key), d - 1, True)})",
            lambda: f"Comparator.comparing({self.lambda_(scope, [t], key, d - 1)})",
            lambda: f"Comparator.comparingInt(({t} y) -> {self.expr(scope + [('y', t)], 'int', d - 1)})",
            lambda: f"Comparator.<{t}, {key}>comparing({f('Function', t, key)})",
        ])
        order = first()
        # After a lambda without types, a wrong one for `? super Object` has its error in another place; see docs/status.md.
        if self.chance(0.4) and order.startswith(("Comparator.comparing(((", "Comparator.comparingInt", "Comparator.<")):
            order += r.choice([".reversed()", f".thenComparing({f('Function', t, key)})", f".thenComparingInt({f('ToIntFunction', t)})", f".thenComparingLong({f('ToLongFunction', t)})"])
        for _ in range(r.randint(1, 3)):
            lines.append(r.choice([
                lambda: f"{v}.forEach({f('Consumer', t)});",
                lambda: f"print({v}.removeIf({f('Predicate', t)}));",
                lambda: f"{v}.replaceAll({f('UnaryOperator', t)});",
                lambda: f"{v}.sort({order});",
                lambda: f"Collections.sort({v}, {order});",
                lambda: f"print({v}.toArray({t}[]::new).length);",
                lambda: f"print(Collections.max({v}, {order}));",
                lambda: f"{v}.iterator().forEachRemaining({f('Consumer', t)});",
            ])())
        return [*lines, f"print({v});"]

    def map(self, scope, d):
        """Calls of the methods of a map or its views. Objects without a hash of their own are no keys: their order differs in each run."""
        r = self.r
        k, t, v = r.choice(["String", "Integer", "Long", "Character"]), r.choice(["String", "Integer", "Long", "K"]), self.fresh("m")
        key, value = lambda: self.expr(scope, k, d - 1), lambda: self.expr(scope, t, d - 1)
        lines = [f"{r.choice(['HashMap', 'java.util.Map', 'var'])}<{k}, {t}> {v} = new HashMap<{r.choice(['', f'{k}, {t}'])}>();"]
        if lines[0].startswith("var"):
            lines = [f"var {v} = new HashMap<{k}, {t}>();"]
        lines += [f"{v}.put({self.simple(k)}, {self.simple(t)});" for _ in range(r.randint(1, 5))]
        f = lambda *x: self.function(scope, x, d - 1)
        for _ in range(r.randint(2, 5)):
            x, y = self.fresh("k"), self.fresh("y")
            inside = scope + [(x, k), (y, t)]
            lines += r.choice([
                lambda: [f"print({v}.put({key()}, {value()}));"],
                lambda: [f"print({v}.{r.choice(['get', 'remove', 'containsKey', 'containsValue'])}({r.choice([key, value])()}));"],
                lambda: [f"print({v}.getOrDefault({key()}, {value()}));"],
                lambda: [f"print({v}.putIfAbsent({key()}, {value()}));"],
                lambda: [f"print({v}.computeIfAbsent({key()}, {f('Function', k, t)}));"],
                lambda: [f"print({v}.{r.choice(['compute', 'computeIfPresent'])}({key()}, {f('BiFunction', k, t, t)}));"],
                lambda: [f"print({v}.merge({key()}, {value()}, {f('BinaryOperator', t) if self.chance(0.3) else f('BiFunction', t, t, t)}));"],
                lambda: [f"{v}.forEach(({x}, {y}) -> {self.effect(inside, d - 1)});"],
                lambda: [f"{v}.replaceAll(({x}, {y}) -> {self.expr(inside, t, d - 1)});"],
                lambda: [f"print({v}.{r.choice(['keySet', 'values', 'entrySet'])}());"],
                lambda: [f"print({v}.keySet().removeIf({f('Predicate', k)}));"],
                lambda: [f"print({v}.values().removeIf({f('Predicate', t)}));"],
                lambda: [f"for ({r.choice([k, 'var'])} {x} : {v}.keySet()) {{", *self.block(scope + [(x, k)], d - 1, 1, False), "}"],
                lambda: [f"for (java.util.Map.Entry<{k}, {t}> {x} : {v}.entrySet()) {{", *self.block(scope + [(f"{x}.getKey()", k), (f"{x}.getValue()", t)], d - 1, 1, False), "}"],
                lambda: [f"for (var {x} : {v}.entrySet()) print({x}.setValue({value()}));"],
                lambda: [f"var {x} = new ArrayList<>({v}.entrySet());", f"{x}.sort(java.util.Map.Entry.comparingBy{r.choice(['Key', 'Key', 'Value' if t != 'K' else 'Key'])}());", f"print({x});"],
                lambda: [f"Set<{k}> {x} = new HashSet<>({v}.keySet());", f"print({x}.add({key()}));", f"print({x}.contains({key()}) + \" \" + {x} + {x}.equals({v}.keySet()));"],
                lambda: [f"print(new HashMap<>({v}).equals({v}));"],
                lambda: [f"print(java.util.Map.of({key()}, {value()}).get({key()}));"],
            ])()
        return [*lines, f"print({v});"]

    def statement(self, scope, d, top):
        """Statements; the variables that they declare go into `scope`."""
        r = self.r
        k = r.randrange(13)
        if self.size > 600:
            k = 11
        if k < 4:
            t = self.type()
            v = self.fresh("v")
            notes = r.choice(['@SuppressWarnings({"unused"}) ', "@SuppressWarnings({}) "]) if self.chance(0.02) else ""
            line = f"{notes}{written(t)} {v} = {self.expr(scope, t, d)};"
            scope.append((v, t))
            return [line]
        if k == 4 and d > 0:
            x = self.fresh("i")
            if self.chance(0.5):
                return [f"for (int {x} : new int[] {{1, 2}}) {{", *self.block(scope + [(x, "int")], d - 1, 2, top), "}"]
            c = self.fresh("c")
            return [f"for (int {c} = 0; {c} < 2; {c}++) {{", f"int {x} = {c};", *self.block(scope + [(x, "int")], d - 1, 2, top), "}"]
        if k == 5:
            return [f"if ({self.expr(scope, 'boolean', d)}) {{", *self.block(scope[:], d - 1, 1, top), "}", *(["else {", *self.block(scope[:], d - 1, 1, top), "}"] if self.chance(0.4) else [])]
        if k in (6, 7) and d > 0:
            return ["try {", *self.block(scope[:], d, 2, top), "} catch (RuntimeException e) { show(e); }"]
        if k == 8 and d > 0:
            # A class in the method, which keeps what is around it.
            c, f, t = self.fresh("C"), self.fresh("f"), self.r.choice(["int", "String", "Integer", "K"])
            inner = [(f, t)]
            inside = scope + inner
            m = self.fresh("m")
            return [f"class {c} {{ {t} {f} = {self.expr(scope, t, d - 1)};", f"{t} {m}() {{", *self.block(inside, d - 1, 1, False), f"return {self.expr(inside, t, d - 1)}; }} }}", f"print(new {c}().{m}());"]
        if k == 12 and d > 0:
            return self.map(scope, d) if self.chance(0.5) else self.list(scope, d)
        if k == 9:
            t = self.function_type()
            params, result, name = shape(t)
            v = self.fresh("v")
            names = [self.fresh("q") for _ in params]
            inside = scope + list(zip(names, params))
            body = self.block(inside, d - 1, 1, False)
            if result != "void":
                body.append(f"return {self.expr(inside, result, d - 1)};")
            text = f"new {written(t)}() {{ public {written(result)} {name}({', '.join(f'{written(p)} {n}' for p, n in zip(params, names))}) {{ {' '.join(body)} }} }}"
            scope.append((v, t))
            return [f"{written(t)} {v} = {text};"]
        return [f"{self.effect(scope, d)};"]

    def text(self):
        r = self.r
        fields, inits = [], []
        main = [("n", "int[]")]
        out = []
        for _ in range(r.randint(0, 3)):
            t, v = self.function_type(), self.fresh("F")
            out.append(f"static final {written(t)} {v} = {self.function(main[:], t, 2)};")
            main.append((v, t))
        if self.chance(0.4):
            out += ["static {", *self.block(main[:], 2, 2, True), "}"]
        inner = main + [("total", "long"), ("kk", "K")]
        members = ["K kk = new K(8);", "long total = 5;"]
        for _ in range(r.randint(0, 2)):
            t, v = self.function_type(), self.fresh("g")
            members.append(f"{written(t)} {v} = {self.function(inner[:], t, 2)};")
            inner.append((v, t))
        self.size = min(self.size, 300)
        members += ["Main() {", *self.block(inner[:], 2, 1, True), "}", "Main(int a) {", *self.block(inner + [("a", "int")], 2, 1, True), "}"]
        self.size = min(self.size, 300)
        members += ["void inst(int a, String b) {", *self.block(inner + [("a", "int"), ("b", "String")], 3, r.randint(2, 4), True), "}"]
        members += ["void inst(Integer c) {", *self.block(inner + [("c", "Integer")], 3, r.randint(1, 3), True), "}"]
        self.size = min(self.size, 300)
        body = self.block(main[:] , 3, r.randint(3, 6), True)
        statics = [h[0] for h in self.helpers if h[0]]
        own = [h[1] for h in self.helpers if len(h) == 2 and h[1]]
        below = [h[2] for h in self.helpers if len(h) == 3]
        lines = ["import java.util.*;", "import java.util.function.*;", "class Main {", "static int[] n = {1, 2, 3};", "static int notes = 0;"]
        lines += ["static int note(String s) { System.out.println(\"note \" + s); return ++notes; }", "static void print(Object o) { System.out.println(o); }", "static <T> T id(T t) { return t; }"]
        lines += ["static void show(Throwable t) {", "System.out.println(t instanceof ClassCastException ? \"cast\" : t.toString());", "for (StackTraceElement e : t.getStackTrace()) if (!e.getClassName().startsWith(\"java.\") && !e.getClassName().startsWith(\"qahwa.\")) System.out.println(\"  \" + e);", "}"]
        lines += [*out, *members, *statics, "public static void main(String[] args) {", *body]
        lines += ["try { new Main().inst(4, \"four\"); } catch (RuntimeException e) { show(e); }", "new Main(3).inst(9);", "}", "}"]
        lines += ["class K {", "int v;", "K() { this(1); }", "K(int v) { this.v = v; }", "K(K k) { v = k.v + 1; }", "int size() { return v; }", "int many(int... i) { return i.length + v; }", "K more(int i) { v += i; return this; }", "K join(K k) { return new K(v + k.v); }", "Object boxed(Integer i) { return i + v; }", "public String toString() { return \"K\" + v; }", "public boolean equals(Object o) { return o instanceof K && ((K) o).v == v; }", "public int hashCode() { return v; }", "}"]
        lines += ["class M {", "int[] n = Main.n;", "static void print(Object o) { Main.print(o); }", "static void show(Throwable t) { Main.show(t); }", "static <T> T id(T t) { return t; }", *own, "}", "class L extends M {", *below, "}", *FACES]
        text, quote = [], False
        for ch in "\n".join(lines) + "\n":
            quote ^= ch in "\"'"
            text.append("\n" if ch == " " and not quote and self.chance(0.015) else ch)
        return "".join(text)


programs.Program = Program
if __name__ == "__main__":
    sys.exit(programs.main())
