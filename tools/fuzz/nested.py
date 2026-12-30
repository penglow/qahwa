#!/usr/bin/env python3
"""Write random programs with classes inside classes, methods and expressions, and compare what they do with the JDK.

    tools/fuzz/nested.py [seconds] [seed] [share of programs with a mistake]

It works like objects.py. There are few names, so fields, variables, methods and classes hide each other often.
"""
import re, sys
import objects, programs

VARS = ["a", "b", "c", "n", "x"]
NAMES = [c + d for d in ("", "1", "2", "3") for c in "ABCDEFGHIJKL"]
# Methods with one name always have the same types, so that they can replace each other.
METHODS = {"f": ("int", ("int",)), "g": ("int", ()), "h": ("String", ("String",)), "k": ("int", ("int", "String")), "s": ("String", ())}
HELPERS = """static int fuel = 200;
static String cut(String s) { return s != null && s.length() > 60 ? s.substring(s.length() - 40) : s; }
static class Cell<T> {
    T v;
    Cell(T v) { this.v = v; }
    T get() { return v; }
    class Reader { int z; T read() { z++; return v; } }
    Reader reader() { return new Reader() { T read() { z += 2; return super.read(); } }; }
}"""


UNCLEAR = "a field that two types have"


class Cls:
    def __init__(self, name, sup=None, face=False, abstract=False, outer=None, static=True, faces=()):
        self.name, self.sup, self.face, self.abstract = name, sup, face, abstract
        self.outer, self.static, self.faces = outer, static, list(faces)
        self.fields, self.methods, self.inner, self.ctors = {}, {}, [], [()]
        self.local = False
        self.waiting = []  # the fields whose initializers have not run, while the text of one is written

    def above(self):
        out = [self]
        for t in ([self.sup] if self.sup else []) + self.faces:
            out += [x for x in t.above() if x not in out]
        return out

    def owners(self, name):
        """The types whose field this name can mean; more than one is an error."""
        if name in self.fields:
            return {self}
        return set().union(*(t.owners(name) for t in ([self.sup] if self.sup else []) + self.faces))

    def field(self, name):
        """(type, static, final) of the field."""
        found = self.owners(name)
        return (UNCLEAR, True, True) if len(found) > 1 else next(iter(found)).fields[name] if found else None

    def missing(self):
        """The abstract methods that have no code."""
        out = []
        for m in METHODS:
            line, c = [], self
            while c:
                line.append(c)
                c = c.sup
            own = next((c.methods[m] for c in line if m in c.methods), None)
            faces = [t.methods[m] for t in self.above() if t.face and m in t.methods]
            if own == "abstract" or not own and faces and (len(faces) > 1 or faces == ["abstract"]):
                out.append(m)
        return out


class Level:
    """Code of a class, with the variables of the method."""

    def __init__(self, cls, static, up):
        self.cls, self.static, self.up = cls, static, up
        self.vars, self.classes, self.early, self.cut = {}, [], False, False  # name -> (type, can it change)

    def chain(self):
        level = self
        while level:
            yield level
            level = level.up


class Program(objects.Program):
    # ---- what names mean ----

    def variable(self, at, name):
        """(type, can it be assigned) of what `name` means here, or None."""
        blocked = False
        for i, level in enumerate(at.chain()):
            if name in level.vars:
                type, changes = level.vars[name]
                return None if changes and i or blocked or level.cut else (type, changes)
            if level.cls:
                found = level.cls.field(name)
                if found and name in level.cls.fields and level.cls.waiting and i == 0:
                    if name in level.cls.waiting:
                        return None
                if found:
                    type, static, final = found
                    return None if (blocked or level.static or level.early) and not static else (type, not final)
            blocked |= level.static
        return None

    def method(self, at, name):
        """Can this method be called without an object?"""
        blocked = False
        for level in at.chain():
            if level.cls and any(name in t.methods for t in level.cls.above()):
                return not (blocked or level.static or level.early)
            blocked |= level.static
        return False

    def named(self, at, name):
        for level in at.chain():
            for c in reversed(level.classes):
                if c.name == name:
                    return c
            if level.cls:
                if level.cls.name == name:
                    return level.cls
                for t in level.cls.above():
                    for c in t.inner:
                        if c.name == name:
                            return c
        return None

    def written(self, at, c):
        """The name of a class here, or None."""
        if isinstance(c, str):
            return c
        if self.named(at, c.name) is c:
            return c.name
        if c.outer and not c.local and c.outer.name and self.named(at, c.outer.name) is c.outer:
            return f"{c.outer.name}.{c.name}"
        return None

    def objects(self, at):
        """The objects that the code is in: (class, how to write it)."""
        out = []
        for i, level in enumerate(at.chain()):
            if level.static:
                break
            if level.cls and not level.early:
                if i == 0:
                    out.append((level.cls, "this"))
                elif level.cls.name and self.named(at, level.cls.name) is level.cls:
                    out.append((level.cls, f"{level.cls.name}.this"))
                else:
                    out.append((level.cls, None))
        return out

    def seen(self, at):
        out = []
        for level in at.chain():
            out += level.classes + ([level.cls] if level.cls and level.cls.name else [])
            if level.cls:
                out += [c for t in level.cls.above() for c in t.inner]
        out = list(dict.fromkeys(out))
        out += [c for o in list(out) for c in o.inner if c not in out]
        return [c for c in out if self.written(at, c)]

    def ready(self, at, c):
        """Can an object of `c` be made without naming its outer object?"""
        if c.local:
            # The code has to be in the method of the class, or below it, with an object if the class needs one.
            for level in at.chain():
                if c in level.classes:
                    return True
                if level.static or level.early:
                    return False
            return False
        for level in at.chain():
            if c.static:
                return True
            if level.static:
                return False
            if level.cls and c.outer in level.cls.above():
                return not level.early
        return c.static

    # ---- expressions ----

    def value(self, at, type, d=2):
        r = self.r
        if type == "int":
            return self.number(at, d)
        if type == "String":
            return self.string(at, d)
        return self.object(at, type, d)

    def names(self, at, type):
        out = []
        for v in VARS:
            found = self.variable(at, v)
            if found and (found[0] == type or isinstance(type, Cls) and isinstance(found[0], Cls) and type in found[0].above()):
                out.append(v)
        return out

    def through(self, at, d):
        """An object and its class."""
        r = self.r
        own = [(c, w) for c, w in self.objects(at) if w]
        if own and self.chance(0.4):
            return r.choice(own)
        pool = [(self.variable(at, v)[0], v) for v in VARS if self.variable(at, v) and isinstance(self.variable(at, v)[0], Cls)]
        if pool and self.chance(0.6):
            return r.choice(pool)
        classes = self.seen(at)
        if d > 0 and classes:
            c = r.choice(classes)
            return c, f"({self.object(at, c, d - 1)})"
        return r.choice(own) if own else (None, None)

    def member(self, at, type, d):
        """A field or a call through an object."""
        r = self.r
        c, text = self.through(at, d)
        if c is None:
            return None
        fields = [f for f in VARS if c.field(f) and c.field(f)[0] == type]
        methods = sorted({m for t in c.above() for m in t.methods if METHODS[m][0] == type})
        if text == "this" and c.sup and self.chance(0.3):
            text = "super"
            fields = [f for f in VARS if c.sup.field(f) and c.sup.field(f)[0] == type]
            methods = [m for m in methods if next((t.methods[m] for t in c.sup.above() if m in t.methods), "abstract") == "code"]
        if methods and (not fields or self.chance(0.6)):
            m = r.choice(methods)
            return f"{text}.{m}({self.args(at, METHODS[m][1], d - 1)})"
        return f"{text}.{r.choice(fields)}" if fields else None

    def args(self, at, types, d):
        return ", ".join(self.value(at, t, d) for t in types)

    def basic(self, at, type, d):
        """A name, a call or a member, or None."""
        names = self.names(at, type)
        if names and self.chance(0.5):
            return self.r.choice(names)
        calls = [m for m in METHODS if METHODS[m][0] == type and self.method(at, m)]
        if calls and self.chance(0.4) and d > 0:
            m = self.r.choice(calls)
            return f"{m}({self.args(at, METHODS[m][1], d - 1)})"
        return self.member(at, type, d) if d > 0 else (self.r.choice(names) if names else None)

    def number(self, at, d):
        r = self.r
        if self.chance(0.65):
            got = self.basic(at, "int", d)
            if got:
                return got
        if d <= 0 or self.chance(0.3):
            return str(r.randint(-3, 9))
        k = r.random()
        if k < 0.5:
            return f"({self.number(at, d - 1)} {r.choice(['+', '-', '*', '+', '/', '^'])} {self.number(at, d - 1)})"
        if k < 0.6:
            return f"({self.string(at, d - 1)}).length()"
        if k < 0.7:
            return f"({self.condition(at, d - 1)} ? {self.number(at, d - 1)} : {self.number(at, d - 1)})"
        if k < 0.8:
            names = [v for v in self.names(at, "int") if self.variable(at, v)[1]]
            if names:
                return r.choice(["{}++", "--{}", "({} += 2)", "({} = 5)"]).format(r.choice(names))
        if k < 0.9:
            return self.cell(at, "Integer", "int", d - 1)
        return str(r.randint(10, 99999))

    def cell(self, at, box, type, d):
        r = self.r
        v = self.value(at, type, d)
        inner = Level(Cls(None, None), False, at)
        inner.cls.name = None
        inner.cls.fields = {}
        code = lambda n: f"{{ {self.quick(inner, d)}return {self.value(inner, type, d)}; }}"
        k = r.random()
        if k < 0.25:
            return f"new Main.Cell<>({v}).new Reader().read()"
        if k < 0.5:
            return f"new Main.Cell<{box}>({v}).reader().read()"
        if k < 0.75:
            return f"new Main.Cell<>({v}) {{ {box} get() {code(0)} }}.get()"
        return f"new Main.Cell<{box}>({v}).new Reader() {{ {box} read() {code(0)} }}.read()"

    def quick(self, at, d):
        return f"System.out.println({self.string(at, d)}); " if self.chance(0.2) else ""

    def condition(self, at, d):
        r = self.r
        if self.chance(0.2):
            c, text = self.through(at, 0)
            classes = [k for k in self.seen(at) if c and c in k.above()]
            if classes and text != "this":
                return f"{text} instanceof {self.written(at, r.choice(classes))}"
        return f"{self.number(at, d)} {r.choice(['<', '>', '==', '!='])} {self.number(at, d)}"

    def string(self, at, d):
        r = self.r
        if self.chance(0.4):
            got = self.basic(at, "String", d)
            if got:
                return got
        if d <= 0 or self.chance(0.3):
            return r.choice(['"p"', '"qr"', '""'])
        k = r.random()
        if k < 0.5:
            return f"Main.cut({self.string(at, d - 1)} + {self.value(at, r.choice(['int', 'String']), d - 1)})"
        if k < 0.75:
            c, text = self.through(at, d - 1)
            if c:
                return f"{text}.getClass().{r.choice(['getName', 'getSimpleName'])}()"
        return self.cell(at, "String", "String", d - 1)

    def object(self, at, c, d):
        r = self.r
        pool = self.names(at, c) + [w for k, w in self.objects(at) if w and c in k.above()]
        if pool and self.chance(0.5 if d > 0 else 0.9):
            return r.choice(pool)
        name = self.written(at, c)
        below = [k for k in self.seen(at) if c in k.above() and self.written(at, k)]
        if not name:
            return r.choice(pool) if pool else "null"
        k = r.choice(below or [c])
        made = self.make(at, k, d - 1) if d > -2 else None
        if not made:
            return r.choice(pool) if pool else f"(({name}) null)"
        return f"(Main.fuel-- <= 0 ? null : {made})"

    def make(self, at, c, d):
        """`new` with or without a body, or None."""
        r = self.r
        start = ""
        if not self.ready(at, c):
            if c.local or c.static:
                return None
            pool = [w for k, w in self.objects(at) if w and c.outer in k.above()] + self.names(at, c.outer)
            if not pool:
                if d < 0 or not self.written(at, c.outer):
                    return None
                pool = [self.object(at, c.outer, d - 1)]
            start = r.choice(pool) + "."
        elif not c.static and not c.local and self.chance(0.2):
            pool = self.names(at, c.outer)
            if pool:
                start = r.choice(pool) + "."
        # After an object only the plain name can stand.
        name = c.name if start else self.written(at, c)
        types = r.choice(c.ctors)
        values = "" if c.face else self.args(at, types, min(d, 1))
        if not (c.face or c.abstract or self.chance(0.25) and d > -1):
            return f"{start}new {name}({values})"
        if self.deep > 3 and not (c.face or c.abstract):
            return f"{start}new {name}({values})"
        if self.deep > 5:
            return None
        body = Cls(None, None if c.face else c, faces=[c] if c.face else [])
        body.static = False
        text = " ".join(l.strip() for l in self.body(at, body, members=r.randint(0, 2)))
        return f"{start}new {name}({values}) {{ {text} }}"

    # ---- classes ----

    def sign(self, at, c, depth):
        """Chooses the members of a class."""
        r = self.r
        for v in r.sample(VARS, r.randint(0, 3)):
            type = r.choice(["int", "int", "String", None])
            if type is None:
                known = [k for k in self.seen(at) if not k.local or c.local or not c.name]
                type = r.choice(known) if known else "int"
                if type != "int" and self.written(Level(c, False, at), type) is None:
                    type = "int"
            static = c.face or self.chance(0.1)
            c.fields[v] = (type, static, c.face or self.chance(0.1))
        for m in r.sample(list(METHODS), r.randint(0, 3)):
            c.methods[m] = r.choice(["abstract", "abstract", "default"]) if c.face else "abstract" if c.abstract and self.chance(0.4) else "code"
        if not c.face and c.name:
            c.ctors = [tuple(r.choice(["int", "String"]) for _ in range(n)) for n in r.sample(range(4), r.choice([1, 1, 2]))]
        if not c.face and not c.abstract:
            for m in c.missing():
                c.methods[m] = "code"
        if depth > 0 and not c.face:
            for name in self.free(at, r.choice([0, 0, 1, 1, 2])):
                k = self.new_class(Level(c, False, at), name, c)
                c.inner.append(k)
                self.sign(Level(c, False, at), k, depth - 1)

    def free(self, at, count):
        """Names for new classes. Sometimes one that another class has, too."""
        fresh = [n for n in NAMES if n not in self.used]
        out = [n if self.chance(0.97) else self.r.choice(NAMES[:4]) for n in fresh[:count]]
        self.used |= set(out)
        return [n for n in dict.fromkeys(out) if not self.enclosing(at, n)]

    def enclosing(self, at, name):
        return any(l.cls and l.cls.name == name for l in at.chain())

    def new_class(self, at, name, outer, local=False):
        r = self.r
        face = self.chance(0.15)
        known = [k for k in self.seen(at) if k.name != name]
        c = Cls(name, face=face, abstract=not face and self.chance(0.15), outer=outer, static=face or not local and self.chance(0.2))
        c.local = local
        around = Level(None, c.static, at) if c.static else at
        # An inner class below its own outer class would need itself as the outer object.
        sups = [k for k in known if not k.face and self.ready(around, k) and (k.static or k.local or k.outer not in k.above())]
        faces = [k for k in known if k.face]
        if sups and not face and self.chance(0.5):
            c.sup = r.choice(sups)
        if faces and self.chance(0.4):
            c.faces = [r.choice(faces)]
        return c

    def local_type(self, name):
        """A record, enum or interface declared in a method, with a use that prints a value."""
        r = self.r
        k = r.randrange(3)
        if k == 0:
            a, s = r.randint(-5, 9), r.choice(['"a"', '"bc"', '"xyz"'])
            return [
                f"record {name}(int a, String b) {{ {name} {{ if (a < 0) a = -a; }} int sum() {{ return a + b.length(); }} }}",
                f"{name} v{name} = new {name}({a}, {s});",
                f"System.out.println(v{name} + \" \" + v{name}.sum() + \" \" + switch (v{name}) {{ case {name}(int a, String b) -> a + b.length(); }});",
            ]
        if k == 1:
            return [
                f"enum {name} {{ X(1), Y(2); final int n; {name}(int n) {{ this.n = n; }} int twice() {{ return n * 2; }} }}",
                f"{name} v{name} = {name}.Y;",
                f"System.out.println(v{name} + \" \" + v{name}.twice() + \" \" + switch (v{name}) {{ case X -> 1; case Y -> 2; }});",
            ]
        n = r.randint(1, 9)
        return [
            f"interface {name} {{ int value(); }}",
            f"{name} v{name} = new {name}() {{ public int value() {{ return {n}; }} }};",
            f"System.out.println(v{name}.value());",
        ]

    def member_type(self, name):
        """A record, enum or interface declared inside a named class, with a method that uses it."""
        r = self.r
        if r.randrange(3) == 0:
            a, s = r.randint(-5, 9), r.choice(['"a"', '"bc"'])
            return [f"record {name}(int a, String b) {{ {name} {{ if (a < 0) a = -a; }} int sum() {{ return a + b.length(); }} }}",
                    f"int use{name}() {{ {name} v = new {name}({a}, {s}); return switch (v) {{ case {name}(int a, String b) -> a + b.length(); }}; }}"]
        if r.randrange(2) == 0:
            return [f"enum {name} {{ A, B, C; int code() {{ return ordinal() + 1; }} }}",
                    f"int use{name}() {{ return {name}.C.code(); }}"]
        return [f"interface {name} {{ int value(); }}",
                f"int use{name}() {{ {name} v = new {name}() {{ public int value() {{ return {r.randint(1, 9)}; }} }}; return v.value(); }}"]

    def body(self, at, c, members=0):
        """The lines between the braces."""
        r = self.r
        self.deep += 1
        if not c.name:
            self.sign(at, c, 1 if self.chance(0.1) else 0)
            if len(c.fields) > members:
                c.fields = dict(list(c.fields.items())[:members])
        lines = []
        level = Level(c, False, at)
        c.waiting = list(c.fields)
        for v, (type, static, final) in list(c.fields.items()):
            here = Level(c, static, at)
            name = self.written(here, type)
            if not name:
                c.fields[v] = ("int", static, final)
                type, name = "int", "int"
            init = ""
            if final or self.chance(0.6):
                value = str(r.randint(0, 9)) if type == "int" and c.face else self.value(here, type, 1)
                # A field cannot be read before it is there, but through an object it can.
                init = f" = {value}"
            lines.append(f"{'' if c.face else 'static ' if static else ''}{'final ' if final and not c.face else ''}{name} {v}{init};")
            c.waiting.remove(v)
        if not c.face and self.chance(0.25):
            lines += ["{", *("    " + l for l in self.block(level, 1, 2)), "}"]
        if c.name and not c.face:
            for i, types in enumerate(c.ctors):
                lines += self.ctor(at, c, types, i)
        for m, kind in c.methods.items():
            result, types = METHODS[m]
            here = Level(c, False, at)
            params = r.sample(VARS, len(types))
            for p, t in zip(params, types):
                here.vars[p] = (t, self.chance(0.3))
            head = f"{result} {m}({', '.join(f'{t} {p}' for p, t in zip(params, types))})"
            if kind == "abstract":
                lines.append(f"{'' if c.face else 'public abstract '}{head};")
                continue
            lines += [f"{'default' if c.face else 'public'} {head} {{", f"    if (Main.fuel-- <= 0) return {'0' if result == 'int' else chr(34) * 2};"]
            lines += ["    " + l for l in self.block(here, r.choice([0, 0, 1, 2]), 2)]
            lines += [f"    return {self.value(here, result, 2)};", "}"]
        if c.name and not c.face and not c.local and self.chance(0.35):
            made = self.free(level, 1)
            if made:
                lines += self.member_type(made[0])
        for k in c.inner:
            lines += self.declare(level, k)
        self.deep -= 1
        return lines

    def ctor(self, at, c, types, i):
        r = self.r
        here = Level(c, False, at)
        params = r.sample(VARS, len(types))
        for p, t in zip(params, types):
            here.vars[p] = (t, self.chance(0.3))
        here.early = True
        lines = []
        if self.chance(0.15):
            lines += self.block(here, 1, 1)
        if i and self.chance(0.5):
            lines.append(f"this({self.args(here, c.ctors[0], 1)});")
        elif c.sup and (() not in c.sup.ctors or self.chance(0.5)):
            lines.append(f"super({self.args(here, r.choice(c.sup.ctors), 1)});")
        else:
            lines = []
        here.early = False
        lines += self.block(here, r.randint(0, 1), 1)
        return [f"{c.name}({', '.join(f'{t} {p}' for p, t in zip(params, types))}) {{", *("    " + l for l in lines), "}"]

    def declare(self, at, c):
        head = "interface " if c.face else "abstract class " if c.abstract else "class "
        if c.static and not c.face and not c.local:
            head = "static " + head
        head += c.name
        around = Level(at.cls, True, at.up) if c.static else at
        around.vars, around.classes, around.early, around.cut = at.vars, at.classes, at.early, c.static
        if c.sup:
            head += f" extends {self.written(at, c.sup) or c.sup.name}"
        if c.faces:
            head += f" {'extends' if c.face else 'implements'} {', '.join(self.written(at, f) or f.name for f in c.faces)}"
        return [head + " {", *("    " + l for l in self.body(around, c)), "}"]

    # ---- statements ----

    def block(self, at, count, d):
        r = self.r
        lines = []
        mine, classes = dict(at.vars), len(at.classes)
        for _ in range(count):
            lines += self.statement(at, d)
        at.vars = mine
        del at.classes[classes:]
        return lines

    def statement(self, at, d):
        r = self.r
        k = r.random()
        if k < 0.3:
            free = [v for v in VARS if v not in at.vars]
            if free:
                v = r.choice(free)
                known = self.seen(at)
                type = r.choice(["int", "String", None, None]) or (r.choice(known) if known else "int")
                at.vars[v] = (UNCLEAR, False)
                value = self.value(at, type, 2)
                at.vars[v] = (type, self.chance(0.3))
                name = self.written(at, type)
                if self.chance(0.15):
                    return [f"{name} {v};", f"{v} = {value};"] if not at.vars[v][1] else [f"{name} {v} = {value};"]
                return [f"{'var' if self.chance(0.1) and type == 'int' else name} {v} = {value};"]
        if k < 0.45:
            changes = [v for v in VARS if (self.variable(at, v) or (0, 0))[1]]
            if changes:
                v = r.choice(changes)
                return [f"{v} = {self.value(at, self.variable(at, v)[0], 2)};"]
        if k < 0.55 and d > 0:
            lines = [f"if ({self.condition(at, 1)}) {{", *("    " + l for l in self.block(at, r.randint(1, 2), d - 1)), "}"]
            if self.chance(0.3):
                lines[-1:] = ["} else {", *("    " + l for l in self.block(at, 1, d - 1)), "}"]
            return lines
        if k < 0.62 and d > 0:
            free = [v for v in VARS if v not in at.vars]
            if free:
                v = r.choice(free)
                old = dict(at.vars)
                at.vars[v] = ("int", True)
                inside = self.block(at, r.randint(1, 2), d - 1)
                at.vars = old
                i = self.fresh("i")
                return [f"for (int {i} = 0; {i} < 2; {i}++) {{", f"    int {v} = {i};", *("    " + l for l in inside), "}"]
        if k < 0.8 and self.deep < 4:
            names = [n for n in self.free(at, 1) if not any(c.name == n for c in at.classes)]
            if names:
                c = self.new_class(at, names[0], None, local=True)
                at.classes.append(c)
                self.sign(at, c, 1 if self.chance(0.3) else 0)
                return self.declare(at, c)
        if k < 0.88 and self.deep < 4:
            names = self.free(at, 1)
            if names:
                return self.local_type(names[0])
        return [f"System.out.println({self.value(at, r.choice(['int', 'String']), 2)});"]

    def text(self):
        r = self.r
        self.deep, self.used = 0, set()
        main = Cls("Main")
        top = Level(main, True, None)
        parts = []
        inside = Level(main, False, None)
        for name in self.free(inside, r.randint(2, 3)):
            c = self.new_class(inside, name, main)
            main.inner.append(c)
            self.sign(inside, c, 2)
        for v in r.sample(VARS, r.randint(0, 2)):
            main.fields[v] = ("int", self.chance(0.5), False)
        lines = [f"{'static ' if s else ''}int {v} = {r.randint(1, 9)};" for v, (_, s, _) in main.fields.items()]
        for c in main.inner:
            lines += self.declare(inside, c)
        lines += ["public static void main(String[] args) {"]
        for _ in range(r.randint(4, 9)):
            lines += ["    " + l for l in self.statement(top, 2)]
        lines += ["}", *HELPERS.splitlines()]
        text = "\n".join(["class Main {", *("    " + l for l in lines), "}"]) + "\n"
        return self.mistake(text) if self.chance(objects.MISTAKES) else text


programs.Program = Program
if __name__ == "__main__":
    sys.exit(programs.main())
