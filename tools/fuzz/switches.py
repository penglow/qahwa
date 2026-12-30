#!/usr/bin/env python3
"""Write programs with random `switch` and `instanceof`, and compare what they do, or their first error, with the JDK.

    tools/fuzz/switches.py [seconds] [seed] [counts]

It works like programs.py. patterns.py looks at whole programs with a fixed set of switches; here the switches
themselves are random: what they look at, the form, the order of the cases, nested patterns, guards, `null` and
`default` anywhere. Guards write down when they run. More than half of the programs have a mistake. With `counts`
accessors write down when they run, too; about one program in 300 then shows the known problem in docs/status.md.
"""
import random, re, sys
import programs

HEAD = """import java.util.*;
class Main {
    static StringBuilder log = new StringBuilder();
    static boolean g(boolean b) { log.append(b ? '+' : '-'); return b; }
    sealed interface S permits P, Q, E, F { }
    record P(int a, Object b) implements S { public int a() { log.append('a'); return a; } public Object b() { log.append('b'); return b; } }
    record Q(S x, S y) implements S { public S x() { log.append('x'); return x; } public S y() { log.append('y'); return y; } }
    record G<T>(T t, long n, int[] all) { public T t() { log.append('t'); return t; } public long n() { log.append('n'); if (n == 13) throw new IllegalStateException("n"); return n; } }
    enum E implements S { A, B { public String toString() { return "bee"; } }, C }
    static final class F implements S { public String toString() { return "F"; } }
    static String show(Object o) { return o instanceof int[] i ? "ints" + i.length : String.valueOf(o).replaceAll("@[0-9a-f]+", "@"); }
"""
PARTS = {"P": ["int", "Object"], "Q": ["S", "S"], "G<String>": ["String", "long", "int[]"], "G<Object>": ["Object", "long", "int[]"], "G<?>": ["Object", "long", "int[]"]}
BELOW = {
    "Object": ["P", "Q", "S", "E", "F", "String", "Integer", "G<?>", "CharSequence", "int[]", "Long"],
    "S": ["P", "Q", "E", "F"],
    "CharSequence": ["String"],
}
NUMBER = ["int", "long"]
VALUES = {
    "int": ["0", "1", "2", "7", "-1"],
    "long": ["0L", "5L", "13L", "-2L"],
    "String": ['""', '"a"', '"b"', '"abc"', "null"],
    "CharSequence": ['"a"', '"abc"', "null"],
    "Integer": ["0", "1", "2", "300", "null"],
    "E": ["E.A", "E.B", "E.C", "null"],
    "F": ["new F()"],
    "int[]": ["new int[0]", "new int[] { 4, 5 }", "null"],
    "Long": ["5L"],
    "char": ["'a'", "'b'", "'z'"],
}
CONSTANTS = {"int": ["0", "1", "2", "7", "3 - 4"], "char": ["'a'", "'b'", "98", "'c'"], "String": ['""', '"a"', '"b"', '"a" + "bc"'], "Integer": ["0", "1", "2", "300"], "E": ["A", "B", "C", "E.B"]}


COUNTS = sys.argv[3:] == ["counts"]


class Program:
    expected, mistaken = (), False

    def __init__(self, seed):
        self.r = random.Random(seed)
        self.names = 0
        self.wild = self.r.random() < 0.3

    def chance(self, p):
        return self.r.random() < p

    def value(self, t, deep=0):
        r = self.r
        if t in VALUES:
            return r.choice(VALUES[t])
        if t == "Object":
            t = r.choice(["P", "Q", "E", "F", "String", "Integer", "G<Object>", "int[]", "Long", "P"])
        elif t == "S":
            t = r.choice(["P", "Q", "E", "F"])
        if t in VALUES:
            return r.choice(VALUES[t])
        if deep > 2 or self.chance(0.08):
            return "null"
        args = ", ".join(self.value(p, deep + 1) for p in PARTS[t])
        return f"new {'G<>' if t[0] == 'G' else t}({args})"

    def name(self):
        self.names += 1
        return f"v{self.names}"

    def pattern(self, t, deep, bound, top=False):
        """A pattern for a value of the type `t`; notes its variables."""
        r = self.r
        if t in NUMBER:
            if self.chance(0.15):
                return "_"
            n = self.name()
            bound.append((n, t))
            return f"{r.choice([t, t, 'var'])} {n}"
        kind = t
        if t in BELOW and (top or self.chance(0.6)):
            kind = r.choice(BELOW[t]) if not self.chance(0.12) else t
        if kind == "G<?>" and t == "Object":
            record = "G"
        else:
            record = kind.split("<")[0]
        if kind in PARTS and deep < 3 and self.chance(0.65):
            return f"{record}({', '.join(self.pattern(p, deep + 1, bound) for p in PARTS[kind])})"
        if not top and self.chance(0.12):
            return "_"
        if self.chance(0.1):
            return f"{kind} _"
        n = self.name()
        bound.append((n, kind))
        return f"{'var' if not top and kind == t and self.chance(0.4) else kind} {n}"

    def guard(self, bound):
        r = self.r
        choices = [str(self.chance(0.5)).lower()]
        for n, t in bound:
            if t in NUMBER:
                choices += [f"{n} > {r.choice([0, 1, 4])}"] * 2
            elif t in ("String", "CharSequence"):
                choices += [f"{n} != null && {n}.length() > {r.choice([0, 1])}"] * 2
            elif t == "Integer":
                choices += [f"{n} != null && {n} < 2"] * 2
            elif t == "S":
                choices += [f"{n} instanceof P(var {self.name()}, _)", f"{n} == null"]
            else:
                choices += [f"{n} != null"]
        text = f"g({r.choice(choices)})"
        return text if not self.chance(0.1) else f"{text} {r.choice(['&&', '||'])} g({r.choice(choices)})"

    def result(self, bound, k):
        return " + ".join([f'"{k}"', *(f'"," + show({n})' for n, _ in bound)])

    def cases(self, t):
        """(labels, variables, guarded) of each case, and whether one takes the rest."""
        r = self.r
        out, used = [], set()
        for _ in range(r.randint(0, 5)):
            if t in CONSTANTS and (t in ("int", "char") or self.chance(0.65)):
                picked = [c for c in r.sample(CONSTANTS[t], r.randint(1, 2)) if self.wild or c not in used and c[-1:] + "x" not in used]
                used |= set(picked)
                if t == "E" and "E.B" in picked:
                    used.add("B")
                if t == "E" and "B" in picked:
                    used.add("E.B")
                if t == "char" and ("'b'" in picked or "98" in picked):
                    used |= {"'b'", "98"}
                if "'b'" in picked and "98" in picked or "B" in picked and "E.B" in picked:
                    picked = picked[:1]
                if picked:
                    out.append((", ".join(picked), [], False))
            elif t not in ("int", "char"):
                bound = []
                p = self.pattern(t, 0, bound, True)
                guarded = self.chance(0.55) or t not in BELOW and t not in PARTS
                kind = p.split("(")[0].split(" ")[0]
                if not self.wild and (kind, "(" in p) in used and not guarded:
                    guarded = True
                if not guarded:
                    used |= {(kind, True), (kind, False)}
                out.append((p + (f" when {self.guard(bound)}" if guarded else ""), bound, guarded))
        rest = self.chance(0.93)
        if t not in ("int", "char") and self.chance(0.45):
            if rest and self.chance(0.3):
                out.append(("null, default", [], False))
                rest = False
            else:
                out.insert(r.randint(0, len(out)), ("null", [], False))
        if rest:
            whole = self.chance(0.2) and t in ("Object", "S", "CharSequence", "P", "Q", "G<String>", "G<Object>")
            if whole:
                bound = [(self.name(), t)]
                out.append((f"{t} {bound[0][0]}", bound, False))
            else:
                out.insert(r.randint(0, len(out)) if self.chance(0.35) else len(out), ("default", [], False))
        return out

    def label(self, l):
        return l if l == "default" else f"case {l}"

    def switch(self, t, k):
        r = self.r
        cases = self.cases(t)
        form = r.randrange(4)
        lines = []
        if form < 2:
            for i, (l, bound, _) in enumerate(cases):
                value = self.result(bound, i)
                if form == 0:
                    body = r.choice([f"{value};", f"{value};", f"{{ log.append('{i}'); yield {value}; }}", "throw new RuntimeException();" if self.chance(0.2) else f"{value};"])
                    lines.append(f"{self.label(l)} -> {body}")
                else:
                    falls = not bound and self.chance(0.25) and i + 1 < len(cases) and not cases[i + 1][1]
                    lines.append(f"{self.label(l)}: {f'log.append({i});' if falls else f'yield {value};'}")
            return [f"static String f{k}({t} o) {{", "    return switch (o) {", *("        " + l for l in lines), "    };", "}"]
        for i, (l, bound, _) in enumerate(cases):
            value = f"out += {self.result(bound, i)};"
            if form == 2:
                lines.append(f"{self.label(l)} -> " + r.choice([value, f"{{ {value} }}", f"{{ if (out.length() > 3) break; {value} }}", f"{{ {value} continue; }}", f"{{ return {self.result(bound, i)}; }}"]))
            else:
                falls = i + 1 < len(cases) and not cases[i + 1][1] and self.chance(0.4)
                lines.append(f"{self.label(l)}: {value}{'' if falls else r.choice([' break;', ' break;', ' continue;', ' return out;'])}")
        return [f"static String f{k}({t} o) {{", '    String out = "";', "    for (int i = 0; i < 2; i++) {", "        switch (o) {", *("            " + l for l in lines), "        }", '        out += ";";', "    }", "    return out;", "}"]

    def test(self, t, k):
        """A method with `instanceof` in a condition."""
        r = self.r
        one, two = [], []
        a, b = self.pattern(t, 0, one, True), self.pattern(t, 0, two, True)
        if self.chance(0.3):
            body = [f"if (!(o instanceof {a})) return \"no\";", f"return {self.result(one, 'yes')};"]
        elif self.chance(0.5):
            body = [f"if (o instanceof {a} && {self.guard(one)}) return {self.result(one, 1)};", f"else if (o instanceof {b}) return {self.result(two, 2)};", 'return "none";']
        else:
            body = [f"return o instanceof {a} && {self.guard(one)} ? {self.result(one, 1)} : !(o instanceof {b}) || {self.guard([])} ? \"x\" : {self.result(two, 2)};"]
        return [f"static String f{k}({t} o) {{", *("    " + l for l in body), "}"]

    def text(self):
        r = self.r
        lines, calls = [], []
        for k in range(1 if self.wild else r.randint(2, 4)):
            if self.chance(0.75):
                t = r.choice(["Object", "Object", "Object", "S", "S", "CharSequence", "P", "Q", "G<String>", "G<Object>", "E", "String", "Integer", "int", "char"])
                lines += self.switch(t, k)
            else:
                t = r.choice(["Object", "Object", "S", "P", "Q", "G<Object>", "CharSequence"])
                lines += self.test(t, k)
            values = [self.value(t) for _ in range(7)] + ([] if t in ("int", "char") else ["null"])
            for v in values:
                calls.append(f'try {{ System.out.println("{k} " + f{k}({v})); }} catch (RuntimeException e) {{ System.out.println(e); }}')
                calls.append("System.out.println(log); log.setLength(0);")
        head = re.sub(r"log\.append\('[a-z]'\); ", "", HEAD) if not COUNTS else HEAD
        return head + "\n".join("    " + l for l in [*lines, "public static void main(String[] args) {", *("    " + c for c in calls), "}"]) + "\n}\n"


if __name__ == "__main__":
    programs.Program = Program
    sys.exit(programs.main())
