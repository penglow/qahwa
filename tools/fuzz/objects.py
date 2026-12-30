#!/usr/bin/env python3
"""Write random programs with classes, arrays and strings, and compare what they do with the JDK.

    tools/fuzz/objects.py [seconds] [seed] [share of programs with a mistake]

It works like programs.py, which looks at numbers and statements. About a third of the programs end with
an exception, whose message and trace must be the same too.
"""
import random, re, sys
import programs

BASIC = ["int", "int", "int", "long", "char", "boolean", "double", "byte"]
ZERO = {"int": "0", "long": "0L", "char": "'0'", "boolean": "false", "double": "0.5", "byte": "(byte) 1", "void": ""}
BOXES = {"Integer": "int", "Long": "long", "Character": "char", "Boolean": "boolean", "Double": "double", "Byte": "byte"}
TEXTS = ["", "a", "b", "abc", "Qahwa", "x y", "é€", "😀", "0", "-12", "aaa"]


class Type:
    """A class or an interface."""

    def __init__(self, name, face, index):
        self.name, self.face, self.index = name, face, index
        self.sup, self.faces, self.abstract, self.final = None, [], False, False
        self.fields, self.methods, self.ctors, self.outer = [], [], [], None
        # The fields that the last constructor stores its parameters in, if that is nearly all it does.
        self.stores = []

    def above(self):
        """This type and all its supertypes, by their closeness."""
        out = [self]
        for t in ([self.sup] if self.sup else []) + self.faces:
            out += [x for x in t.above() if x not in out]
        return out


class Member:
    def __init__(self, owner, name, type, params=(), static=False, abstract=False, private=False, final=False):
        self.owner, self.name, self.type, self.params = owner, name, type, tuple(params)
        self.static, self.abstract, self.private, self.final = static, abstract, private, final


class Program:
    expected = ("a value of several types",)
    mistaken = False

    def __init__(self, seed):
        self.r = random.Random(seed)
        self.count = 0
        self.nested = 0  # objects made for the constructors of other objects
        self.types = []
        self.member_decls = {}
        self.rec_q = self.enum_q = None

    def chance(self, p):
        return self.r.random() < p

    def fresh(self, letter="v"):
        self.count += 1
        return f"{letter}{self.count}"

    # ---- the declarations ----

    def shape(self):
        r = self.r
        faces = []
        for i in range(r.randrange(4)):
            t = Type(f"I{i}", True, -1)
            t.faces = r.sample(faces, min(len(faces), r.randrange(2)))
            faces.append(t)
        classes = []
        for i in range(r.randint(2, 6)):
            t = Type(f"C{i}", False, i)
            open_ = [c for c in classes if not c.final]
            if open_ and self.chance(0.65):
                t.sup = r.choice(open_)
            t.faces = r.sample(faces, min(len(faces), r.randrange(3)))
            t.abstract = self.chance(0.2)
            t.final = not t.abstract and self.chance(0.15)
            classes.append(t)
        for t in classes:
            if self.chance(0.2):
                t.outer = "Main"
        # There is an object for every type.
        missing = [f for f in faces if not any(f in c.above() and not c.abstract for c in classes)]
        last = Type(f"C{len(classes)}", False, len(classes))
        last.faces = missing
        classes.append(last)
        for t in [c for c in classes if c.abstract and not any(c in x.above() and not x.abstract for x in classes)]:
            c = Type(f"C{len(classes)}", False, len(classes))
            c.sup = t
            classes.append(c)
        self.faces, self.classes = faces, classes
        self.types = faces + classes
        self.names = [f"m{i}" for i in range(r.randint(2, 5))]
        # One signature for each name, and sometimes a second one, so that overriding is frequent.
        self.signatures = []
        for n in self.names:
            for _ in range(r.choice([1, 1, 2])):
                params = tuple(self.type() for _ in range(r.randrange(3)))
                if not any(s[:2] == (n, params) for s in self.signatures):
                    self.signatures.append((n, params, r.choice([self.type(), "void"])))
        for t in self.types:
            self.members(t)
        self.member_types()

    def member_types(self):
        """A record and an enum declared as members of Main or a top-level class of the program."""
        r = self.r
        owners = ["Main"] + [t.name for t in self.classes if not t.outer]
        rec_owner, enum_owner = r.choice(owners), r.choice(owners)
        rec = "record Rec(int a, String b) { Rec { if (a < 0) a = -a; } int sum() { return a + b.length(); } }"
        enum = "enum Pick { A, B, C; int code() { return ordinal() + 1; } }"
        self.member_decls.setdefault(rec_owner, []).append(rec)
        self.member_decls.setdefault(enum_owner, []).append(enum)
        self.rec_q = f"{rec_owner}.Rec"
        self.enum_q = f"{enum_owner}.Pick"

    def member_use(self, scope):
        """Statements that create and pattern match the member record and enum."""
        r, lines = self.r, []
        v = self.fresh("u")
        a, s = r.randint(-5, 9), r.choice(['"ab"', '"x"', '"qrs"'])
        lines += [f"{self.rec_q} {v} = new {self.rec_q}({a}, {s});",
                  f'System.out.println({v} + " " + {v}.sum() + " " + switch ({v}) {{ case {self.rec_q}(int a, String b) -> a + b.length(); }});']
        w = self.fresh("u")
        lines += [f"{self.enum_q} {w} = {self.enum_q}.B;",
                  f'System.out.println({w} + " " + {w}.code() + " " + switch ({w}) {{ case {self.enum_q}.A -> 1; case {self.enum_q}.B -> 2; case {self.enum_q}.C -> 3; }});']
        return lines

    def type(self, depth=0):
        """Any type for a variable."""
        r = self.r
        pick = r.random()
        if pick < 0.09:
            return r.choice(["Integer", *BOXES])
        if pick < 0.45 or not self.types:
            return r.choice(BASIC)
        if pick < 0.62:
            return "String"
        if pick < 0.85:
            return r.choice(self.types).name
        if pick < 0.9:
            return "Object"
        if depth > 1:
            return "int"
        return self.type(depth + 1) + "[]"

    def named(self, name):
        return next((t for t in self.types if t.name == name), None)

    def below(self, a, b):
        """Can a value of type `a` go where `b` is wanted?"""
        if a == b or a == "null" and b not in BASIC:
            return True
        if a in BASIC or b in BASIC:
            return False
        if b == "Object":
            return True
        if a.endswith("[]") and b.endswith("[]"):
            return self.below(a[:-2], b[:-2])
        a, b = self.named(a), self.named(b)
        return bool(a and b) and b in a.above()

    def inherited(self, t, name, params):
        return [m for x in t.above()[1:] for m in x.methods if (m.name, m.params) == (name, params)]

    def members(self, t):
        r = self.r
        if not t.face:
            for _ in range(r.randint(0, 4)):
                name = r.choice("abcdef")
                if any(f.name == name for f in t.fields):
                    continue
                t.fields.append(Member(t, name, self.type(), static=self.chance(0.25), private=self.chance(0.2), final=self.chance(0.15)))
        elif self.chance(0.3):
            t.fields.append(Member(t, r.choice("xyz"), "int", static=True, final=True))
        for name, params, result in self.signatures:
            old = self.inherited(t, name, params)
            if any(m.static or m.private or m.final for m in old) or not self.chance(0.5 if old else 0.35):
                continue
            abstract = (t.face or t.abstract) and self.chance(0.4)
            shared = any((m.name, m.params) == (name, params) for f in self.faces for m in f.methods)
            static = not old and (t.face or not shared) and self.chance(0.15)
            private = not old and not abstract and self.chance(0.1)
            m = Member(t, name, old[0].type if old else result, params, static, abstract and not static, private, not t.face and not abstract and not static and not shared and self.chance(0.05))
            # A result can be more special than the one it replaces.
            better = [x.name for x in self.types if all(self.below(x.name, o.type) for o in old)]
            if old and old[0].type not in BASIC + ["void"] and better and self.chance(0.4):
                m.type = r.choice(better)
            elif any(o.type != m.type for o in old):
                fits = [o.type for o in old if all(self.below(o.type, p.type) for p in old)]
                if not fits:
                    continue
                m.type = fits[0]
            t.methods.append(m)
        # Whatever is still abstract, or comes from two sides, gets a method here.
        for name, params, _ in self.signatures:
            all_ = [m for m in self.inherited(t, name, params) if not (m.static and m.owner.face) and not m.private]
            if any((m.name, m.params) == (name, params) for m in t.methods) or not all_:
                continue
            made = [m for m in all_ if not m.abstract]
            if any(m.abstract for m in all_) and (made or not t.face and not t.abstract) or len(made) > 1:
                fits = [o.type for o in all_ if all(self.below(o.type, p.type) or o.type == p.type for p in all_)]
                t.methods.append(Member(t, name, fits[0] if fits else all_[0].type, params))
        if t.face:
            return
        for n in {0, r.randrange(3)} if self.chance(0.95) else {r.randrange(3)}:
            t.ctors.append(tuple(self.type() for _ in range(n)))
        own = [f for f in t.fields if not f.static]
        if own and self.chance(0.4):
            for f in own:
                f.final = False
            t.stores = own if self.chance(0.7) else r.sample(own, r.randint(1, len(own)))
            # Sometimes the parameter has another type that Java converts.
            near = {**BOXES, **{b: x for x, b in BOXES.items()}, "long": "int", "double": "Integer", "Object": "int"}
            stored = tuple(near.get(f.type, f.type) if self.chance(0.2) else f.type for f in t.stores)
            t.ctors = [c for c in t.ctors if c != stored and self.chance(0.5)] + [stored]

    def static_name(self, t):
        return f"Main.{t.name}" if t.outer and self.chance(0.2) else t.name

    # ---- expressions: a text that can stand anywhere ----

    def expr(self, scope, want, depth):
        if self.chance(0.003) and want not in BASIC:
            return f"(({want}) null)"
        found = [n for n, t in scope.items() if t == want or want not in BASIC and self.below(t, want)]
        if depth > 1 and self.chance(0.04):
            return self.matched(scope, want, depth)
        if depth <= 0 or self.chance(0.15):
            if found and self.chance(0.85):
                return self.r.choice(found)
            return self.simple(want, depth)
        maker = {"String": self.string, "boolean": self.boolean, "Object": self.object}.get(want)
        if want in BASIC and want != "boolean":
            maker = self.number
        elif want.endswith("[]"):
            maker = self.array
        elif want in BOXES:
            maker = self.box
        elif not maker:
            maker = self.instance
        general = self.chance(0.4) and self.general(scope, want, depth)
        return general or maker(scope, want, depth)

    def simple(self, want, depth=0):
        """Something that needs no variables. New objects only if a constructor may make them here."""
        r = self.r
        if want == "int":
            return str(r.choice([0, 1, 2, 3, 7, 100, -1, 2147483647]))
        if want in BASIC:
            return ZERO[want]
        if want in BOXES:
            return f"{want}.valueOf({self.simple(BOXES[want])})"
        if want == "String":
            return '"' + r.choice(TEXTS) + '"'
        if want.endswith("[]"):
            return self.new_array({}, want, 0)
        if want == "Object":
            return '"' + r.choice(TEXTS) + '"'
        options = [c for c in self.classes if self.below(c.name, want) and not c.abstract and c.index < self.limit]
        if self.nested > 1:
            options = [c for c in options if () in c.ctors]
        if not options:
            return f"({want}) null"
        self.nested += 1
        text = f"new {self.static_name(options[0])}()" if self.nested > 2 else self.new({}, r.choice(options), 0)
        self.nested -= 1
        return text

    def new(self, scope, c, depth):
        return f"new {self.static_name(c)}({self.args(scope, self.r.choice(c.ctors), depth)})"

    def args(self, scope, params, depth):
        return ", ".join(self.expr(scope, p, depth - 1) for p in params)

    def general(self, scope, want, depth):
        """A field, a call, an element, a choice, an assignment or a cast that gives the type."""
        r = self.r
        fits = lambda t: t == want or want not in BASIC and t != "void" and self.below(t, want)
        pick = r.randrange(7)
        if pick <= 1:
            found = [f for t in self.types for f in t.fields if fits(f.type) and self.sees(f)]
            return self.field(scope, r.choice(found), depth) if found else None
        if pick <= 3:
            found = [m for t in self.types for m in t.methods if fits(m.type) and self.sees(m)]
            return self.call(scope, r.choice(found), depth) if found else None
        if pick == 4:
            return self.element(scope, want, depth)
        if pick == 5:
            return f"({self.expr(scope, 'boolean', depth - 1)} ? {self.expr(scope, want, depth - 1)} : {self.expr(scope, want, depth - 1)})"
        found = [n for n, t in scope.items() if t == want and n not in ("this",) + tuple(self.fixed)]
        if found:
            return f"({r.choice(found)} = {self.expr(scope, want, depth - 1)})"
        return None

    def sees(self, m):
        """Can this member be used here? Nearly always only if there can be an object for it."""
        if m.private and m.owner is not self.here:
            return False
        return m.static or self.chance(0.02) or any(self.below(c.name, m.owner.name) and not c.abstract and c.index < self.limit for c in self.classes)

    def some(self, scope, depth):
        """Any object."""
        found = [c for c in self.classes if not c.abstract and c.index < self.limit]
        return self.receiver(scope, self.r.choice(found), depth) if found else self.group(self.expr(scope, "String", depth - 1))

    def field(self, scope, f, depth):
        if f.static:
            return f"{self.static_name(f.owner)}.{f.name}"
        return f"{self.receiver(scope, f.owner, depth)}.{f.name}"

    def receiver(self, scope, t, depth):
        if self.here and "this" in scope and t in self.here.above() and self.chance(0.4):
            # A field with the same name can hide the one of a class above.
            return "this" if t is self.here else f"(({t.name}) this)"
        e = self.expr(scope, t.name, depth - 1)
        return f"(({t.name}) {e})"

    def call(self, scope, m, depth):
        arguments = self.args(scope, m.params, depth)
        if m.static:
            return f"{self.static_name(m.owner)}.{m.name}({arguments})"
        if self.here and "this" in scope and not self.here.face and self.here.sup and self.chance(0.15):
            up = next((x for t in self.here.sup.above() for x in t.methods if (x.name, x.params) == (m.name, m.params)), None)
            if up and not up.abstract and not up.owner.face and up.type == m.type and not up.private and not up.static:
                return f"super.{m.name}({arguments})"
        return f"{self.receiver(scope, m.owner, depth)}.{m.name}({arguments})"

    def index(self, scope, depth):
        if self.chance(0.02):
            return self.expr(scope, "int", depth - 1)
        return self.r.choice(["0", "1", "2", f"{self.group(self.expr(scope, 'int', depth - 1))} & 1"])

    def group(self, e):
        return f"({e})"

    def element(self, scope, want, depth):
        return f"{self.group(self.expr(scope, want + '[]', depth - 1))}[{self.index(scope, depth)}]"

    def new_array(self, scope, want, depth):
        of = want[:-2]
        if of.endswith("[]") and self.chance(0.4):
            inner = of
            while inner.endswith("[]"):
                inner = inner[:-2]
            return f"new {inner}[3][{self.r.randint(0, 3)}]" + "[]" * (want.count("[]") - 2)
        if self.chance(0.3 if of in BASIC else 0.04) and not of.endswith("[]"):
            return f"new {of}[{self.r.choice(['3', '4', '5', self.group(self.expr(scope, 'int', depth - 1)) + ' & 7'])}]"
        return f"new {want} {{{', '.join(self.expr(scope, of, depth - 1) for _ in range(self.r.randint(3, 5)))}}}"

    def array(self, scope, want, depth):
        of = want[:-2]
        if self.chance(0.2):
            return f"{self.group(self.expr(scope, want, depth - 1))}.clone()"
        if self.named(of) and self.chance(0.3):
            # An array of a type below, which does not take every value.
            below = [t for t in self.types if self.below(t.name, of)]
            return self.new_array(scope, self.r.choice(below).name + "[]", depth)
        if of == "Object" and self.chance(0.4):
            return self.new_array(scope, self.r.choice(["String[]", "Object[]"]), depth)
        if of == "char" and self.chance(0.4):
            return f"({self.expr(scope, 'String', depth - 1)} + \"xyz\").toCharArray()"
        return self.new_array(scope, want, depth)

    def box(self, scope, want, depth):
        r = self.r
        of = BOXES[want]
        e = lambda t: self.expr(scope, t, depth - 1)
        return r.choice([
            lambda: e(of),
            lambda: self.group(e(of)),
            lambda: f"{want}.valueOf({e(of)})",
            lambda: f"(({want}) (Object) {self.group(e(want))})",
            lambda: f"({e('boolean')} ? {e(of)} : {e(want)})",
            lambda: f"({e('boolean')} ? {e(want)} : null)" if self.chance(0.2) else e(want),
            lambda: f"(({want}) (Object) {self.group(e(r.choice(['Object', *BOXES])))})" if self.chance(0.1) else e(want),
        ])()

    def number(self, scope, want, depth):
        r = self.r
        e = lambda t: self.expr(scope, t, depth - 1)
        if want == "char":
            return r.choice([lambda: f"({e('String')} + \"ab\").charAt({r.choice([0, 1])})", lambda: f"(char) ('a' + ({e('int')} & 15))", lambda: f"Character.toUpperCase({e('char')})"])()
        if want == "long":
            return r.choice([lambda: f"({e('int')} + {e('long')})", lambda: f"({e('long')} * 31 ^ {e('int')})", lambda: f"Long.parseLong(\"\" + {e('long')})"])()
        if want == "double":
            return r.choice([lambda: f"({e('int')} / 8.0)", lambda: f"Math.max({e('double')}, {e('double')})", lambda: f"({e('double')} * {e('int')})"])()
        if want == "byte":
            return f"(byte) ({e('int')} + 0)"
        s = lambda: self.group(e("String"))
        any_ = lambda: self.r.choice(["int", "char", "String", "Object", "long", *BOXES])
        return r.choice([
            lambda: f"({e('int')} {r.choice('+-*&|^')} {e('int')})",
            lambda: f"({e('int')} {r.choice('/%')} ({e('int')} {r.choice(['| 1'] * 15 + ['| 0'])}))",
            lambda: f"{e(r.choice(self.types).name + '[]')}.length",
            lambda: f"({e('char')} + {e('byte')})",
            lambda: f"{s()}.length()",
            lambda: e("Integer"),
            lambda: f"({e('Integer')} {r.choice('+-*&|^')} {e('Integer')})",
            lambda: f"(int) (Object) {self.group(e('Integer'))}",
            lambda: f"((Integer) {self.group(e('Integer'))}).{r.choice(['intValue()', 'hashCode()', 'compareTo(' + e('Integer') + ')'])}",
            lambda: f"({e('Character')} + {e('Byte')})",
            lambda: f"{s()}.indexOf({e(r.choice(['String', 'char']))})",
            lambda: f"{s()}.compareTo({e('String')})",
            lambda: f"{s()}.hashCode()",
            lambda: f"{self.group(e(r.choice(['int[]', 'String[]', 'Object[]', 'int[][]'])))}.length",
            lambda: f"{self.group(e('int[]'))}[{self.index(scope, depth)}]{r.choice(['++', '--', ''])}",
            lambda: f"Math.{r.choice(['min', 'max'])}({e('int')}, {e('int')})",
            lambda: f"Integer.parseInt(\"\" + {e('int')})",
            lambda: f"(int) {self.group(e(r.choice(['long', 'double', 'char'])))}",
            lambda: f"switch ({e('String')} + \"\") {{ case \"a\", \"b\" -> {e('int')}; case \"abc\" -> 5; case \"Aa\", \"BB\" -> 6; default -> {e('int')}; }}" if self.chance(0.5) else self.over(scope, any_(), depth),
        ])()

    def over(self, scope, t, depth):
        """A call of one of Main's overloaded methods."""
        return f"Main.over({self.expr(scope, t, depth - 1) if t != 'Object' else '(Object) ' + self.group(self.expr(scope, t, depth - 1))})"

    def boolean(self, scope, want, depth):
        r = self.r
        e = lambda t: self.expr(scope, t, depth - 1)
        reference = lambda: r.choice(self.types).name
        any_ = lambda: self.group(f"(Object) {self.group(e(r.choice(['Object', reference(), reference(), r.choice(list(BOXES))])))}")
        same = lambda t: f"({e(t)} {r.choice(['==', '!=', '<', '>='])} {e(t)})"
        return r.choice([
            lambda: f"({e('int')} {r.choice(['<', '>', '<=', '>=', '==', '!='])} {e('int')})",
            lambda: f"({e('boolean')} {r.choice(['&&', '||', '^', '&'])} {e('boolean')})",
            lambda: f"!{self.group(e('boolean'))}",
            lambda: f"({any_()} instanceof {r.choice([reference(), reference(), 'String', 'Object', 'int[]', reference() + '[]', 'Object[]', 'Integer', 'Number', 'Character'])})",
            lambda: same(r.choice(["Integer", "Long", "Character", "Double"])),
            lambda: e("Boolean"),
            lambda: f"((Object) {self.group(e(r.choice(list(BOXES))))}).equals({e(r.choice(list(BOXES)))})",
            lambda: f"({any_()} {r.choice(['==', '!='])} {any_()})",
            lambda: f"({self.group(e(reference()))} {r.choice(['==', '!='])} null)",
            lambda: f"{self.group(e('String'))}.equals({e(r.choice(['String', 'Object']))})",
            lambda: f"{self.group(e('String'))}.{r.choice(['startsWith', 'endsWith', 'contains', 'equalsIgnoreCase'])}({e('String')})",
            lambda: f"{self.group(e('String'))}.isEmpty()",
            lambda: f"{self.some(scope, depth)}.equals({e('Object')})",
        ])()

    def tested(self, scope, depth):
        """A test with a variable: its text, and what can be used where it is true."""
        r = self.r
        t = r.choice([r.choice(self.types).name, r.choice(self.types).name, "String", "int[]", "Integer", "Character", r.choice(self.types).name + "[]"])
        n = self.fresh("q")
        value = self.expr(scope, t if self.chance(0.6) else r.choice(["Object", r.choice(self.types).name, *BOXES]), depth - 1)
        if self.chance(0.2):
            self.fixed.append(n)
            return f"(Object) {self.group(value)} instanceof final {t} {n}", {**scope, n: t}
        return f"(Object) {self.group(value)} instanceof {t} {n}", {**scope, n: t}

    def matched(self, scope, want, depth):
        """A value that uses the variable of a test."""
        r = self.r
        test, inner = self.tested(scope, depth)
        yes, no = self.expr(inner, want, depth - 1), self.expr(scope, want, depth - 1)
        if want != "boolean" or self.chance(0.3):
            if self.chance(0.3):
                test = f"{test} && {self.expr(inner, 'boolean', depth - 1)}"
            return f"({test} ? {yes} : {no})" if self.chance(0.7) else f"(!({test}) ? {no} : {yes})"
        return r.choice([f"({test} && {yes})", f"(!({test}) || {yes})", f"!({test} && {yes})", f"({test} && {yes} || {no})"])

    def string(self, scope, want, depth):
        r = self.r
        e = lambda t: self.expr(scope, t, depth - 1)
        s = lambda: self.group(e("String"))
        shown = lambda: e(r.choice(["int", "String", "char", "boolean", "double", "long", r.choice(self.types).name, *BOXES]))
        return r.choice([
            lambda: f"Main.cut({e('String')} + {shown()})",
            lambda: f"Main.cut({shown()} + \"|\" + {shown()} + {shown()})",
            lambda: f"Main.cut(\"\" + {self.group(e(r.choice(self.types).name))})",
            lambda: f"({s()} + \"abcd\").substring({r.randrange(4)})",
            lambda: f"{s()}.substring({e('int')} & 1)",
            lambda: f"({s()} + \"abcd\").substring({r.randrange(2)}, {r.randint(2, 4)})",
            lambda: f"{s()}.{r.choice(['trim', 'toUpperCase', 'toLowerCase', 'strip', 'intern'])}()",
            lambda: f"{s()}.replace({e('char')}, {e('char')})",
            lambda: f"String.valueOf({r.choice([e('int'), e('char'), e('boolean')])})",
            lambda: f"new String({self.group(e('char[]'))})",
            lambda: f"Main.cut(new StringBuilder({s()}).append({shown()}).append({shown()}).reverse().toString())",
            lambda: f"Main.cut(new StringBuilder().append({shown()}).insert(0, {e('int')}).toString())",
            lambda: f"{self.some(scope, depth)}.toString()",
            lambda: f"{self.some(scope, depth)}.getClass().getName()",
        ])()

    def object(self, scope, want, depth):
        t = self.r.choice(["String", *BOXES, self.r.choice(self.types).name, "int[]", self.r.choice(self.types).name + "[]"])
        return self.expr(scope, t, depth)

    def instance(self, scope, want, depth):
        r = self.r
        options = [c for c in self.classes if self.below(c.name, want) and not c.abstract and c.index < self.limit]
        if options and self.chance(0.7):
            return self.new(scope, r.choice(options), depth)
        above = [t.name for t in self.named(want).above()[1:]] + ["Object"]
        wide = [n for n, t in scope.items() if t in above and t != "Object"]
        if wide and self.chance(0.1):
            return f"({want}) {r.choice(wide)}"
        return self.simple(want)

    # ---- statements: lists of lines ----

    def show(self, scope, depth):
        t = self.r.choice(["int", "String", "boolean", "char", "double", "long", self.r.choice(self.classes).name, *BOXES])
        return f"System.out.println({self.expr(scope, t, depth)});"

    def store(self, scope, depth):
        """An assignment to a variable, a field or an element."""
        r = self.r
        pick = r.random()
        if pick < 0.4:
            found = [f for t in self.types for f in t.fields if not f.final and self.sees(f)]
            if found:
                f = r.choice(found)
                left, t = self.field(scope, f, depth), f.type
                return self.assignment(scope, left, t, depth)
        if pick < 0.75:
            t = self.type()
            return self.assignment(scope, f"(({t}[]) {self.group(self.expr(scope, t + '[]', depth - 1))})[{self.index(scope, depth)}]", t, depth)
        found = [n for n in scope if n != "this" and n not in self.fixed]
        if not found:
            return ";"
        n = r.choice(found)
        return self.assignment(scope, n, scope[n], depth)

    def builder(self, scope):
        r = self.r
        b, e = self.fresh("s"), lambda t: self.expr(scope, t, 2)
        lines = [f"StringBuilder {b} = new StringBuilder({e('String')});"]
        for _ in range(r.randint(1, 4)):
            at = f"({e('int')} & 1)" if self.chance(0.9) else e("int")
            lines.append(r.choice([
                lambda: f"{b}.append({e(r.choice(['int', 'char', 'String', 'boolean', 'long', 'double', 'char[]']))});",
                lambda: f"{b}.insert({at}, {e(r.choice(['int', 'char', 'String', 'boolean']))});",
                # Rarely any number: a program that makes texts of 100 million characters in a loop takes minutes.
                lambda: f"{b}.setLength({at if self.chance(0.1) else e('int') + ' & 1023'});",
                lambda: f"{b}.setCharAt({at}, {e('char')});",
                lambda: f"{b}.deleteCharAt({at});",
                lambda: f"{b}.delete({at}, {e('int')} & 7);",
                lambda: f"{b}.replace({at}, 3, {e('String')});",
                lambda: f"{b}.reverse();",
                lambda: f"System.out.println({b}.length() + {b}.indexOf({e('String')}) + {b}.charAt({at}));",
            ])())
        return lines + [f"System.out.println(Main.cut({b}.toString()));"]

    def walk(self, scope, depth, around=()):
        """A loop that counts through an array, and sometimes only looks like one."""
        r = self.r
        odd = lambda: self.chance(0.06)
        t = self.type()
        a, i, n = self.fresh("a"), self.fresh("i"), self.fresh("n")
        lines = [f"{t}[] {a} = {self.expr(scope, t + '[]', 2)};"]
        if odd():
            lines.append(f"if ({self.expr(scope, 'boolean', 1)}) {a} = null;")
        limit = f"{a}.length"
        if self.chance(0.5):
            lines.append(f"int {n} = {a}.length;")
            limit = n
            if odd():
                lines.append(f"{n} += {self.expr(scope, 'int', 1)} & 1;")
        start = r.choice(["0", "1", *(f"{j} + 1" for _, j in around), *(j for _, j in around)])
        if odd():
            start = r.choice(["-1", f"0, k{i} = ({i} = -1)", self.expr(scope, "int", 1)])
        step = r.choice([f"{i}--", f"{i} += 2", f"{i} += 2147483647"]) if odd() else r.choice([f"{i}++", f"++{i}"])
        test = f"{i} {'<=' if odd() else '<'} {limit}{r.choice([' && Main.fuel-- > 0', '', '', f' || {i} < 2' if odd() else ''])}"
        around = [*around, (a, i)]
        inner = {**scope, a: t + "[]"}
        self.fixed.append(i)
        body = ["if (Main.fuel-- <= 0) break;"]
        if odd():
            body.append(r.choice([f"{i}++;", f"{i} -= 2;", f"{a} = {self.expr(inner, t + '[]', 1)};", f"{i} = {self.expr(scope, 'int', 1)};"]))
        for _ in range(r.randint(1, 3)):
            b, j = r.choice(around)
            k = r.choice([j, j, j, r.choice(around)[1] if odd() else j])
            pick = r.random()
            if pick < 0.4:
                shown = f"{b}[{k}] == null" if inner[b].endswith("[][]") or inner[b] == "Object[]" else f"{b}[{k}]"
                body.append(f"System.out.println(Main.cut(\"\" + ({shown})));")
            elif pick < 0.6 and b == a:
                body.append(self.assignment({**inner, i: "int"}, f"{a}[{k}]", t, 2))
            elif pick < 0.75 and depth > 0 and len(around) < 3:
                body += self.walk({**inner, i: "int"}, depth - 1, around)
            else:
                body += self.block({**inner, i: "int"}, depth - 1, 1)
        return [*lines, f"for (int {i} = {start}; {test}; {step}) {{", *("    " + l for l in body), "}"]

    def assignment(self, scope, left, t, depth):
        r = self.r
        if t in ("int", "long", "char", "byte", "double") and self.chance(0.5):
            if self.chance(0.4):
                return f"{left}{r.choice(['++', '--'])};"
            return f"{left} {r.choice(['+=', '-=', '*='])} {self.expr(scope, 'int', depth - 1)};"
        if t in BOXES and self.chance(0.5):
            if t == "Boolean":
                return f"{left} {r.choice('&|^')}= {self.expr(scope, r.choice(['boolean', 'Boolean']), depth - 1)};"
            if t in ("Character", "Byte") or self.chance(0.5):
                return f"{left}{r.choice(['++', '--'])};"
            return f"{left} {r.choice(['+=', '-=', '*='])} {self.expr(scope, r.choice(['int', 'Integer']), depth - 1)};"
        if t == "String" and self.chance(0.4):
            return f"{left} += {self.expr(scope, r.choice(['int', 'char', 'boolean']), depth - 1)};"
        return f"{left} = {self.expr(scope, t, depth - 1)};"

    def block(self, scope, depth, count):
        r = self.r
        lines = []
        for _ in range(count):
            if r.random() < 0.08:
                lines += self.member_use(scope)
                continue
            pick = r.random()
            if pick < 0.28:
                t, n = self.type(), self.fresh()
                value = self.expr(scope, t, 3)
                var = "var" if self.chance(0.1) else t
                if var == t and self.chance(0.2):
                    # Often a constant.
                    lines.append(f"final {t} {n} = {self.simple(t) if self.chance(0.7) else value};")
                    scope[n] = t
                    self.fixed.append(n)
                    continue
                lines.append(f"{var} {n} = {value};")
                scope[n] = t if var == t else None
                if var == "var":
                    del scope[n]
            elif pick < 0.5:
                lines.append(self.show(scope, 3))
            elif pick < 0.72:
                lines.append(self.store(scope, 3))
            elif pick < 0.75:
                lines += self.builder(scope)
            elif pick < 0.8:
                found = [m for t in self.types for m in t.methods if self.sees(m)]
                if found:
                    lines.append(self.call(scope, r.choice(found), 3) + ";")
            elif depth <= 0:
                lines.append(self.show(scope, 2))
            elif pick < 0.83 and self.chance(0.6):
                test, inner = self.tested(scope, 2)
                yes = ["    " + l for l in self.block(dict(inner), depth - 1, r.randint(1, 3))]
                no = ["    " + l for l in self.block(dict(scope), depth - 1, r.randint(1, 2))]
                kind = r.randrange(4)
                if kind == 0:
                    lines += [f"if ({test}) {{", *yes, "}"]
                elif kind == 1:
                    lines += [f"if (!({test})) {{", *no, "}", "else {", *yes, "}"]
                elif kind == 2:
                    # The variable can be used in the rest of the block.
                    lines += [f"while (!({test})) {{", "    if (Main.fuel-- <= 0) throw new RuntimeException(\"empty\");", *no, "}"]
                    scope.update(inner)
                else:
                    lines += [f"if (!({test})) {{", *no, "    throw new IllegalStateException();", "}"]
                    scope.update(inner)
            elif pick < 0.86:
                lines += [f"if ({self.expr(scope, 'boolean', 2)}) {{", *("    " + l for l in self.block(dict(scope), depth - 1, r.randint(1, 3))), "}"]
                if self.chance(0.4):
                    lines += ["else {", *("    " + l for l in self.block(dict(scope), depth - 1, r.randint(1, 2))), "}"]
            elif pick < 0.91:
                t, n = self.type(), self.fresh("e")
                lines += [f"for ({t} {n} : {self.expr(scope, t + '[]', 2)}) {{", "    if (Main.fuel-- <= 0) break;", *("    " + l for l in self.block({**scope, n: t}, depth - 1, r.randint(1, 3))), "}"]
            elif self.chance(0.6):
                lines += ["{", *("    " + l for l in self.walk(scope, depth)), "}"]
            else:
                n = self.fresh("i")
                self.fixed.append(n)
                lines += [f"for (int {n} = 0; {n} < {r.randint(1, 5)} && Main.fuel-- > 0; {n}++) {{", *("    " + l for l in self.block({**scope, n: "int"}, depth - 1, r.randint(1, 3))), "}"]
        return lines

    # ---- the text ----

    def value(self, t):
        """What a method gives when the fuel is used up."""
        return ZERO.get(t, '""' if t == "String" else "null")

    def method(self, t, m):
        words = ("" if not m.private else "private ") if t.face else "private " if m.private else self.r.choice(["public ", "public "])
        if not t.face and not m.private and not self.has_face(t, m):
            words = "public "
        words += "static " if m.static else "final " if m.final else ""
        names = [self.fresh("p") for _ in m.params]
        head = f"{m.type} {m.name}({', '.join(f'{p} {n}' for p, n in zip(m.params, names))})"
        if m.abstract:
            return [f"{words if not t.face else ''}{'abstract ' if not t.face else ''}{head};"]
        if t.face and not m.static and not m.private:
            words = "default "
        scope = dict(zip(names, m.params))
        if not m.static:
            scope["this"] = t.name
        self.limit = 99
        body = self.block(scope, 1, self.r.randint(0, 3))
        give = "return;" if m.type == "void" else f"return {self.value(m.type)};"
        if m.type != "void":
            body.append(f"return {self.expr(scope, m.type, 3)};")
        return [f"{words}{head} {{", f"    if (Main.fuel-- <= 0) {give}", *("    " + l for l in body), "}"]

    def has_face(self, t, m):
        return True

    def declare(self, t):
        r = self.r
        self.here = t
        lines = []
        self.limit = t.index
        for f in t.fields:
            words = "" if t.face else ("private " if f.private else r.choice(["", "protected ", "public "])) + ("static " if f.static else "") + ("final " if f.final else "")
            scope = {} if f.static else {"this": t.name}
            value = f" = {self.expr({}, f.type, 2)}" if f.final or self.chance(0.1 if t.stores and not f.static else 0.6 if f.type in BASIC else 0.95) else ""
            lines.append(f"{words}{f.type} {f.name}{value};")
        if t.face:
            return lines + [l for m in t.methods for l in self.method(t, m)]
        if self.chance(0.05 if t.stores else 0.2):
            lines += [r.choice(["static {", "{"]), *("    " + l for l in self.block({}, 0, 2)), "}"]
        for params in t.ctors:
            names = [self.fresh("q") for _ in params]
            scope = dict(zip(names, params))
            self.limit = t.index
            up = []
            others = [c for c in t.ctors if len(c) < len(params)]
            if others and self.chance(0.4):
                up = [f"this({self.args(scope, others[0], 2)});"]
            elif t.sup:
                target = r.choice(t.sup.ctors)
                if target or self.chance(0.3):
                    up = [f"super({self.args(scope, target, 2)});"]
            scope["this"] = t.name
            stores = t.stores and params is t.ctors[-1]
            body = self.block(scope, 0, r.randint(0, 3) if not stores or self.chance(0.2) else 0)
            if stores:
                pairs = list(zip(names, t.stores))
                if self.chance(0.2):
                    r.shuffle(pairs)
                body = [f"{r.choice(['this.', ''])}{f.name} = {n};" for n, f in pairs] + body
                if self.chance(0.6):
                    up = [l for l in up if t.sup and () not in t.sup.ctors]
            lines += [f"{t.name}({', '.join(f'{p} {n}' for p, n in zip(params, names))}) {{", *("    " + l for l in up + body), "}"]
        for m in t.methods:
            lines += self.method(t, m)
        shown = [f.name for f in t.fields if f.type in BASIC + ["String", *BOXES]]
        if t.sup is None or self.chance(0.4):
            sup = " + super.toString()" if t.sup and self.chance(0.5) else ""
            lines += ["public String toString() {", f"    return Main.cut(\"{t.name}(\"{''.join(' + ' + n + ' + (char) 44' for n in shown)} + \")\"{sup});", "}"]
        if t.sup is None or self.chance(0.3):
            lines += ["public int hashCode() {", f"    return {t.index + 1}{''.join(' * 31 + ' + n for n in shown if any(f.name == n and f.type in ('int', 'char', 'byte') for f in t.fields))};", "}"]
        if self.chance(0.4):
            lines += ["public boolean equals(Object o) {", f"    return o instanceof {t.name} && ((Object) ({t.name}) o).hashCode() == hashCode();", "}"]
        return lines

    def text(self):
        r = self.r
        self.limit = 99
        self.here = None
        self.fixed = []
        self.shape()
        parts, inner = [], []
        for t in self.types:
            words = "" if t.face else ("abstract " if t.abstract else "final " if t.final else "")
            head = f"{words}{'interface' if t.face else 'class'} {t.name}"
            if t.sup:
                head += f" extends {t.sup.name}"
            if t.faces:
                head += (" extends " if t.face else " implements ") + ", ".join(f.name for f in t.faces)
            body = self.declare(t) + self.member_decls.get(t.name, [])
            lines = [head + " {", *("    " + l for l in body), "}"]
            if t.outer:
                inner += ["static " + lines[0], *lines[1:]]
            else:
                parts.append([self.outside(l) for l in lines])
        self.here, self.limit = None, 99
        body = self.block({"args": "String[]"} if self.chance(0.1) else {}, 2, r.randint(6, 14))
        inner += self.member_decls.get("Main", [])
        main = ["class Main {", "    static int fuel = 300;", *("    " + l for l in inner),
                "    static String cut(String s) {", "        return s.length() > 60 ? s.substring(s.length() - 40) : s;", "    }",
                "    static int over(int x) {", "        return 1;", "    }", "    static int over(char x) {", "        return 2;", "    }",
                "    static int over(Object x) {", "        return 3;", "    }", "    static int over(String x) {", "        return 4;", "    }",
                "    static int over(long x) {", "        return 5;", "    }", "    static int over(Integer x) {", "        return 6;", "    }",
                "    static int over(int... x) {", "        return x.length;", "    }",
                "    public static void main(String[] args) {", *("        " + l for l in body), "    }", "}"]
        parts.insert(r.randint(0, len(parts)), main)
        text = "\n".join("\n".join(p) for p in parts) + "\n"
        return self.mistake(text) if self.chance(MISTAKES) else text

    def mistake(self, text):
        """Changes one or two words, so that there is probably an error."""
        self.mistaken = True
        r = self.r
        words = re.findall(r'\s+|"[^"]*"|\'[^\']*\'|\w+|.', text)
        places = [i for i, w in enumerate(words) if not w.isspace()]
        for _ in range(r.choice([1, 1, 1, 2])):
            i, j = r.choice(places), r.choice(places)
            names = [k for k in places if re.match(r"[A-Za-z_\"']", words[k])]
            pick = r.random()
            if pick < 0.6:
                # A name for a name keeps the syntax right.
                words[r.choice(names)] = words[r.choice(names)]
            elif pick < 0.75:
                words[i] = ""
            elif pick < 0.9:
                words[i] = words[j]
            else:
                words[i] += " " + words[i]
        return "".join(words)

    def outside(self, line):
        """Outside of Main, its inner classes need its name."""
        for t in self.classes:
            if t.outer:
                line = re.sub(rf"(?<!Main\.)\b{t.name}\b", f"Main.{t.name}", line)
        return line


MISTAKES = float(sys.argv[3]) if len(sys.argv) > 3 else 0.3  # this share of the programs gets a mistake
programs.Program = Program
# Messages about null name the variables only with this option.
programs.OPTIONS = ("--javac", "-g")
if __name__ == "__main__":
    sys.exit(programs.main())
