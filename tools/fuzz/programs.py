#!/usr/bin/env python3
"""Write random programs that use everything Qahwa supports, and compare what they do with the JDK.

    tools/fuzz/programs.py [seconds] [seed]

Every program ends, because loops and methods use up `Main.fuel`. A program that differs is kept in
target/programs/. Programs that javac rejects are compared too, by their first error, but should be rare.
"""
import json, os, pathlib, random, re, subprocess, sys, time
from concurrent.futures import ThreadPoolExecutor

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "experiments/testing/oracle"))
sys.dont_write_bytecode = True
import oracle

KEEP = ROOT / "target/programs"
BATCH = 150
OPTIONS = ()  # for the JDK server
INTEGRAL = ["byte", "short", "char", "int", "long"]
NUMERIC = INTEGRAL + ["float", "double"]
TYPES = NUMERIC + ["boolean"]
WIDER = {
    "byte": ["short", "int", "long", "float", "double"], "short": ["int", "long", "float", "double"],
    "char": ["int", "long", "float", "double"], "int": ["long", "float", "double"], "long": ["float", "double"],
    "float": ["double"], "double": [], "boolean": [],
}
RANGE = {"byte": (-128, 127), "short": (-32768, 32767), "char": (0, 65535), "int": (-(2**31), 2**31 - 1), "long": (-(2**63), 2**63 - 1)}
# How tightly each operator binds. An operand with a lower number needs parentheses.
PRIMARY, POSTFIX, UNARY, TIMES, PLUS, SHIFT, LESS, EQUAL, AND, XOR, OR, LAND, LOR, CHOICE, ASSIGN = range(15, 0, -1)
BOX = {**{t: t.capitalize() for t in TYPES}, "int": "Integer", "char": "Character"}
THROWN = [
    "static class Oops extends RuntimeException { int n; Oops(int n) { super(n < 3 ? null : \"oops \" + n); this.n = n; } }",
    "static class Bad extends Exception { Bad(int n) { super(\"bad\", n < 5 ? null : new Oops(n)); } public String getMessage() { return super.getMessage() + 1; } }",
    "static class Held implements AutoCloseable { int n; Held(int n) { this.n = n; System.out.println(\"open \" + n); if (n % 7 == 5) throw new Oops(n); }",
    "    public void close() { System.out.println(\"close \" + n); if (n % 3 == 0) throw new Oops(n); } }",
    "static Held held(int n) { return n % 4 == 0 ? null : new Held(n); }",
    "static int endless(int n) { return n % 2 == 0 ? endless(n + 3) + 1 : endless(n, n) - n; }",
    "static int endless(long a, int b) { try { return endless(b + 1); } finally { b++; } }",
]
ANY = "?"  # a number whose type the generator does not work out


def promote(*types):
    if ANY in types:
        return ANY
    for wide in ("double", "float", "long"):
        if wide in types:
            return wide
    return "int"


class Boxed(str):
    """The type of something in a box. It counts as the type of the value, which it is nearly everywhere."""


def written(type):
    return BOX[type] if isinstance(type, Boxed) else type


class Var:
    def __init__(self, name, type, final=False, owner=None):
        self.name, self.type, self.final, self.owner = name, type, final, owner


class Method:
    def __init__(self, owner, name, params, result):
        self.owner, self.name, self.params, self.result = owner, name, params, result


class Program:
    expected = ("a value of several types", "switch on this type")  # what the program may use although it is not supported yet
    mistaken = False  # then it may use anything

    def __init__(self, seed):
        self.r = random.Random(seed)
        self.count = 0
        self.classes = ["Main"] + self.r.sample(["A", "B", "Counter"], self.r.randrange(3))
        self.methods = []
        for owner in self.classes:
            names = [f"m{i}" for i in range(self.r.randint(1, 3))]
            seen = set()
            for _ in range(self.r.randint(1, 5)):
                name = self.r.choice(names)
                params = tuple(self.type() for _ in range(self.r.randrange(4)))
                # Between a method with boxes and another one, a call is often ambiguous. calls.py looks at that.
                mixed = any((m.owner, m.name, len(m.params)) == (owner, name, len(params)) and any(isinstance(t, Boxed) for t in m.params + params) for m in self.methods)
                if (name, params) not in seen and not mixed:
                    seen.add((name, params))
                    self.methods.append(Method(owner, name, params, self.r.choice(TYPES + [Boxed("int"), Boxed("char"), "void", "void"])))
        self.fields = []
        self.trying = 0

    # Small helpers

    def chance(self, p):
        return self.r.random() < p

    def type(self):
        type = self.r.choice(TYPES + ["int"] * 4 + ["long", "double"])
        return Boxed(type) if self.chance(0.15) else type

    def fresh(self, letter="v"):
        self.count += 1
        return f"{letter}{self.count}"

    def wrap(self, e, level):
        """The text of an expression as an operand of an operator that binds at `level`."""
        text, binds, _ = e
        return f"({text})" if binds < level or self.chance(0.05) else text

    # Expressions: (text, how tightly it binds, type)

    def literal(self, type):
        r = self.r
        if type == "boolean":
            return r.choice(["true", "false"]), PRIMARY, type
        if type in ("float", "double"):
            suffix = r.choice("fF") if type == "float" else r.choice(["", "", "d", "D"])
            small = type == "float"
            text = r.choice([
                lambda: f"{r.randint(0, 100)}.{r.randint(0, 99)}",
                lambda: f".{r.randint(0, 999)}",
                lambda: f"{r.randint(1, 9)}e{r.randint(-37 if small else -300, 36 if small else 300)}",
                lambda: f"{r.random()!r}",
                lambda: r.choice(["0.0", "1.0", "0.1", "1e7", "9999999.0", "0.001", "16777217.0", "2147483648.0", "9.223372036854775807e18"]),
                lambda: f"0x1.{r.randrange(4096):x}p{r.randint(-100, 100)}",
                lambda: "3.4028235e38" if small else r.choice(["1.7976931348623157e308", "4.9e-324", "2.2250738585072014e-308"]),
            ])()
            return text + suffix, PRIMARY, type
        if type == "char" or type == "int" and self.chance(0.05):
            return r.choice(["'a'", "'Z'", "'0'", "' '", "'\\n'", "'\\''", "'\\\\'", "'\\u0041'", "'\\uffff'", "'\\0'", "'\\377'", "'é'", "'€'"]), PRIMARY, "char"
        if type in ("byte", "short"):
            low, high = RANGE[type]
            return f"({type}) {r.choice([0, 1, high, r.randint(0, high), r.randint(0, 70000)])}", UNARY, type
        n = r.choice([0, 1, 2, 3, 7, 10, r.randrange(100), r.randrange(1 << 31), RANGE[type][1], r.randrange(RANGE[type][1])])
        suffix = "L" if type == "long" else ""
        bits = 64 if type == "long" else 32
        form = r.randrange(12)
        if form == 0:
            return f"0x{r.getrandbits(bits):x}{suffix}", PRIMARY, type
        if form == 1:
            return f"0b{r.getrandbits(bits):b}{suffix}", PRIMARY, type
        if form == 2:
            return f"0{r.getrandbits(bits):o}{suffix}", PRIMARY, type
        if form == 3:
            return f"{n:_}{suffix}", PRIMARY, type
        if form == 4:
            return f"-{-RANGE[type][0]}{suffix}", UNARY, type
        return f"{n}{suffix}", PRIMARY, type

    def cast(self, e, type):
        """Exactly this type."""
        if e[2] == type and self.chance(0.95):
            return e
        operand = self.wrap(e, UNARY)
        if isinstance(e[2], Boxed) and type != e[2] and type not in WIDER[e[2]]:
            # A box can only become a wider number.
            operand = f"({e[2]}) {operand}"
        type = str(type)
        return f"({type}) {operand}", UNARY, type

    def fit(self, e, type):
        """An expression that can be assigned to this type."""
        return e if e[2] != ANY and not isinstance(type, Boxed) and type in WIDER[e[2]] and self.chance(0.8) else self.cast(e, type)

    def variables(self, scope, test):
        return [v for v in scope.values() if test(v)]

    def name(self, v, scope):
        """A variable by its simple name if that reaches it, or with its class."""
        if v.owner and (scope.get(v.name) is not v or v.owner != self.owner or self.chance(0.1)):
            return f"{v.owner}.{v.name}"
        return v.name

    def reachable(self, scope):
        """All variables: what the scope holds, and the fields of other classes."""
        return list(scope.values()) + [f for f in self.visible if scope.get(f.name) is not f]

    def expr(self, scope, depth, want=None):
        """Any expression, or one of exactly the wanted type."""
        type = want or self.type()
        e = self.boolean(scope, depth) if type == "boolean" else self.number(scope, depth, type)
        return self.cast(e, type) if want and e[2] != type else e

    def leaf(self, scope, type):
        found = [v for v in self.reachable(scope) if v.type == type]
        if found and self.chance(0.8):
            v = self.r.choice(found)
            return self.name(v, scope), PRIMARY, v.type
        return self.literal(type)

    def number(self, scope, depth, type):
        """A number, usually of this type."""
        r = self.r
        if depth <= 0:
            return self.leaf(scope, type)
        pick = r.random()
        if pick < 0.15:
            return self.leaf(scope, type)
        if pick < 0.50:
            return self.arithmetic(scope, depth, type)
        if pick < 0.56:
            e = self.expr(scope, depth - 1, r.choice(NUMERIC))
            op = r.choice(["-", "+", "~"] if e[2] in INTEGRAL else ["-", "+"])
            text = self.wrap(e, UNARY)
            return op + (" " if text[0] in "+-" else "") + text, UNARY, promote(e[2])
        if pick < 0.66:
            return self.cast(self.expr(scope, depth - 1, r.choice(NUMERIC)), type)
        if pick < 0.74:
            return self.call(scope, depth, type) or self.leaf(scope, type)
        if pick < 0.82:
            return self.change(scope, depth, type) or self.leaf(scope, type)
        if pick < 0.90:
            a, b = (self.expr(scope, depth - 1, type) for _ in range(2))
            if self.chance(0.3):
                a, b, type = self.expr(scope, depth - 1, r.choice(NUMERIC)), b, ANY
            return self.choice(scope, depth, a, b, type)
        if pick < 0.95 and depth > 1:
            return self.switch_value(scope, depth, type, mixed=self.chance(0.35))
        return self.leaf(scope, type)

    def choice(self, scope, depth, a, b, type):
        if type != ANY and (isinstance(a[2], Boxed) or isinstance(b[2], Boxed)):
            type = Boxed(type)
        test = self.wrap(self.boolean(scope, depth - 1), LOR)
        return f"{test} ? {self.wrap(a, ASSIGN)} : {self.wrap(b, CHOICE)}", CHOICE, type

    def arithmetic(self, scope, depth, type):
        r = self.r
        whole = type in INTEGRAL
        op, level = r.choice([("+", PLUS), ("-", PLUS), ("*", TIMES), ("/", TIMES), ("%", TIMES)] + ([("<<", SHIFT), (">>", SHIFT), (">>>", SHIFT), ("&", AND), ("|", OR), ("^", XOR)] if whole else []))
        # Operands of this type or a narrower one, so that the promoted type is often the wanted one.
        near = [t for t in NUMERIC if t == type or type in WIDER[t]]
        a = self.number(scope, depth - 1, r.choice(near))
        type = str(type)
        b = self.number(scope, depth - 1, r.choice(near if level != SHIFT else INTEGRAL))
        if level not in (PLUS, TIMES):
            a, b = (self.cast(e, "long") if e[2] not in INTEGRAL else e for e in (a, b))
        if op in "/%":
            b = self.divisor(b)
        result = promote(a[2]) if level == SHIFT else promote(a[2], b[2])
        right = self.wrap(b, level + 1)
        space = r.choice([" ", " ", ""]) if right[0] not in "+-" else " "
        return f"{self.wrap(a, level)}{space}{op}{space}{right}", level, result

    def divisor(self, e):
        """Almost never zero outside of `try`, because an exception ends the program."""
        if self.trying and self.chance(0.3):
            return e
        if self.chance(0.25):
            return self.constant()
        if e[2] == ANY:
            return self.cast(e, "double")
        if e[2] in INTEGRAL and self.chance(0.97):
            return f"({self.wrap(e, OR)} | 1)", PRIMARY, promote(e[2])
        return e

    def constant(self):
        """A whole number that is good to divide by: often a power of two."""
        n = self.r.choice([2, 2, 1, -1, 10, 1000000007, 1 << self.r.randrange(31), -(1 << self.r.randrange(31)), 1 << self.r.randrange(63)])
        long = abs(n) >= 2**31 or self.chance(0.2)
        return f"{n}{'L' if long else ''}", UNARY if n < 0 else PRIMARY, "long" if long else "int"

    def call(self, scope, depth, type):
        found = [m for m in self.methods if m.result == type]
        if not found:
            return None
        m = self.r.choice(found)
        return self.invoke(m, scope, depth), PRIMARY, m.result

    def invoke(self, m, scope, depth):
        arguments = ", ".join(self.argument(scope, depth, t) for t in m.params)
        owner = f"{m.owner}." if m.owner != self.owner or self.chance(0.1) else ""
        return f"{owner}{m.name}({arguments})"

    def argument(self, scope, depth, type):
        if type == "boolean":
            return self.boolean(scope, depth - 1)[0]
        return self.cast(self.number(scope, depth - 1, type), type)[0]

    def change(self, scope, depth, type=None):
        """An assignment or an increment, whose value has the type of the variable."""
        r = self.r
        found = [v for v in self.reachable(scope) if not v.final and (type is None or v.type == type)]
        if not found:
            return None
        v = r.choice(found)
        name = self.name(v, scope)
        if v.type != "boolean" and self.chance(0.35):
            op = r.choice(["++", "--"])
            return (f"{op}{name}", UNARY, v.type) if self.chance(0.5) else (f"{name}{op}", POSTFIX, v.type)
        if v.type == "boolean":
            op = r.choice(["=", "=", "&=", "|=", "^="])
            value = self.boolean(scope, depth - 1)
        else:
            ops = ["+=", "-=", "*=", "/=", "%="] + (["<<=", ">>=", ">>>=", "&=", "|=", "^="] if v.type in INTEGRAL else [])
            op = r.choice(["="] * 5 + ops) if v.type != ANY else r.choice(ops[:5])
            if isinstance(v.type, Boxed) and op != "=":
                # The result has to have exactly the type in the box.
                if v.type in ("byte", "short", "char"):
                    return f"{name}++", POSTFIX, v.type
                value = self.cast(self.number(scope, depth - 1, v.type), v.type)
                return f"{name} {op} {(self.divisor(value) if op in ('/=', '%=') and v.type != 'int' else value if op not in ('/=', '%=') else ('7', 0))[0]}", ASSIGN, v.type
            if op == "=":
                value = self.fit(self.expr(scope, depth - 1, r.choice(NUMERIC)), v.type)
            elif op in ("/=", "%="):
                value = self.divisor(self.number(scope, depth - 1, r.choice(NUMERIC)))
            elif op in ops[:5]:
                value = self.number(scope, depth - 1, r.choice(NUMERIC))
            else:
                value = self.expr(scope, depth - 1, r.choice(INTEGRAL))
        return f"{name} {op} {value[0]}", ASSIGN, v.type

    def boolean(self, scope, depth):
        r = self.r
        if depth <= 0:
            return self.leaf(scope, "boolean")
        pick = r.random()
        if pick < 0.05:
            a = self.expr(scope, depth - 1, r.choice(INTEGRAL))
            return f"{self.wrap(a, TIMES)} % {self.wrap(self.constant(), UNARY)} {r.choice(['==', '!='])} {r.choice(['0', '0L', '1'])}", EQUAL, "boolean"
        if pick < 0.45:
            a, b = (self.number(scope, depth - 1, r.choice(NUMERIC)) for _ in range(2))
            op, level = r.choice([("<", LESS), (">", LESS), ("<=", LESS), (">=", LESS), ("==", EQUAL), ("!=", EQUAL)])
            if isinstance(a[2], Boxed) and isinstance(b[2], Boxed) and a[2] != b[2]:
                a = f"({a[2]}) {self.wrap(a, UNARY)}", UNARY, str(a[2])
            return f"{self.wrap(a, level + 1)} {op} {self.wrap(b, level + 1)}", level, "boolean"
        if pick < 0.70:
            op, level = r.choice([("&&", LAND), ("||", LOR), ("&", AND), ("|", OR), ("^", XOR), ("==", EQUAL), ("!=", EQUAL)])
            a, b = (self.boolean(scope, depth - 1) for _ in range(2))
            return f"{self.wrap(a, level)} {op} {self.wrap(b, level + 1)}", level, "boolean"
        if pick < 0.78:
            return "!" + self.wrap(self.boolean(scope, depth - 1), UNARY), UNARY, "boolean"
        if pick < 0.84:
            return self.choice(scope, depth, self.boolean(scope, depth - 1), self.boolean(scope, depth - 1), "boolean")
        if pick < 0.90:
            return self.call(scope, depth, "boolean") or self.leaf(scope, "boolean")
        if pick < 0.94:
            test, inner = self.tested(scope, depth)
            use = self.boolean(inner, depth - 1)
            if self.chance(0.4):
                return f"!({test}) || {self.wrap(use, LAND)}", LOR, "boolean"
            return f"{test} && {self.wrap(use, OR)}", LAND, "boolean"
        if pick < 0.95:
            return self.change(scope, depth, "boolean") or self.leaf(scope, "boolean")
        if depth > 1 and self.chance(0.5):
            return self.switch_value(scope, depth, "boolean")
        return self.leaf(scope, "boolean")

    # Switches

    def tested(self, scope, depth):
        """A test with a variable: its text, and what can be used where it is true."""
        type, name = self.r.choice(TYPES), self.fresh("q")
        e = self.expr(scope, depth - 1, type if self.chance(0.7) else None)
        final = self.chance(0.2)
        test = f"(Object) {self.wrap(e, UNARY)} instanceof {'final ' if final else ''}{written(Boxed(type))} {name}"
        return test, {**scope, name: Var(name, Boxed(type), final)}

    def selector(self, scope, depth):
        """A selector that often hits one of its labels, and the labels."""
        type = self.r.choice(["int", "int", "char", "byte", "short"])
        low, high = RANGE[type]
        start = self.r.choice([0, 0, 1, -2, 97, low, high - 6, self.r.randint(low, high - 100)])
        start = max(low, min(start, high - 8))
        spread = self.r.choice([1, 1, 1, 3, 1000 if type != "byte" else 9])
        labels = [n for n in (start + i * spread for i in range(self.r.randint(1, 7))) if n <= high]
        self.r.shuffle(labels)
        e = self.expr(scope, depth - 1, self.r.choice(["int", "long", "char"]))
        if self.chance(0.8):
            e = f"({self.wrap(e, TIMES)} % {len(labels) + 1} * {spread} + {start})", PRIMARY, ANY
        return self.cast(e, type)[0], type, labels

    def label(self, n, type):
        if type == "char" and self.chance(0.7):
            return f"'{chr(n)}'" if 97 <= n < 123 else f"'\\u{n:04x}'" if n not in (10, 13, 39, 92) else f"{n}"
        return f"{n}" if n != -(2**31) or self.chance(0.5) else "0x80000000"

    def groups(self, labels, total):
        """The labels in groups of one to three, and None for `default`."""
        out = []
        while labels:
            n = self.r.choice([1, 1, 2, 3])
            out.append(labels[:n])
            labels = labels[n:]
        if total or self.chance(0.6):
            out.insert(self.r.randint(0, len(out)), None)
        return out

    def switch_value(self, scope, depth, type, mixed=False):
        selector, kind, labels = self.selector(scope, depth)
        arrow = self.chance(0.6)
        saved, self.jumps, self.can_return = (self.jumps, self.can_return), [], False
        out = []
        results = []
        kinds = self.r.sample(NUMERIC, 2) if mixed else [type]
        groups = self.groups(labels, True)
        for i, g in enumerate(groups):
            arm_type = kinds[i % len(kinds)]
            head = "default" if g is None else "case " + ", ".join(self.label(n, kind) for n in g)
            if arrow and self.chance(0.7):
                out.append(f"{head} -> {self.expr(scope, depth - 2, arm_type)[0]};")
                results.append(arm_type)
            else:
                inner = dict(scope)
                body = " ".join(self.block(inner, 1, self.r.randrange(3)))
                value = self.expr(inner, depth - 2, arm_type)[0]
                results.append(arm_type)
                last = f"yield {value};" if not value.startswith(("(", "+", "-", "~")) else f"yield ({value});"
                if self.chance(0.2):
                    last = f"if ({self.boolean(inner, 1)[0]}) {{ {last} }} {last}"
                if arrow:
                    out.append(f"{head} -> {{ {body} {last} }}")
                elif i + 1 < len(groups) and self.chance(0.2):
                    out.append(f"{head}: {{ {body} }}")
                else:
                    out.append(f"{head}: {{ {body} {last} }}")
        self.jumps, self.can_return = saved
        result = promote(*results) if mixed else Boxed(type)
        return f"(switch ({selector}) {{ {' '.join(out)} }})", PRIMARY, result

    def switch_statement(self, scope, depth):
        selector, kind, labels = self.selector(scope, depth)
        arrow = self.chance(0.5)
        self.jumps.append(("switch", None))
        lines = [f"switch ({selector}) {{"]
        for g in self.groups(labels, False):
            head = "default" if g is None else "case " + ", ".join(self.label(n, kind) for n in g)
            body = self.block(dict(scope), depth - 1, self.r.randrange(4))
            if arrow:
                simple = self.effect(scope, 2)
                lines.append(f"    {head} -> {simple}" if simple and self.chance(0.4) else f"    {head} -> {{")
                if lines[-1].endswith("{"):
                    lines += [*("        " + l for l in body), "    }"]
            else:
                end = [] if self.chance(0.3) else ["break;"]
                lines += [f"    {head}: {{", *("        " + l for l in body), "    }", *("        " + l for l in end)]
        self.jumps.pop()
        return lines + ["}"]

    # Statements: lists of lines

    def effect(self, scope, depth):
        """A statement that is one expression."""
        if self.chance(0.4):
            void = [m for m in self.methods if m.result == "void" or self.chance(0.2)]
            if void:
                return self.invoke(self.r.choice(void), scope, depth) + ";"
        e = self.change(scope, depth)
        return e and e[0] + ";"

    def string_switch(self, scope, depth):
        """A switch over a String that is sometimes null."""
        sel = f'({self.boolean(scope, 1)[0]} ? null : "" + ({self.expr(scope, 1)[0]}))'
        e1, e2, e3 = (self.number(scope, 1, "int")[0] for _ in range(3))
        k = self.r.randrange(3)
        if k == 0:
            return f'(switch ({sel}) {{ case null -> {e1}; case "0", "1" -> {e2}; default -> {e3}; }})'
        if k == 1:
            return f'(switch ({sel}) {{ case null: yield {e1}; case "0": case "1": yield {e2}; default: yield {e3}; }})'
        return f'(switch ({sel}) {{ case "0", "1" -> {e2}; case null, default -> {e1}; }})'

    def local_types(self, scope):
        """A local enum and record with a pattern match, declared where the block is."""
        e, rec, v = self.fresh("E"), self.fresh("R"), self.fresh("v")
        n1, n2 = self.r.randint(1, 9), self.r.randint(1, 9)
        a = self.fit(self.expr(scope, 1, "int"), "int")[0] if self.chance(0.4) else str(self.r.randint(-4, 9))
        s = self.r.choice(['"a"', '"bc"', '"xyz"'])
        return [
            f"enum {e} {{ X({n1}), Y({n2}); final int n; {e}(int n) {{ this.n = n; }} int twice() {{ return n * 2; }} }}",
            f"record {rec}(int a, String b) {{ {rec} {{ if (a < 0) a = -a; }} int sum() {{ return a + b.length(); }} }}",
            f"{rec} {v} = new {rec}({a}, {s});",
            f"System.out.println({e}.X + \":\" + {e}.Y.twice() + \" \" + {v} + \" \" + switch ({v}) {{ case {rec}(int a, String b) -> a + b.length(); }} + \" \" + switch ({e}.Y) {{ case X -> 1; case Y -> 2; }});",
        ]

    def show(self, scope, depth):
        if self.chance(0.12):
            return f"System.out.println({self.string_switch(scope, depth)});"
        out = self.r.choice(["System.out.println"] * 6 + ["System.out.print", "IO.println"])
        if self.chance(0.08):
            return f"{out}({self.r.choice(['"text"', '"a\\tb\\n"', '"é€😀"', '"\\u0041\\0"', '""', '"x" + 1 + 2L', '"" + (1 + 2) + \'c\' + 1.5f + true'])});"
        e = self.expr(scope, depth)
        if isinstance(e[2], Boxed) and "switch" in e[0] and self.chance(0.95):
            # With both an `int` and an `Integer` as results, no `println` is the best.
            return f"{out}(({e[2]}) {self.wrap(e, UNARY)});"
        return f"{out}({e[0]});"

    def jump(self):
        options = [f"break {label};" for _, label in self.jumps if label]
        options += [f"continue {label};" for kind, label in self.jumps if label and kind == "loop"]
        if any(kind != "block" for kind, _ in self.jumps):
            options += ["break;"] * 2
        if any(kind == "loop" for kind, _ in self.jumps):
            options += ["continue;"] * 2
        if self.can_return:
            options.append(self.can_return)
        return self.r.choice(options) if options else None

    def declare(self, scope, depth):
        type = self.type()
        hidden = [f.name for f in self.visible if scope.get(f.name) is None or scope[f.name].owner]
        name = self.r.choice(hidden) if hidden and self.chance(0.1) else self.fresh()
        final = self.chance(0.15)
        word = "final " if final else '@SuppressWarnings({"unused", "x"}) ' if self.chance(0.02) else ""
        # From here on, the name means the new variable, which has no value yet.
        scope[name] = Var(name, None, True)
        if self.chance(0.12) and type != "boolean":
            e = self.number(scope, depth, type)
            lines = [f"{word}var {name} = {e[0]};"]
            type = e[2]
        elif self.chance(0.1):
            a, b = (self.fit(self.expr(scope, depth - 1, type), type)[0] for _ in range(2))
            lines = [f"{word}{written(type)} {name};", f"if ({self.boolean(scope, depth - 1)[0]}) {name} = {a};", f"else {name} = {b};"]
        else:
            value = self.expr(scope, depth, "boolean") if type == "boolean" else self.fit(self.expr(scope, depth, self.r.choice([type, self.r.choice(NUMERIC)])), type)
            lines = [f"{word}{written(type)} {name} = {value[0]};"]
        scope[name] = Var(name, type, final)
        return lines

    def loop(self, scope, depth):
        r = self.r
        label = self.fresh("l") if self.chance(0.4) else None
        self.jumps.append(("loop", label))
        inner = dict(scope)
        start = f"{label}: " if label else ""
        fuel = r.choice(["Main.fuel-- > 0", "--Main.fuel >= 0"])
        kind = r.randrange(5)
        if kind <= 1:
            i, n = self.fresh("i"), r.randint(1, 8)
            type = r.choice(["int", "int", "int", "long", "byte", "char", "short", "double"])
            inner[i] = Var(i, type)
            step = r.choice([f"{i}++", f"++{i}", f"{i} += 2"])
            if self.chance(0.2):
                extra = self.change(inner, 1)
                step += f", {extra[0]}" if extra else ""
            head, tail = f"for ({type} {i} = 0; {i} < {n} && {fuel}; {step}) {{", "}"
        elif kind == 2:
            head, tail = f"while ({fuel} && {self.wrap(self.boolean(inner, 2), LAND)}) {{", "}"
        elif kind == 3:
            head, tail = "do {", f"}} while ({self.wrap(self.boolean(inner, 2), LAND + 1)} && {fuel});"
        else:
            head, tail = r.choice(["for (;;) {", "while (true) {", "for (; 1 < 2; ) {"]), "}"
        body = self.block(inner, depth - 1, r.randint(1, 4))
        if kind == 4:
            body.insert(0, f"if (Main.fuel-- <= 0 || {self.wrap(self.boolean(scope, 1), LOR)}) break;")
        self.jumps.pop()
        return [start + head, *("    " + l for l in body), tail]

    def branch(self, scope, depth):
        test = self.boolean(scope, 3)[0]
        body = self.block(dict(scope), depth - 1, self.r.randint(1, 3))
        jump = self.jump() if self.chance(0.4) else None
        if jump and self.chance(0.3):
            # The variable can be used in the rest of the block.
            test, inner = self.tested(scope, 3)
            lines = [f"if (!({test})) {{", *("    " + l for l in [*body, jump]), "}"]
            scope.update(inner)
            return lines
        lines = [f"if ({test}) {{", *("    " + l for l in body + ([jump] if jump else [])), "}"]
        if not jump and self.chance(0.5):
            if self.chance(0.4):
                more = self.branch(scope, depth - 1) if depth > 1 else ["{ }"]
                lines[-1] = "} else " + more[0]
                lines += more[1:]
            else:
                lines[-1] = "} else {"
                lines += [*("    " + l for l in self.block(dict(scope), depth - 1, self.r.randint(1, 3))), "}"]
        return lines

    def attempt(self, scope, depth):
        """A `try`, with everything that it catches from the lowest class to the highest."""
        r = self.r
        checked = self.chance(0.3)
        last = self.chance(0.5)
        all = ["Main.Oops", "ArithmeticException", "NullPointerException", "RuntimeException", *(["Main.Bad"] if checked else []), "Exception", "Throwable"]
        caught = sorted(r.sample(all, r.randrange(0 if last and not checked else 1, 4)), key=all.index)
        if checked and not {"Main.Bad", "Exception", "Throwable"} & set(caught):
            caught.append("Main.Bad")
        self.trying += 1
        # A variable that perhaps only one of the ways gives a value.
        late = None
        lines = []
        if self.chance(0.15):
            late = self.fresh()
            lines.append(f"{'final ' if self.chance(0.2) else ''}int {late};")
        inner = dict(scope)
        body = self.block(inner, depth - 1, r.randint(1, 3))
        if late:
            body.insert(r.randint(0, len(body)) if not depth else 0, f"{late} = {self.fit(self.expr(scope, 2, 'int'), 'int')[0]};")
        kind = "Bad" if checked else "Oops" if self.chance(0.4) else None
        if kind:
            body.append(f"if ({self.boolean(inner, 1)[0]}) throw new Main.{kind}({r.randrange(9)});")
        head = "try {"
        if self.chance(0.35):
            items = []
            for _ in range(r.randint(1, 3)):
                if self.chance(0.15):
                    held = self.fresh("r")
                    lines.append(f"{r.choice(['', 'final '])}Main.Held {held} = {r.choice(['null', f'new Main.Held({r.randrange(9)})'])};")
                    items.append(held)
                else:
                    items.append(f"Main.Held {self.fresh('r')} = " + r.choice(["new Main.Held({})", "new Main.Held({})", "Main.held({})"]).format(self.fit(self.expr(scope, 1, "int"), "int")[0]))
            head = f"try ({r.choice(['; ', ';' + chr(10) + '        ']).join(items)}) {{"
            if not checked and self.chance(0.2):
                caught, last = [], False
        lines += [*head.split(chr(10)), *("    " + l for l in body)]
        self.trying -= 1
        if len(caught) > 1 and caught[1] == "ArithmeticException" and self.chance(0.5):
            caught[:2] = [" | ".join(caught[:2])]
        for type in caught:
            name = self.fresh("x")
            body = [r.choice(["System.out.println({});", "System.out.println({}.getMessage());", "{}.printStackTrace();", "System.out.println({}.getSuppressed().length);"]).format(name)] if self.chance(0.7) else []
            body += self.block(dict(scope), depth - 1, r.randrange(3))
            if late and self.chance(0.7):
                body.append(f"{late} = {r.randrange(9)};")
            elif self.chance(0.2) and not checked:
                body.append(f"throw {name};")
            elif self.chance(0.2) and self.jump():
                body.append(self.jump())
            lines += [f"}} catch ({'final ' if self.chance(0.1) else ''}{type} {name}) {{", *("    " + l for l in body)]
        if last:
            body = self.block(dict(scope), depth - 1, r.randrange(1, 3))
            if self.chance(0.1) and self.jump():
                body.append(f"if ({self.boolean(scope, 1)[0]}) {self.jump()}")
            lines += ["} finally {", *("    " + l for l in body)]
        lines.append("}")
        if late:
            lines.append(f"System.out.println({late});")
        if self.chance(0.05):
            type = r.choice(["StackOverflowError", "Error", "Throwable"])
            lines.append(f"try {{ Main.endless({r.randrange(9)}); }} catch ({type} {self.fresh('x')}) {{ System.out.println(\"full\"); }}")
        return lines

    def block(self, scope, depth, count):
        lines = []
        for _ in range(count):
            pick = self.r.random()
            if pick < 0.25:
                lines += self.declare(scope, 3)
            elif pick < 0.45:
                lines.append(self.show(scope, 3))
            elif pick < 0.65 or depth <= 0:
                lines.append(self.effect(scope, 3) or ";")
            elif pick < 0.78:
                lines += self.branch(scope, depth)
            elif pick < 0.90:
                lines += self.loop(scope, depth)
            elif pick < 0.94:
                lines += self.attempt(scope, depth)
            elif pick < 0.96:
                lines += self.local_types(scope)
            elif pick < 0.985:
                lines += self.switch_statement(scope, depth)
            else:
                label = self.fresh("l")
                self.jumps.append(("block", label))
                body = self.block(dict(scope), depth - 1, 2)
                self.jumps.pop()
                lines += [f"{label}: {{", *("    " + l for l in body), f"    if ({self.boolean(scope, 1)[0]}) break {label};", "}"]
        return lines

    # Classes

    def text(self):
        self.visible = []
        self.jumps = []
        self.can_return = False
        members = {}
        # The fields of all classes first, so that every method can use them.
        for owner in self.classes:
            self.owner = owner
            members[owner] = lines = ["static int fuel = 400;", *THROWN] if owner == "Main" else []
            mine = {}
            for _ in range(self.r.randint(1, 5)):
                type = self.type()
                name = self.r.choice("abcdefgh")
                if name in mine:
                    continue
                final = self.chance(0.3)
                field = Var(name, type, final, owner)
                value = self.cast(self.literal(type), type)[0] if self.chance(0.5) else self.expr(mine, 2, type)[0]
                lines.append(f"static {'final ' if final else ''}{written(type)} {name}{f' = {value}' if final or self.chance(0.8) else ''};")
                mine[name] = field
                self.fields.append(field)
                if self.chance(0.15):
                    lines += ["static {", *("    " + l for l in self.block(dict(mine), 1, 2)), "}"]
            self.visible = [*self.visible, *mine.values()]
        for m in self.methods:
            self.owner = m.owner
            scope = {f.name: f for f in self.fields if f.owner == m.owner}
            params = []
            for type in m.params:
                name = self.fresh("p")
                scope[name] = Var(name, type)
                params.append(f"{written(type)} {name}")
            give = "return;" if m.result == "void" else f"return {self.leaf(scope, m.result)[0]};"
            self.can_return = give
            body = self.block(scope, 2, self.r.randint(1, 5))
            last = [] if m.result == "void" else [f"return {self.fit(self.expr(scope, 3, m.result), m.result)[0]};"]
            members[m.owner] += [f"static {written(m.result)} {m.name}({', '.join(params)}) {{", f"    if (Main.fuel-- <= 0) {give}", *("    " + l for l in body + last), "}"]
        self.owner = "Main"
        scope = {f.name: f for f in self.fields if f.owner == "Main"}
        self.can_return = "return;"
        body = self.block(scope, 3, self.r.randint(4, 9))
        body += [f"System.out.println({f.owner}.{f.name});" for f in self.fields]
        members["Main"] += ["public static void main(String[] args) {", *("    " + l for l in body), "}"]
        order = self.classes[:]
        self.r.shuffle(order)
        text = "\n".join("\n".join([f"class {c} {{", *("    " + l for l in members[c]), "}"]) for c in order) + "\n"
        out, quote, esc = [], None, False
        for ch in text:
            if quote:
                out.append(ch)
                if esc:
                    esc = False
                elif ch == "\\":
                    esc = True
                elif ch == quote:
                    quote = None
            elif ch in "\"'":
                quote = ch
                out.append(ch)
            elif ch == " " and self.chance(0.025):
                out.append("\n")
            else:
                out.append(ch)
        return "".join(out)


def start():
    node = subprocess.check_output(["mise", "where", "-C", str(ROOT), "node@22"], text=True).strip() + "/bin/node"
    return subprocess.Popen([node, "--liftoff-only", str(ROOT / "tools/fuzz/programs.mjs")], stdin=subprocess.PIPE, stdout=subprocess.PIPE)


def batch(seed):
    """Run some programs both ways. Returns the counts and the differences."""
    made = {f"p{seed}_{i}": Program(f"{seed}/{i}") for i in range(BATCH)}
    texts = {name: program.text().encode() for name, program in made.items()}
    ours = start()
    java = oracle.ask([oracle.request(name, {"Main.java": text}, main="Main") for name, text in texts.items()], *OPTIONS)
    results = []
    rest = {n: t.decode() for n, t in texts.items()}
    while rest:
        try:
            out, _ = ours.communicate(json.dumps(rest).encode(), timeout=60)
        except subprocess.TimeoutExpired:
            ours.kill()
            out, _ = ours.communicate()
        results += [json.loads(line) for line in out.splitlines() if line.endswith(b"}")]
        # The first program without an answer took too long or ended the process; the others get a new one.
        names = [n for n in rest if all(r["name"] != n for r in results)]
        rest = {n: rest[n] for n in names[1:]}
        if rest:
            ours = start()
    counts = dict(programs=len(texts), rejected=0, unsupported=0, exceptions=0, lines=0)
    different = []
    for name, text in texts.items():
        kind, status, want, err, diagnostics = java[name]
        got = next((r for r in results if r["name"] == name), {"crash": "no answer, perhaps an endless loop"})
        if got.get("crash", "").startswith("the compiler"):
            problem = got["crash"]
        elif "unsupported" in got:
            counts["unsupported"] += 1
            if got["unsupported"].split(": ")[1] in made[name].expected or made[name].mistaken:
                continue
            problem = f"not supported yet: {got['unsupported']}"
        elif kind == "rejected":
            counts["rejected"] += 1
            first = oracle_error(diagnostics)
            if not first:
                # It stopped with an exception of its own. It does that for a type variable below Integer.
                counts["javac crash"] = counts.get("javac crash", 0) + 1
                continue
            if first and first.endswith("limit.code"):
                # Java's class files have a limit for the size of a method, and WebAssembly has another one.
                counts["too large"] = counts.get("too large", 0) + 1
                continue
            if first and first.endswith("cant.apply.symbols") and got.get("error") == first[:-1]:
                # The JDK has another method with that name which the library does not have yet.
                counts["missing overload"] = counts.get("missing overload", 0) + 1
                continue
            if got.get("error") not in (None, first) and b"static <" in text and f":{got['error']}:".encode() in diagnostics:
                # The order of the errors in a call with calls inside it depends on how javac infers; see docs/status.md.
                counts["another order"] = counts.get("another order", 0) + 1
                continue
            if first and first.endswith("call.to.super.not.allowed.in.enum.ctor") and got.get("error") and f":{got['error']}\t".encode() in diagnostics:
                # javac checked the enum a second time and found the call that it added itself; see docs/status.md.
                counts["second look"] = counts.get("second look", 0) + 1
                continue
            problem = None if got.get("error") == first else f"javac says {first}, ours {got.get('error') or 'ok'}"
        elif kind == "output" or len(want) == 4 << 20:
            counts["too much output"] = counts.get("too much output", 0) + 1
            continue
        elif kind == "timeout":
            # A program that is too slow for the JDK, for example with a mistake in the condition of a loop.
            counts["too slow"] = counts.get("too slow", 0) + 1
            continue
        elif kind != "ran":
            problem = f"the JDK server says {kind}"
        elif b"VerifyError" in err[:200] or b"ClassFormatError" in err[:200]:
            # Rarely javac writes bytecode its own JVM refuses; there is nothing to compare.
            counts["jdk verify error"] = counts.get("jdk verify error", 0) + 1
            continue
        elif b"java.lang.AbstractMethodError" in err:
            # The JVM does not find a default method if a superclass has a private method like it.
            counts["abstract method error"] = counts.get("abstract method error", 0) + 1
            continue
        elif b"OutOfMemoryError: Java heap space" in err or "OutOfMemoryError: Java heap space" in got.get("err", ""):
            # How much fits depends on the engine and the machine.
            counts["too much memory"] = counts.get("too much memory", 0) + 1
            continue
        else:
            counts["exceptions"] += status != 0
            counts["lines"] += want.count(b"\n")
            mine = {"status": status, "out": want.decode("utf-8", "replace"), "err": same_trace(err.decode("utf-8", "replace"))}
            if "err" in got:
                got["err"] = same_trace(got["err"])
            problem = next((f"{k}: java {show(v, got.get(k))}" for k, v in mine.items() if got.get(k) != v), None)
            if got.get("error", "").endswith("local.cant.be.inst.static"):
                # javac writes a class here that the JVM refuses, or that reads 0 for a variable; see docs/status.md.
                counts["broken by javac"] = counts.get("broken by javac", 0) + 1
                continue
            if problem and len(got) == 2:
                problem = f"javac accepts it, ours: {got}"
        if problem:
            different.append((name, text, problem))
    return counts, different


def same_trace(text):
    """Without the lines inside the JDK, which `tools/compare/failures` compares, and those of the JDK server."""
    text = re.sub(r"loader qahwa\.oracle\.\S+ @\w+", "loader 'app'", text)
    # How deep the stack is depends on the machine.
    if "java.lang.StackOverflowError" in text:
        return "".join(l for l in text.splitlines(True) if l[0] != "\t")
    # The JDK shows 1,024 lines, and some of them can be its own.
    return "".join([l for l in text.splitlines(True) if not l.startswith(("\tat java.base/", "\tat qahwa.oracle."))][:1000])


def oracle_error(diagnostics):
    m = re.search(rb"^(?:.+?:(\d+:\d+)|-): (compiler\.err\.[\w.-]+)", diagnostics, re.M)
    return f"{(m[1] or b'-').decode()}: {m[2].decode()}" if m else None


def show(want, got):
    if not isinstance(want, str) or not isinstance(got, str):
        return f"{want!r}, ours {got!r}"
    a, b = want.split("\n") + [""], got.split("\n") + [""]
    i = next(i for i, (x, y) in enumerate(zip(a, b)) if x != y)
    return f"{a[i]!r}, ours {b[i]!r} in line {i + 1}"


def main():
    seconds = float(sys.argv[1]) if len(sys.argv) > 1 else 30
    seed = int(sys.argv[2]) if len(sys.argv) > 2 else random.randrange(10**6)
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    os.environ["PATH"] = f"{java}/bin{os.pathsep}{os.environ['PATH']}"
    oracle.TIMEOUT = 120
    if not oracle.CLASSES.exists():
        oracle.build()
    KEEP.mkdir(parents=True, exist_ok=True)
    end = time.time() + seconds
    total, kinds, number = {}, {}, 0
    workers = max(1, (os.cpu_count() or 2) // 3)

    def work(k):
        done = []
        n = 0
        while time.time() < end:
            done.append(batch(f"{seed}_{k}_{n}"))
            n += 1
        return done

    with ThreadPoolExecutor(workers) as pool:
        for done in pool.map(work, range(workers)):
            for counts, different in done:
                for k, v in counts.items():
                    total[k] = total.get(k, 0) + v
                for name, text, problem in different:
                    number += 1
                    (KEEP / f"{name}.java").write_bytes(text)
                    kinds.setdefault(problem.split(":")[0], []).append((len(text), name, problem))
    for kind, found in kinds.items():
        print(f"{len(found)} x {kind}")
        for _, name, problem in sorted(found)[:4]:
            print(f"    target/programs/{name}.java: {problem[:300]}")
    print(f"seed {seed}: " + ", ".join(f"{v} {k}" for k, v in total.items()) + f", {number} different")
    return number > 0


if __name__ == "__main__":
    sys.exit(main())
