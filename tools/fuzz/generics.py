#!/usr/bin/env python3
"""Write random programs with generic classes that run, and compare what they do with the JDK.

    tools/fuzz/generics.py [seconds] [seed]

It works like programs.py. The class families have type parameters with bounds, methods replaced with other
erased types (bridges), raw types, wildcards and generic arrays. Some casts are wrong on purpose: they pass
unchecked, and the program fails later, at the place where the JDK notices it, or never. Calls of generic
methods and `new C<>(...)` mostly leave the type arguments out. Lists of the library, and an `Iterable` of our own,
are values like the others.
"""
import random, re, sys
import programs

BASIC = ["int", "int", "long", "char", "boolean", "double"]
BOXES = {"Integer": "int", "Long": "long", "Character": "char", "Boolean": "boolean", "Double": "double"}
# Types of the library with one parameter, and what each extends. `Some` is written into the program.
LISTS = {"ArrayList": "List", "LinkedList": "List", "List": "Collection", "Collection": "Iterable", "Iterable": None, "Some": "Iterable"}
SOME = """class Some<S> implements Iterable<S> {
    final S[] a;
    @SafeVarargs Some(S... a) { this.a = a; }
    public Iterator<S> iterator() {
        return new Iterator<>() {
            int i;
            public boolean hasNext() { return i < a.length; }
            public S next() { return a[i++]; }
        };
    }
}"""
TEXTS = ["", "a", "b", "abc", "Qahwa", "x y"]


# A type is the name of a basic type, ("C", name, arguments or None if raw), ("V", name), ("A", element),
# or as an argument ("W", "" or "extends" or "super", bound). Names of variables start with their class.
def of(name, *args):
    return "C", name, args


OBJECT, STRING = of("Object"), of("String")


def written(t):
    if isinstance(t, str):
        return t
    if t[0] == "V":
        return t[1].split(".")[1]
    if t[0] == "A":
        return written(t[1]) + "[]"
    if t[0] == "W":
        return f"? {t[1]} {written(t[2])}" if t[1] else "?"
    return t[1] + (f"<{', '.join(map(written, t[2]))}>" if t[2] else "")


def fill(t, m):
    """The type with its variables replaced."""
    if isinstance(t, str):
        return t
    if t[0] == "V":
        return m.get(t[1], t)
    if t[0] == "A":
        return "A", fill(t[1], m)
    if t[0] == "W":
        return ("W", t[1], fill(t[2], m)) if t[1] else t
    return ("C", t[1], tuple(fill(a, m) for a in t[2])) if t[2] else t


def names(t):
    """The variables in a type."""
    if isinstance(t, str):
        return set()
    if t[0] == "V":
        return {t[1]}
    if t[0] == "C":
        return set().union(*map(names, t[2] or ()))
    return names(t[-1]) if t[-1] else set()


def match(t, want, m):
    """Finds what the variables of `t` must be to make it `want`."""
    if not isinstance(t, str) and t[0] == "V":
        if isinstance(want, str) or want[0] == "W" or m.get(t[1], want) != want:
            return False
        m[t[1]] = want
        return True
    if isinstance(t, str) or isinstance(want, str) or t[0] != want[0]:
        return t == want
    if t[0] == "A":
        return match(t[1], want[1], m)
    if t[0] == "W":
        return t[1] == want[1] and (not t[1] or match(t[2], want[2], m))
    return t[1] == want[1] and len(t[2] or ()) == len(want[2] or ()) and all(match(a, b, m) for a, b in zip(t[2] or (), want[2] or ()))


class Class:
    def __init__(self, name, face):
        self.name, self.face, self.abstract = name, face, False
        self.vars, self.bounds = [], {}  # names, and for each a list of types
        self.sup, self.faces, self.fields, self.methods, self.inner = None, [], [], [], False

    def me(self):
        return "C", self.name, tuple(("V", v) for v in self.vars)

    def supers(self):
        return ([self.sup] if self.sup else []) + self.faces


class Method:
    def __init__(self, name, params, result, abstract=False):
        self.name, self.params, self.result, self.abstract = name, params, result, abstract


class Program:
    expected = ("a value of several types",)
    mistaken = False

    def __init__(self, seed):
        self.r = random.Random(seed)
        self.count, self.told = 0, True
        # Without type arguments, `T extends Object & I` lets a wrong object pass as an `I`, which we stop earlier.
        self.infers = self.chance(0.8)

    def chance(self, p):
        return self.r.random() < p

    def fresh(self, letter="v"):
        self.count += 1
        return f"{letter}{self.count}"

    # ---- types ----

    def above(self, t):
        """All types above a class type, itself first, in terms of its arguments."""
        c = self.known.get(t[1])
        out = [t]
        if c:
            raw = c.vars and not t[2]
            m = dict(zip(c.vars, t[2] or ()))
            for s in c.supers():
                s = ("C", s[1], None if self.known.get(s[1]) and self.known[s[1]].vars else ()) if raw else fill(s, m)
                out += [x for x in self.above(s) if x not in out]
        elif LISTS.get(t[1]):
            out += [x for x in self.above(("C", LISTS[t[1]], t[2])) if x != OBJECT]
        elif t[1] in BOXES or t[1] == "String":
            out.append(of("Comparable", t))
        return out + ([OBJECT] if t != OBJECT and OBJECT not in out else [])

    def erased(self, t):
        if isinstance(t, str):
            return t
        if t[0] == "A":
            return "A", self.erased(t[1])
        if t[0] == "V":
            return self.erased(self.upper(t)[0])
        return "C", t[1], None if t[2] else t[2]

    def upper(self, v):
        return self.known[v[1].split(".")[0]].bounds[v[1]] or [OBJECT]

    def below(self, a, b):
        """Can a value of type `a` go where `b` is wanted, without a warning?"""
        if a == b:
            return True
        if isinstance(a, str) or isinstance(b, str):
            return False
        if b == OBJECT:
            return True
        if a[0] == "A" or b[0] == "A":
            return a[0] == b[0] and self.below(a[1], b[1])
        if a[0] == "V":
            return any(self.below(u, b) for u in self.upper(a))
        if b[0] == "V":
            return False
        for s in self.above(a):
            if s[1] == b[1]:
                return not b[2] or bool(s[2]) and all(self.contains(y, x) for x, y in zip(s[2], b[2]))
        return False

    def contains(self, y, x):
        if x == y or y[0] == "W" and not y[1]:
            return True
        if y[0] != "W":
            return False
        if x[0] == "W":
            return x[1] == y[1] and self.below(*((x[2], y[2]) if x[1] == "extends" else (y[2], x[2])))
        return self.below(x, y[2]) if y[1] == "extends" else self.below(y[2], x)

    def argument(self, bounds, m, depth, wild=False):
        """A type for a parameter with these bounds, or None."""
        r = self.r
        for _ in range(8):
            if bounds and bounds[-1][1] == "Comparable" and self.chance(0.7):
                t = of(r.choice(["Integer", "String", "Long", "Character"]))
            else:
                t = self.reference(depth + 1)
            if all(self.below(t, fill(b, {**m, None: t})) for b in bounds):
                break
        else:
            return None
        if wild and self.chance(0.25):
            # Only what surely fits: a wildcard below a type that fits, or any.
            kind = r.choice(["", "extends", "super"])
            return ("W", kind, t if kind else None)
        return t

    def filled(self, c, depth=0, wild=False, m=None):
        """A class with random arguments, where `m` does not say them already."""
        m = dict(m or {})
        for v in c.vars:
            bounds = c.bounds[v]
            if v not in m:
                a = self.argument([fill(b, {v: ("V", None)}) for b in bounds], {**m}, depth, wild)
                if a is None:
                    return None
                m[v] = a
            elif m[v][0] != "W" and not all(self.below(m[v], fill(b, m)) for b in bounds):
                return None
        return "C", c.name, tuple(m[v] for v in c.vars)

    def reference(self, depth=0):
        r = self.r
        pick = r.random()
        mine = [("V", v) for v in self.here.vars] if self.here else []
        if mine and pick < 0.3:
            return r.choice(mine)
        if pick < 0.5 or depth > 2:
            return of(r.choice(["String", "Integer", "String", *BOXES]))
        if pick < 0.56:
            return OBJECT
        if pick < 0.6:
            return "A", self.reference(depth + 1)
        if pick < 0.68:
            return self.list_type(r.choice(list(LISTS)), depth)
        c = r.choice(list(self.known.values()))
        if c.vars and depth < 2 and self.chance(0.06):
            return "C", c.name, None
        return self.filled(c, depth, wild=depth < 2) or STRING

    def list_type(self, name, depth):
        if depth < 2 and self.chance(0.05):
            return "C", name, None
        t = self.reference(depth + 1)
        if depth < 2 and self.chance(0.2):
            kind = self.r.choice(["", "extends", "super"])
            t = "W", kind, t if kind else None
        return of(name, t)

    def type(self):
        return self.r.choice(BASIC) if self.chance(0.25) else self.reference()

    # ---- the classes ----

    def shape(self):
        r = self.r
        self.known, self.here = {}, None
        for i in range(r.randint(1, 3)):
            self.family(Class(f"I{i}", True))
        for i in range(r.randint(2, 5)):
            c = Class(f"C{i}", False)
            c.abstract = self.chance(0.15)
            self.family(c)
        for c in [c for c in self.known.values() if c.face or c.abstract]:
            if not any(not d.face and not d.abstract and self.instance_of(d, c) for d in self.known.values()):
                d = Class(f"C{len(self.known)}", False)
                self.family(d, c)
        for c in self.known.values():
            c.inner = self.chance(0.2)

    def instance_of(self, d, c):
        return any(s[1] == c.name for s in self.above(d.me()))

    def family(self, c, must=None):
        r = self.r
        for v in r.sample("TUE", r.choice([0, 1, 1, 1, 2])):
            c.vars.append(f"{c.name}.{v}")
            c.bounds[c.vars[-1]] = []
        old = list(self.known.values())
        self.known[c.name] = c
        self.here = c
        for v in c.vars:
            pick = r.random()
            if pick < 0.15:
                c.bounds[v] = [of("Comparable", ("V", v))]
            elif pick < 0.25:
                c.bounds[v] = [of(r.choice(["Integer", "String", "Number", "CharSequence"]))]
            elif pick < 0.4 and old:
                self.here = None
                b = self.filled(r.choice(old))
                self.here = c
                if b:
                    c.bounds[v] = [OBJECT, b] if not self.infers and self.chance(0.6) and self.known[b[1]].face else [b]
        del self.known[c.name]
        faces, classes = [k for k in old if k.face], [k for k in old if not k.face]
        chosen = [must] if must else []
        if not c.face and classes and not (must and not must.face) and self.chance(0.6):
            chosen.append(r.choice(classes))
        chosen += [f for f in r.sample(faces, min(len(faces), r.choice([0, 1, 1, 2]))) if f not in chosen]
        seen = {}
        self.known[c.name] = c
        for k in chosen:
            s = ("C", k.name, None) if k.vars and self.chance(0.05) else self.supertype(k)
            above = self.above(s) if s else []
            # No type comes twice with different arguments.
            if not s or any(seen.get(x[1], x) != x for x in above):
                if k is must:
                    s = ("C", k.name, None if k.vars else ())
                else:
                    continue
            seen.update({x[1]: x for x in self.above(s)})
            if k.face:
                c.faces.append(s)
            else:
                c.sup = s
        self.members(c)
        self.here = None

    def supertype(self, k):
        """The class with arguments that are no wildcards."""
        m = {}
        for v in k.vars:
            a = self.argument([fill(b, {v: ("V", None)}) for b in k.bounds[v]], m, 1)
            if a is None or a[0] == "W":
                return None
            m[v] = a
        return "C", k.name, tuple(m[v] for v in k.vars)

    def inherited(self, c):
        """The methods above, by name: a list of (method, its parameters here, its result here)."""
        out = {}
        for s in c.supers():
            for t in self.above(s):
                k = self.known.get(t[1])
                for m in k.methods if k else []:
                    out.setdefault(m.name, []).append((k, m, *self.seen(k, m.params + (m.result,), t)))
        return out

    def seen(self, k, types, t):
        """Types of members of `k` as they are in a value of type `t`."""
        if k.vars and not t[2]:
            return tuple(self.erased(x) for x in types[:-1]), self.erased(types[-1])
        m = dict(zip(k.vars, t[2] or ()))
        return tuple(fill(x, m) for x in types[:-1]), fill(types[-1], m)

    def members(self, c):
        r = self.r
        if not c.face:
            for name in r.sample("abcd", r.randint(0, 3)):
                t = self.reference(1) if self.chance(0.8) else self.type()
                c.fields.append((name + c.name[1:], t))
            for v in c.vars:
                if self.chance(0.7):
                    c.fields.append((v.split(".")[1].lower() + c.name[1:], ("V", v)))
                if self.chance(0.25):
                    c.fields.append((v.split(".")[1].lower() + "s" + c.name[1:], ("A", ("V", v))))
        for name, found in self.inherited(c).items():
            left = found[0]
            needed = any(m.abstract for _, m, _, _ in found) or len(c.supers()) > 1 and len(found) > 1
            if not (needed and not (c.face or c.abstract) or needed and len(found) > 1 or self.chance(0.4)):
                continue
            params, result = left[2], left[3]
            if self.chance(0.08):
                # A method with the erased types replaces it too.
                params, result = tuple(map(self.erased, params)), self.erased(result)
            elif result[0] in "CV" and self.chance(0.3):
                better = [k.me() if not k.vars else self.filled(k) for k in self.known.values() if k is not c]
                better = [b for b in better if b and all(self.below(b, f[3]) for f in found)]
                result = r.choice(better) if better else result
            c.methods.append(Method(name, params, result, (c.face or c.abstract) and self.chance(0.2)))
        for _ in range(r.randint(0, 3)):
            abstract = (c.face or c.abstract) and self.chance(0.5)
            c.methods.append(Method(self.fresh("m"), tuple(self.type() for _ in range(r.randrange(3))), r.choice([self.type(), self.type(), self.type(), "void"]), abstract))

    # ---- expressions ----

    def exact(self, scope, want, depth):
        """An expression in a place that does not say which type it needs, so it has to say its own."""
        return self.expr(scope, want, depth, False)

    def expr(self, scope, want, depth, told=True):
        old, self.told = self.told, self.told if told is None else told
        text = self.expression(scope, want, depth)
        self.told = old
        return text

    def expression(self, scope, want, depth):
        r = self.r
        found = [n for n, t in scope.items() if self.below(t, want)]
        if found and self.chance(0.4 if depth > 0 else 0.8):
            return r.choice(found)
        if depth <= 0:
            return self.simple(scope, want, depth)
        pick = r.random()
        if pick < 0.4 or pick < 0.5 and not self.infers:
            text = self.member(scope, want, depth)
            if text:
                return text
        elif pick < 0.5:
            return self.helped(scope, want, depth)
        elif pick < 0.55:
            return f"({self.expr(scope, 'boolean', depth - 1)} ? {self.expr(scope, want, depth - 1, None)} : {self.expr(scope, want, depth - 1, None)})"
        elif pick < 0.58 and not isinstance(want, str):
            return self.polluted(scope, want, depth)
        elif pick < 0.62 and not isinstance(want, str):
            return f"(({written(want)}) (Object) ({self.exact(scope, want, depth - 1)}))"
        elif pick < 0.64:
            names_ = [n for n, t in scope.items() if t == want and n not in self.fixed]
            if names_:
                return f"({r.choice(names_)} = {self.expr(scope, want, depth - 1)})"
        return self.made(scope, want, depth)

    def helped(self, scope, want, depth):
        """A call of one of the generic methods in Main."""
        r = self.r
        t = of(next(b for b, x in BOXES.items() if x == want)) if isinstance(want, str) else want
        makers = [c for c in self.known.values() if t[0] == "C" and t[1] == c.name and t[2] and not c.face and not c.abstract and all(a[0] != "W" for a in t[2])]
        if makers and self.chance(0.6):
            c = makers[0]
            say = self.explicit(*t[2])
            args = [self.expr(scope, fill(p, dict(zip(c.vars, t[2]))), depth - 1, True if say else None) for p in self.ctor(c)]
            return f"Main.{say}make{c.name}({', '.join(args)})"
        getters = [c for c in self.known.values() if self.reader(c)]
        if getters and self.chance(0.4):
            c = r.choice(getters)
            on = self.filled(c, 1, False, {self.reader(c)[1][1]: t})
            if on:
                say = self.explicit(*on[2])
                return f"Main.{say}read{c.name}({self.expr(scope, on, depth - 1, bool(say))})"
        some = self.explicit(t)
        e = lambda t: self.expr(scope, t, depth - 1, True if some else None)
        if not some and not self.told:
            return self.made(scope, want, depth)
        return r.choice([
            lambda: f"Main.{some}id({e(t)})",
            lambda: f"Main.{some}pick({e('boolean')}, {e(t)}, {e(t)})",
            lambda: f"Main.{some}first({e(t)}, {e(t)})",
            lambda: f"Main.{some}first({e(('A', t))})",
            lambda: f"Main.{some}pick({e('boolean')}, {e(t)}, {e(t)})" if some else f"Main.second({self.exact(scope, self.reference(1), depth - 1)}, {e(t)})",
            lambda: f"Main.{f'<{written(t)}, {written(t)}>' if some else ''}last({e(('A', t))})",
        ])()

    def explicit(self, *types):
        return f"<{', '.join(map(written, types))}>" if (not self.told or self.chance(0.12)) and all(t[0] != "W" for t in types) else ""

    def reader(self, c):
        """The first field of `c` whose type is a variable of it."""
        return next(((n, t) for n, t in c.fields if t[0] == "V"), None)

    def helpers(self):
        lines = ["static <T> T id(T t) { return t; }", "static <T> T pick(boolean b, T t, T u) { return b ? t : u; }", "@SafeVarargs static <T> T first(T... t) { return t[0]; }",
                 "static <T, U> U second(T t, U u) { return u; }", "static <T, U extends T> T last(U[] u) { T t = u[u.length - 1]; return t; }"]
        for c in self.known.values():
            if c.vars and not c.face:
                me = written(c.me())
                if not c.abstract:
                    lines.append(f"static {self.parameters(c)} {me} make{c.name}({', '.join(f'{written(t)} {n}' for n, t in c.fields)}) {{ return new {c.name}<>({', '.join(n for n, _ in c.fields)}); }}")
                if self.reader(c):
                    n, t = self.reader(c)
                    lines.append(f"static {self.parameters(c)} {written(t)} read{c.name}({me} c) {{ return c == null ? null : c.{n}; }}")
        return lines

    def polluted(self, scope, want, depth):
        """A cast that is wrong, and may pass."""
        if want[0] == "C" and want[2] and self.chance(0.7):
            c = self.known.get(want[1])
            other = self.filled(c) if c else None
            if other:
                e = self.exact(scope, other, depth - 1)
                return f"(({written(want)}) (Object) ({e}))" if self.chance(0.6) else f"(({written(want)}) ({want[1]}) ({e}))"
        return f"(({written(want)}) (Object) ({self.exact(scope, self.reference(1), depth - 1)}))"

    def simple(self, scope, want, depth=0):
        r = self.r
        if want == "int":
            return r.choice(["0", "1", "2", "7", "100", "(-1)"])
        if isinstance(want, str):
            return {"long": "5L", "char": "'c'", "boolean": r.choice(["true", "false"]), "double": "0.5"}[want]
        if want == STRING or want[1] in ("CharSequence", "Object", "Comparable") and self.chance(0.7) and (want[1] != "Comparable" or want[2] and self.below(STRING, want)):
            return '"' + r.choice(TEXTS) + '"'
        if want[1] in BOXES:
            return f"{want[1]}.valueOf({self.simple(scope, BOXES[want[1]])})"
        if want[1] == "Number":
            return "Integer.valueOf(3)"
        if want[0] == "A":
            return self.array(scope, want, 0)
        if want[0] == "V" and self.chance(0.4):
            return f"(({written(want)}) {self.simple(scope, self.r.choice([STRING, of('Integer')]))})" if len(self.upper(want)) == 1 and self.upper(want)[0] == OBJECT else f"({written(want)}) null"
        if want[1] in self.known and depth > -2 and self.chance(0.9):
            text = self.new(scope, want, depth)
            if text:
                return text
        return "null" if self.chance(0.5) else f"({written(want)}) null"

    def made(self, scope, want, depth):
        """A new value of the type."""
        r = self.r
        e = lambda t: self.exact(scope, t, depth - 1)
        if isinstance(want, str):
            box = of(next(b for b, t in BOXES.items() if t == want))
            any_ = lambda: e(self.reference(1))
            return r.choice({
                "int": [lambda: f"({e('int')} {r.choice('+-*')} {e('int')})", lambda: f"({e('int')} + {e(box)})", lambda: f"({e(STRING)} + \"\").length()", lambda: f"({e(('A', self.reference(1)))}).length", lambda: e(box),
                        lambda: self.compared(scope, depth), lambda: f"{self.on_list(scope, self.reference(1), depth)}.size()", lambda: f"{self.on_list(scope, self.reference(1), depth)}.indexOf({any_()})"],
                "boolean": [lambda: f"({e('int')} < {e('int')})", lambda: f"((Object) ({any_()}) {r.choice(['==', '!='])} (Object) ({any_()}))", lambda: f"((Object) ({any_()}) instanceof {written(self.tested())})", lambda: f"((Object) ({any_()}) == null)", lambda: e(box),
                            lambda: f"{self.on_list(scope, self.reference(1), depth)}.contains({any_()})", lambda: f"{self.on_list(scope, self.reference(1), depth)}.equals({any_()})"],
                "char": [lambda: f"({e(STRING)} + \"ab\").charAt(1)", lambda: e(box)],
            }.get(want, [lambda: f"({e(want)} + {e('int')})", lambda: e(box)]))()
        if want == STRING:
            shown = lambda: self.shown(scope, depth - 1)
            return r.choice([lambda: f"Main.cut({e(STRING)} + {shown()})", lambda: f"Main.cut({shown()} + \"|\" + {shown()})", lambda: f"Main.cut(\"\" + {shown()})", lambda: f"((Object) {e(OBJECT)}).getClass().getName()" if self.chance(0.3) else f"{self.on(e(OBJECT), OBJECT)}.getClass().getName()"])()
        if want == OBJECT:
            return self.exact(scope, self.reference(1), depth - 1)
        if want[1] in BOXES:
            return e(BOXES[want[1]])
        if want[0] == "A":
            return self.array(scope, want, depth)
        if want[1] in LISTS:
            return self.list(scope, want, depth)
        if want[1] in self.known:
            text = self.new(scope, want, depth)
            if text:
                return text
        return self.simple(scope, want)

    def list(self, scope, want, depth):
        """A new list, or another `Iterable`."""
        r = self.r
        t = want[2][0] if want[2] else self.reference(1)
        if t[0] == "W":
            t = t[2] or self.reference(1)
        name = want[1]
        if name not in ("ArrayList", "LinkedList", "Some"):
            name = r.choice(["ArrayList", "LinkedList", "Arrays", "List"] + ["Some"] * (name == "Iterable"))
        # Two of them, because a single null is no element.
        elements = lambda: ", ".join(self.expr(scope, t, depth - 1, False) for _ in range(r.randint(2, 4)))
        made = lambda: f"Arrays.<{written(t)}>asList({elements()})"
        if name == "Arrays":
            return made()
        if name == "List":
            return r.choice([f"List.<{written(t)}>of({elements()})", f"{made()}.subList(1, 2)", f"{made()}.reversed()"])
        args = elements() if name == "Some" else made() if self.chance(0.8) else ""
        return f"new {name}<{'' if self.infers and self.told and want[2] and self.chance(0.6) else written(t)}>({args})"

    def on_list(self, scope, t, depth, name="List"):
        t = of(name, t)
        return self.on(self.exact(scope, t, depth - 1), t)

    def change(self, scope):
        """A statement that changes a list."""
        r = self.r
        t = self.reference(1)
        l = self.on_list(scope, t, 3, r.choice(["ArrayList", "LinkedList", "ArrayList", "LinkedList", "List"]))
        e = lambda: self.expr(scope, t, 2)
        i = r.choice("0012")
        sorted_ = [lambda: f"{l}.sort(null);", lambda: f"Collections.sort({l}, Comparator.reverseOrder());", lambda: f"Collections.sort({l});"] if t in (STRING, of("Integer"), of("Character")) else []
        return r.choice([
            lambda: f"{l}.add({e()});", lambda: f"{l}.add({i}, {e()});", lambda: f"{l}.set({i}, {e()});", lambda: f"{l}.remove({i});", lambda: f"{l}.addAll({self.on_list(scope, t, 2, 'Collection')});",
            lambda: f"Collections.reverse({l});", lambda: f"{l}.clear();", lambda: f"Collections.addAll({l}, {e()}, {e()});", lambda: f"{l}.addFirst({e()});", *sorted_, *sorted_])()

    def compared(self, scope, depth):
        t = self.r.choice([v for v in map(lambda v: ("V", v), self.here.vars if self.here else []) if self.upper(v)[0][1] == "Comparable"] or [of("Integer"), STRING])
        return f"{self.on(self.exact(scope, t, depth - 1), t)}.compareTo({self.expr(scope, t, depth - 1)})" if t[0] == "V" else f"(({written(t)}) {self.exact(scope, t, depth - 1)}).compareTo({self.expr(scope, t, depth - 1)})"

    def tested(self):
        t = self.erased(self.reference(1))
        c = self.known.get(t[1]) if t[0] == "C" else None
        return ("C", t[1], tuple(("W", "", None) for _ in c.vars)) if c and c.vars and self.chance(0.5) else t

    def shown(self, scope, depth):
        return f"({self.exact(scope, self.type(), depth)})"

    def array(self, scope, want, depth):
        r = self.r
        t = want[1]
        inner = t
        while inner[0] == "A":
            inner = inner[1]
        if inner[0] == "V" or inner[0] == "C" and inner[2]:
            # No array of such a type can be made, only cast.
            plain = self.erased(t) if self.chance(0.93) else OBJECT
            text = written(plain).replace("[]", "")
            return f"(({written(want)}) new {text}[{r.randint(2, 3)}]{'[]' * written(plain).count('[]')})"
        if self.chance(0.2) and t[0] != "A":
            return f"new {written(t)}[{r.randint(2, 4)}]"
        return f"new {written(want)} {{{', '.join(self.expr(scope, t, depth - 1) for _ in range(r.randint(2, 3)))}}}"

    def new(self, scope, want, depth):
        """A new object that fits."""
        for c in self.r.sample(list(self.known.values()), len(self.known)):
            if c.face or c.abstract:
                continue
            t = self.fitting(c, want)
            if t:
                m = dict(zip(c.vars, t[2] or ()))
                args = [self.expr(scope, fill(p, m) if t[2] is not None else self.erased(p), depth - 1) if depth > 0 or depth == 0 and self.chance(0.6) else "null" for p in self.ctor(c)]
                args = [f"({written(fill(p, m) if t[2] is not None else self.erased(p))}) null" if a == "null" and not isinstance(p, str) and self.chance(0.1) else a if a != "null" or not isinstance(p, str) else self.simple(scope, p) for a, p in zip(args, self.ctor(c))]
                text = f"{t[1]}<>" if t[2] and self.infers and self.told and self.chance(0.6) else written(t)
                return f"new {text}({', '.join(args)})"
        return None

    def fitting(self, c, want):
        """This class with arguments that make it fit where `want` is wanted, or None."""
        me = next((s for s in self.above(c.me()) if s[1] == want[1]), None)
        if not me:
            return None
        if want[2] is None or me[2] is None:
            return ("C", c.name, None) if c.vars and self.chance(0.4) else self.supertype_of(c, {})
        m = {}
        for x, y in zip(me[2], want[2]):
            if y[0] == "W":
                y = y[2] if y[1] and (y[1] == "super" or self.chance(0.7)) else None
            if y and not match(x, y, m):
                return None
        t = self.supertype_of(c, m)
        return t if t and self.below(t, want) else None

    def supertype_of(self, c, m):
        for _ in range(3):
            t = self.filled(c, 1, False, {v: a for v, a in m.items() if v in c.vars})
            if t:
                return t
        return None

    def ctor(self, c):
        return [t for _, t in c.fields]

    def member(self, scope, want, depth):
        """A field, a call or an element that gives the type."""
        r = self.r
        found = []
        for c in self.known.values():
            found += [(c, None, n, t) for n, t in c.fields] + [(c, m, m.name, m.result) for m in c.methods]
        for c, method, name, result in r.sample(found, len(found)):
            if result == "void":
                continue
            m = {}
            if not self.gives(result, want, m, c):
                continue
            t = self.filled(c, 1, self.chance(0.3), {v: a for v, a in m.items() if v in c.vars})
            if not t:
                continue
            return self.used(scope, t, c, method, name, depth)
        if self.chance(0.5):
            t = of(next(b for b, x in BOXES.items() if x == want)) if isinstance(want, str) else want
            l = self.on_list(scope, t, depth, r.choice(["List", "ArrayList", "LinkedList"]))
            return l + r.choice([".get(0)", ".get(1)", ".getFirst()", ".removeLast()", ".iterator().next()", f".set(0, {self.expr(scope, t, depth - 1)})"])
        if self.chance(0.5) and not isinstance(want, str):
            return f"({self.exact(scope, ('A', want), depth - 1)})[{r.choice(['0', '1', '0', '1', '2'])}]"
        return None

    def gives(self, result, want, m, c):
        if isinstance(want, str):
            box = next(b for b, t in BOXES.items() if t == want)
            return result == want or match(result, of(box), m)
        if isinstance(result, str) or not (names(result) <= set(c.vars)):
            return False
        if match(result, want, m):
            return True
        m.clear()
        return not names(result) and self.below(result, want)

    def used(self, scope, t, c, method, name, depth):
        """The use of a member of an object of type `t`."""
        r = self.r
        own = self.here and "this" in scope and any(s == t for s in self.above(self.here.me()))
        if own and self.chance(0.6):
            on = r.choice(["this.", "", "super." if method and not method.abstract and self.here.sup and self.here.sup == t and not c.face else ""])
        else:
            e = self.exact(scope, t, depth - 1)
            on = f"(({written(t)}) {e})." if self.chance(0.4) or "?" in e else self.on(e, t) + "."
        if not method:
            return on + name
        params, _ = self.seen(c, method.params + ("int",), t)
        return f"{on}{name}({', '.join(self.given(scope, p, depth) for p in params)})"

    def on(self, e, t):
        """The expression in front of a dot."""
        return e if e.isalnum() and e != "null" else f"(({written(t)}) {e})" if re.match(r"\(*null", e) else f"({e})"

    def given(self, scope, p, depth):
        """An argument. A wildcard as the parameter takes hardly anything."""
        if not isinstance(p, str) and p[0] == "W":
            return self.expr(scope, p[2], depth - 1) if p[1] == "super" else "null"
        if not isinstance(p, str) and p[0] == "A" and p[1][0] == "W":
            return "null"
        return self.expr(scope, p, depth - 1)

    # ---- statements ----

    def block(self, scope, depth, count):
        r = self.r
        lines = []
        for _ in range(count):
            pick = r.random()
            if pick < 0.35:
                t, n = self.type(), self.fresh()
                lines.append(f"{written(t)} {n} = {self.expr(scope, t, 3)};")
                scope[n] = t
            elif pick < 0.5:
                lines.append(f"System.out.println(Main.cut(\"\" + {self.shown(scope, 3)}));")
            elif pick < 0.55:
                lines.append(f"System.out.println({self.expr(scope, self.r.choice([STRING, 'int', of('Integer'), 'char', 'boolean']), 3)});" if self.chance(0.9) else ";")
            elif pick < 0.75:
                lines.append(self.store(scope))
            elif pick < 0.8:
                lines += self.call(scope)
            elif pick < 0.85:
                lines.append(self.change(scope))
            elif depth <= 0:
                lines.append(self.store(scope))
            elif pick < 0.92:
                lines += [f"if ({self.expr(scope, 'boolean', 2)}) {{", *("    " + l for l in self.block(dict(scope), depth - 1, 2)), "}"]
            else:
                t, n = self.reference(1), self.fresh("e")
                item = self.r.choice([t, OBJECT, "int" if t == of("Integer") else t])
                lines += [f"for ({written(item)} {n} : {self.exact(scope, ('A', t) if self.chance(0.4) else of(self.r.choice(list(LISTS)), t), 2)}) {{", "    if (Main.fuel-- <= 0) break;", *("    " + l for l in self.block({**scope, n: item}, depth - 1, 2)), "}"]
        return lines

    def call(self, scope):
        """A call whose result nobody uses, sometimes of a raw type."""
        c = self.r.choice(list(self.known.values()))
        if not c.methods:
            return []
        m = self.r.choice(c.methods)
        t = ("C", c.name, None) if c.vars and self.chance(0.3) else self.filled(c, 1, True)
        return [self.used(scope, t, c, m, m.name, 3) + ";"] if t else []

    def store(self, scope):
        r = self.r
        fields = [(c, n, t) for c in self.known.values() for n, t in c.fields]
        if fields and self.chance(0.6):
            c, n, t = r.choice(fields)
            on = ("C", c.name, None) if c.vars and self.chance(0.2) else self.filled(c, 1, self.chance(0.1))
            if on:
                left = self.used(scope, on, c, None, n, 3)
                (_, t) = self.seen(c, (t,), on)
                return self.assignment(scope, left, t)
        if self.chance(0.5):
            t = self.reference(1)
            return self.assignment(scope, f"({self.exact(scope, ('A', t), 2)})[{r.choice('0011012')}]", t)
        found = [n for n in scope if n not in self.fixed]
        if not found:
            return ";"
        n = r.choice(found)
        return self.assignment(scope, n, scope[n])

    def assignment(self, scope, left, t):
        if t in ("int", "long", "double") or t in (of("Integer"), of("Long")):
            if self.chance(0.4):
                return f"{left}{self.r.choice(['++', '--'])};"
            if self.chance(0.4):
                return f"{left} += {self.expr(scope, 'int', 2)};"
        if t == STRING and self.chance(0.4):
            return f"{left} += {self.shown(scope, 2)};"
        return f"{left} = {self.given(scope, t, 3)};"

    # ---- the text ----

    def method(self, c, m):
        names_ = [self.fresh("p") for _ in m.params]
        head = f"{written(m.result)} {m.name}({', '.join(f'{written(p)} {n}' for p, n in zip(m.params, names_))})"
        if m.abstract:
            return [f"{'' if c.face else 'public abstract '}{head};"]
        scope = {**dict(zip(names_, m.params)), "this": c.me()}
        give = {"void": "return;", "int": "return 0;", "long": "return 0;", "double": "return 0;", "char": "return 'x';", "boolean": "return false;"}.get(m.result, "return null;")
        body = self.block(scope, 1, self.r.choice([0, 0, 1, 2]))
        if m.result != "void":
            body.append(f"return {self.expr(scope, m.result, 3)};")
        return [f"{'default' if c.face else 'public'} {head} {{", f"    if (Main.fuel-- <= 0) {give}", *("    " + l for l in body), "}"]

    def parameters(self, c):
        params = [f"{written(('V', v))}{' extends ' + ' & '.join(map(written, c.bounds[v])) if c.bounds[v] else ''}" for v in c.vars]
        return "<" + ", ".join(params) + ">" if params else ""

    def declare(self, c):
        self.here = c
        head = f"{'abstract ' if c.abstract else ''}{'interface' if c.face else 'class'} {c.name}{self.parameters(c)}"
        if c.sup:
            head += f" extends {written(c.sup)}"
        if c.faces:
            head += (" extends " if c.face else " implements ") + ", ".join(map(written, c.faces))
        lines = [f"{written(t)} {n};" for n, t in c.fields]
        if not c.face:
            up = []
            if c.sup:
                k = self.known[c.sup[1]]
                types = self.seen(k, (*self.ctor(k), "int"), c.sup)[0]
                up = [f"super({', '.join(self.simple({}, p) for p in types)});"]
            lines += [f"{c.name}({', '.join(f'{written(t)} {n}' for n, t in c.fields)}) {{", *("    " + l for l in up), *(f"    this.{n} = {n};" for n, _ in c.fields), "}"]
            lines += ["public String toString() {", f"    return Main.fuel-- <= 0 ? \"-\" : Main.cut(\"{c.name}(\"{''.join(' + ' + n + ' + (char) 44' for n, _ in c.fields)} + \")\");", "}"]
        for m in c.methods:
            lines += self.method(c, m)
        self.here = None
        return [head + " {", *("    " + l for l in lines), "}"]

    def text(self):
        r = self.r
        self.fixed = ["this"]
        self.shape()
        parts, inner = [], []
        for c in self.known.values():
            lines = self.declare(c)
            if c.inner:
                inner += ["static " + lines[0], *lines[1:]]
            else:
                parts.append(lines)
        body = self.block({}, 2, r.randint(8, 16))
        # Outside of Main its classes would need its name, so all of them are inside if one is.
        if inner:
            inner = [l for p in parts for l in ["static " + p[0], *p[1:]]] + inner
            parts = []
        main = ["class Main {", "    static int fuel = 300;", *("    " + l for l in inner), *("    " + l for l in self.helpers()),
                "    static String cut(String s) {", "        if (s.indexOf('@') >= 0) s = s.substring(0, s.indexOf('@'));", "        return s.length() > 60 ? s.substring(s.length() - 40) : s;", "    }",
                "    public static void main(String[] args) {", *("        " + l for l in body), "    }", "}"]
        parts.insert(r.randint(0, len(parts)), main)
        parts.append(SOME.splitlines())
        return "import java.util.*;\n" + "\n".join("\n".join(p) for p in parts) + "\n"


programs.Program = Program
# Messages about null name the variables only with this option.
programs.OPTIONS = ("--javac", "-g")
if __name__ == "__main__":
    sys.exit(programs.main())
