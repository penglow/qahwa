#!/usr/bin/env python3
"""Write random programs with enums, records, sealed types and patterns, and compare them with the JDK.

    tools/fuzz/patterns.py [seconds] [seed] [share of programs with a mistake]

It works like programs.py. Every program uses records, enums, sealed families, switches in both forms,
record patterns, guards, null cases, instanceof patterns, and collections of records. A mistaken program
gets one or two errors taken from the rules of enums, records, sealed types and patterns.
"""
import random, re, sys
import programs

BATCH = 100
KEEP = programs.ROOT / "target/patterns"
CIRCLE = "    record Circle(int r) implements Shape { Circle { if (r < 0) r = -r; } public int size() { return r; } }"
RECT = """    record Rect(int w, int h) implements Shape, Width {
        static int made; static { made = 10; }
        Rect { if (w < 0) throw new IllegalArgumentException("neg w " + w); made++; }
        public int w() { accessW++; return w; }
        public int h() { if (h == 13) throw new IllegalStateException("h13"); return h; }
        public int size() { return w * h; } static int twice(int x) { return x * 2; }
    }"""
KIND = """    enum Kind implements Shape {
        SMALL(1) { public String label() { return "small"; } public int size() { return n; } },
        MID(2) { public String label() { return "mid"; } public int size() { return n; } },
        BIG(3) { public String label() { return "big" + n; } public int size() { return n * 2; } };
        static int TOTAL = 2; final int n;
        Kind(int n) { this.n = n; } static String names() { return values().length + ":" + valueOf("SMALL").name() + ":" + TOTAL; }
        public String label() { return "kind"; } public abstract int size();
    }"""
WRAP = """    record Wrap(int id, Object inner) {}
    record Inner(String name, Object leaf) {}
    record LeafVal(int x, int y) { LeafVal(int x, int y) { this.x = x; this.y = y; } }
    record Cell<T>(T value) {}"""
HOLDER = """    static final class Holder { final String value; final int count; Holder(Object o) { this.value = switch (o) { case null -> "null"; case String s -> "s:" + s; case Integer i -> "i:" + i; default -> "?"; }; int n = 0; switch (value) { case "null" -> n = 1; default -> n = 2; } this.count = n; } }"""
LAMBDA = """    static final java.util.function.Function<Object, String> LAMBDA = x -> switch (x) { case null -> "lambda-null"; case String s when s.isEmpty() -> "empty"; case String s -> "ls:" + s; case Integer i -> "li:" + i; case Wrap w -> "lw:" + w.id(); default -> "lo"; };"""
KIND_SWITCH = """    static String kindSwitch(Kind k) { return switch (k) { case null -> "none"; case Kind.SMALL -> "small:" + k.n; case Kind.MID -> "mid:" + k.n; case Kind.BIG -> "big:" + k.label(); }; }"""
SHAPE_SWITCH = """    static String shapeSwitch(Shape s) { return switch (s) { case Circle(int r) when r > 6 -> "circle-big:" + r; case Circle c -> "circle:" + c.r(); case Rect(int w, int h) when w * h > 12 -> "rect-big:" + w + "x" + h; case Rect r -> "rect:" + r.w() + "x" + r.h(); case Dot d when d.n > threshold() -> "dot-big:" + d.n; case Dot d -> "dot:" + d.n; case Kind k -> "kind:" + k.label(); }; }"""
OBJECT_SWITCH = """    static String objectSwitch(Object o) { return switch (o) { case null -> "null"; case String s when s.length() > 2 -> "long:" + s; case String s -> "str:" + s; case Integer i when i > 10 -> "big:" + i; case Integer i -> "int:" + i; case Circle _, Rect _ -> "shapes"; case Cell(var x) -> "cell:" + x; case Wrap(var id, Inner(var name, var leaf)) -> "open:" + id + ":" + name + ":" + leaf; case Wrap w -> "wrap:" + w.id(); default -> "other:" + o; }; }"""
WRAP_SWITCH = """    static String wrapSwitch(Object o) { return switch (o) { case null -> "null"; case Wrap(int id, Inner(String name, LeafVal(int x, int y))) when x + y > 3 -> "full-big:" + id + ":" + name + ":" + x + ":" + y; case Wrap(int id, Inner(String name, LeafVal(int x, int y))) when x + y == 3 -> "full3:" + id + ":" + name + ":" + x + ":" + y; case Wrap(_, Inner(_, LeafVal(var x, _))) -> "deep-x:" + x; case Wrap(var id, Inner(var name, var leaf)) -> "open:" + id + ":" + name + ":" + leaf; case Wrap(var id, _) -> "any:" + id; default -> "not-wrap:" + o; }; }"""
STRING_SWITCH = """    static String stringSwitch(String s) { return switch (s) { case null -> "null"; case "a", "b" -> "ab"; case "abc" -> { yield "yielded"; } default -> "other:" + s; }; }"""
GRADE = """    static int grade(String s) { return switch (s) { case null: yield -1; case "z": System.out.println("fall-z"); case "y": yield 7; case "a": case "b": yield 2; default: yield 0; }; }"""
BOX_SWITCH = """    static String boxSwitch(Integer n) { return switch (n) { case null -> "null"; case 1, 2 -> "small"; case Integer i when i > 100 -> "huge:" + i; case Integer i -> "int:" + i; }; }"""
FALL = """    static String fall(Object o) { String out = ""; switch (o) { case String s: out += "s" + s.length(); case Integer _: out += "i"; break; case null: out += "n"; break; default: out += "d"; } return out; }"""
SHAPE_STMT = """    static String shapeStmt(Shape s) { String out = "?"; switch (s) { case Circle c when c.r() > 6 -> out = "big-circle"; case Circle c -> out = "circle" + c.r(); case Rect r -> out = "rect" + r.w(); case Dot d -> out = "dot" + d.n; case Kind k -> out = "kind" + k.label(); } return out; }"""
LOOP = """    static int loop(Object[] values) { int total = 0; for (Object v : values) { total += switch (v) { case null -> 0; case String s -> s.length(); case Integer i -> i; case Circle c -> c.r(); case Rect r -> r.w() + r.h(); case Dot d -> d.n; case Kind k -> k.n; case Wrap w -> w.id(); default -> 1; }; if (--fuel <= 0) break; } return total; }"""
CHECK = """    static String check(Object value) { if (!(value instanceof Wrap(var id, Inner(var name, _)))) return "not-wrap:" + value; if (name != null && name.length() > 1) return "named:" + id + ":" + name; return "wrap:" + id + ":" + name; }
    static int stringCheck(Object value) { if (!(value instanceof String s)) return -1; return s.length(); }"""
POSITIVE = """    static boolean positive(Object o) { return !(o instanceof Integer i) || i > 0; }
    static boolean small(Object o) { return o instanceof String s && s.length() < 3; }"""
COLLECTIONS = """    static void collections() { Rect a = new Rect(2, 3), b = new Rect(2, 3), c = new Rect(4, 5); HashMap<Rect, String> map = new HashMap<>(); map.put(a, "first"); map.put(b, "second"); map.put(c, "third");
        System.out.println("mapSize=" + map.size() + " get=" + map.get(new Rect(2, 3)) + " map=" + map); List<Rect> list = new ArrayList<>(List.of(c, a, new Rect(1, 9), b)); Collections.sort(list, Comparator.comparingInt(Rect::w).thenComparingInt(Rect::h)); System.out.println("sorted=" + list); System.out.println("eq=" + a.equals(b) + " hash=" + (a.hashCode() == b.hashCode()) + " str=" + a); }"""
GENERIC = """    sealed interface G<T> permits GA, GB, GC {}
    static final class GA implements G<String> {} static final class GB implements G<Integer> {}
    record GC<X>(X value) implements G<X> {}
    static String gSwitch(G<?> g) { return switch (g) { case GA a -> "GA"; case GB b -> "GB"; case GC(var x) -> "GC:" + x; }; }
    static String gsSwitch(G<String> g) { return switch (g) { case GA a -> "GA"; case GC(var x) -> "GCs:" + x; }; }"""
NODE = """    static sealed abstract class Node permits Leaf, Branch { abstract int total(); }
    static final class Leaf extends Node { final int v; Leaf(int v) { this.v = v; } int total() { return v; } }
    static sealed abstract class Branch extends Node permits Pair { final Node left; final Node right; Branch(Node left, Node right) { this.left = left; this.right = right; } }
    static final class Pair extends Branch { Pair(Node left, Node right) { super(left, right); } int total() { return left.total() + right.total(); } }
    static String nodeSwitch(Node n) { return switch (n) { case Leaf l -> "leaf:" + l.total(); case Pair p -> "pair:" + p.total(); }; }"""

def sub1(pattern, replacement, text, flags=0):
    new, n = re.subn(pattern, replacement, text, count=1, flags=flags)
    return new if n else None


def insert_before(anchor, extra, text):
    if anchor not in text:
        return None
    return text.replace(anchor, extra + anchor, 1)


# ---- mistakes: one local change each, taken from the rules of the four RULES.md files ----

def m_sealed_missing_permit(t):
    m = re.search(r"sealed interface Shape(?: permits ([A-Za-z, ]+))? \{", t)
    if not m:
        return None
    names = [x.strip() for x in m.group(1).split(",")] if m.group(1) else ["Circle", "Rect", "Dot", "Kind"]
    names = [n for n in names if n != "Kind"]
    return t[:m.start()] + f"sealed interface Shape permits {', '.join(names)} {{" + t[m.end():]


def m_sealed_duplicate_permit(t):
    m = re.search(r"sealed interface Shape(?: permits ([A-Za-z, ]+))? \{", t)
    if not m:
        return None
    names = [x.strip() for x in m.group(1).split(",")] if m.group(1) else ["Circle", "Rect", "Dot", "Kind"]
    return t[:m.start()] + f"sealed interface Shape permits {', '.join(names + ['Dot'])} {{" + t[m.end():]


def m_sealed_permit_not_subtype(t):
    m = re.search(r"sealed interface Shape(?: permits ([A-Za-z, ]+))? \{", t)
    if not m:
        return None
    names = [x.strip() for x in m.group(1).split(",")] if m.group(1) else ["Circle", "Rect", "Dot", "Kind"]
    return t[:m.start()] + f"sealed interface Shape permits {', '.join(names + ['String'])} {{" + t[m.end():]


def m_permits_without_sealed(t):
    return sub1(r"sealed interface Shape(?: permits [A-Za-z, ]+)? \{", "interface Shape permits Circle, Rect, Dot, Kind {", t)


def m_sealed_final(t):
    return sub1(r"sealed interface Shape", "final sealed interface Shape", t)


def m_permitted_without_modifier(t):
    return sub1(r"static final class Dot implements Shape", "static class Dot implements Shape", t)


def m_non_sealed_no_parent(t):
    return insert_before("class Main {", "non-sealed class Free {}\n", t)


def m_sealed_no_subclasses(t):
    return insert_before("class Main {", "sealed interface Lonely {}\n", t)


def m_enum_duplicate_constant(t):
    return sub1(r"(        SMALL\(1\) \{[^\n]*\},\n)", "\\1        SMALL(1) { public String label() { return \"small\"; } public int size() { return n; } },\n", t)


def m_enum_public_constructor(t):
    return sub1(r"        Kind\(int n\) \{ this\.n = n; \}", "        public Kind(int n) { this.n = n; }", t)


def m_enum_super_call(t):
    return sub1(r"        Kind\(int n\) \{ this\.n = n; \}", "        Kind(int n) { super(); this.n = n; }", t)


def m_enum_static_ref(t):
    return sub1(r"        Kind\(int n\) \{ this\.n = n; \}", "        Kind(int n) { this.n = n + TOTAL; }", t)


def m_enum_finalize(t):
    return insert_before("        public String label() { return \"kind\"; }", "        protected void finalize() { }\n", t)


def m_enum_override_ordinal(t):
    return insert_before("        public String label() { return \"kind\"; }", "        public int ordinal() { return 1; }\n", t)


def m_enum_instantiate(t):
    return insert_before("        Shape[] shapes", "        Kind invented = new Kind(1); System.out.println(invented);\n", t)


def m_enum_missing_case(t):
    return sub1(r"case Kind\.SMALL -> \"small:\" \+ k\.n;\s*", "", t)


def m_enum_wrong_case_type(t):
    return sub1(r"case Kind\.SMALL ->", 'case "SMALL" ->', t)


def m_enum_duplicate_values(t):
    return insert_before("        public String label() { return \"kind\"; }", "        public static Kind[] values() { return null; }\n", t)


def m_enum_duplicate_valueof(t):
    return insert_before("        public String label() { return \"kind\"; }", "        public static Kind valueOf(String s) { return null; }\n", t)


def m_enum_generic(t):
    return sub1(r"enum Kind implements Shape", "enum Kind<T> implements Shape", t)


def m_enum_missing_impl(t):
    return sub1(r"        SMALL\(1\) \{ public String label\(\) \{ return \"small\"; \} public int size\(\) \{ return n; \} \}", "        SMALL(1) { public String label() { return \"small\"; } }", t)


def m_record_instance_field(t):
    return sub1(r"record Inner\(String name, Object leaf\) \{\}", "record Inner(String name, Object leaf) { int extra = 1; }", t)


def m_record_instance_init(t):
    return sub1(r"record Inner\(String name, Object leaf\) \{\}", "record Inner(String name, Object leaf) { { System.out.println(name); } }", t)


def m_record_compact_return(t):
    return sub1(r"Circle \{ if \(r < 0\) r = -r; \}", "Circle { return; }", t)


def m_record_compact_this_assign(t):
    return sub1(r"Circle \{ if \(r < 0\) r = -r; \}", "Circle { this.r = r; }", t)


def m_record_compact_this_call(t):
    return sub1(r"Circle \{ if \(r < 0\) r = -r; \}", "Circle { this(r); }", t)


def m_record_canonical_param(t):
    return sub1(r"LeafVal\(int x, int y\) \{ this\.x = x; this\.y = y; \}", "LeafVal(int a, int y) { this.x = a; this.y = y; }", t)


def m_record_canonical_super(t):
    return sub1(r"LeafVal\(int x, int y\) \{ this\.x = x; this\.y = y; \}", "LeafVal(int x, int y) { super(); this.x = x; this.y = y; }", t)


def m_record_canonical_throws(t):
    return sub1(r"LeafVal\(int x, int y\) \{ this\.x = x;", "LeafVal(int x, int y) throws RuntimeException { this.x = x;", t)


def m_record_noncanonical_no_this(t):
    return sub1(r"(record LeafVal\(int x, int y\) \{ LeafVal\(int x, int y\) \{ this\.x = x; this\.y = y; \}) \}", r"\1 LeafVal(int a) { this.x = a; this.y = 0; } }", t)


def m_record_missing_assignment(t):
    return sub1(r"LeafVal\(int x, int y\) \{ this\.x = x; this\.y = y; \}", "LeafVal(int x, int y) { this.x = x; }", t)


def m_record_double_assignment(t):
    return sub1(r"LeafVal\(int x, int y\) \{ this\.x = x; this\.y = y; \}", "LeafVal(int x, int y) { this.x = x; this.x = x; this.y = y; }", t)


def m_record_accessor_return(t):
    return sub1(r"record Circle\(int r\) implements Shape \{", "record Circle(int r) implements Shape { public long r() { return r; }", t)


def m_record_accessor_static(t):
    return sub1(r"record Circle\(int r\) implements Shape \{", "record Circle(int r) implements Shape { public static int r() { return 1; }", t)


def m_record_accessor_private(t):
    return sub1(r"record Circle\(int r\) implements Shape \{", "record Circle(int r) implements Shape { int r() { return r; }", t)


def m_record_accessor_throws(t):
    return sub1(r"record Circle\(int r\) implements Shape \{", "record Circle(int r) implements Shape { public int r() throws RuntimeException { return r; }", t)


def m_record_component_forbidden(t):
    return sub1(r"record Inner\(String name, Object leaf\)", "record Inner(String toString, Object leaf)", t)


def m_record_component_duplicate(t):
    return sub1(r"record Inner\(String name, Object leaf\)", "record Inner(String name, Object name)", t)


def m_record_component_modifier(t):
    return sub1(r"record Inner\(String name, Object leaf\)", "record Inner(final String name, Object leaf)", t)


def m_record_component_var(t):
    return sub1(r"record Inner\(String name, Object leaf\)", "record Inner(var name, Object leaf)", t)


def m_record_extends(t):
    return sub1(r"record Inner\(String name, Object leaf\) \{\}", "record Inner(String name, Object leaf) extends Object {}", t)


def m_record_missing_header(t):
    return sub1(r"record Inner\(String name, Object leaf\)", "record Inner", t)


def m_pattern_arity_more(t):
    return sub1(r"LeafVal\(int x, int y\)\)\) when x \+ y > 3", "LeafVal(int x, int y, int z))) when x + y > 3", t)


def m_pattern_arity_less(t):
    return sub1(r"LeafVal\(int x, int y\)\)\) when x \+ y > 3", "LeafVal(int x))) when x + y > 3", t)


def m_pattern_duplicate_var(t):
    return sub1(r"Wrap\(var id, Inner\(var name, var leaf\)\)", "Wrap(var id, Inner(var id, var leaf))", t)


def m_pattern_non_record(t):
    return sub1(r"Wrap\(var id, Inner\(var name, var leaf\)\)", "Wrap(var id, String(var name, var leaf))", t)


def m_pattern_top_var(t):
    return sub1(r"case Dot d -> \"dot:\" \+ d\.n;", 'case var d -> "dot:" + d.n;', t)


def m_pattern_incompatible_component(t):
    return sub1(r"Wrap\(var id, Inner\(var name, var leaf\)\)", "Wrap(var id, Inner(Integer name, var leaf))", t)


def m_switch_missing_shape_case(t):
    return sub1(r"case Kind k -> \"kind:\" \+ k\.label\(\);\s*", "", t)


def m_switch_missing_stmt_case(t):
    return sub1(r"case Kind k -> out = \"kind\" \+ k\.label\(\);\s*", "", t)


def m_switch_dominated_pattern(t):
    return sub1(r"default -> \"other:\" \+ o;", 'case Number n -> "num:" + n; case Integer n -> "dup:" + n; default -> "other:" + o;', t)


def m_switch_dominated_constant(t):
    return sub1(r'case Integer i when i > 100 -> "huge:" \+ i; case Integer i -> "int:" \+ i;', 'case Integer i when i > 100 -> "huge:" + i; case Integer i -> "int:" + i; case 5 -> "late";', t)


def m_switch_default_after_pattern(t):
    return sub1(r'case Integer i when i > 100 -> "huge:" \+ i; case Integer i -> "int:" \+ i;', 'case Integer i when i > 100 -> "huge:" + i; case Integer i -> "int:" + i; default -> "d";', t)


def m_switch_duplicate_constant(t):
    return sub1(r"case \"abc\" -> \{ yield \"yielded\"; \}", "case \"a\" -> { yield \"yielded\"; }", t)


def m_switch_duplicate_default(t):
    return sub1(r"default -> \"other:\" \+ s;", "default -> \"other\"; default -> \"two\";", t)


def m_switch_two_null(t):
    return sub1(r"case null -> \"null\";\s*case String s when", 'case null -> "null"; case null -> "again"; case String s when', t)


def m_switch_null_other(t):
    return sub1(r"case null -> \"null\";\s*case String s when", 'case null, String s -> "bad"; case String s when', t)


def m_switch_null_guard(t):
    return sub1(r"case null -> \"null\";\s*case String s when", 'case null when true -> "null"; case String s when', t)


def m_switch_guard_not_boolean(t):
    return sub1(r"when s\.length\(\) > 2", "when s.length()", t)


def m_switch_guard_assigns(t):
    return sub1(r"when s\.length\(\) > 2", "when (guards = 1) > 0", t)


def m_switch_guard_constant_false(t):
    return sub1(r"when s\.length\(\) > 2", "when false", t)


def m_switch_when_true_dominates(t):
    return sub1(r"when s\.length\(\) > 2", "when true", t)


def m_switch_statement_rule_expr(t):
    return sub1(r"case Dot d -> out = \"dot\" \+ d\.n;", "case Dot d -> 1 + 2;", t)


def m_switch_rule_block_normal(t):
    return sub1(r"case \"abc\" -> \{ yield \"yielded\"; \}", "case \"abc\" -> { int q = 1; }", t)


def m_switch_yield_outside(t):
    return sub1(r"case null: out \+= \"n\"; break;", 'case null: yield 1;', t)


def m_switch_break_in_expr(t):
    return sub1(r"case \"a\": case \"b\": yield 2;", 'case "a": case "b": break;', t)


def m_switch_fall_into_pattern(t):
    return sub1(r"case Integer _: out \+= \"i\"; break;", 'case Integer i: out += "i"; break;', t)


def m_switch_multi_pattern_var(t):
    return sub1(r"case Circle _, Rect _ -> \"shapes\";", 'case Circle c, Rect _ -> "shapes";', t)


def m_switch_multi_pattern_dominated(t):
    return sub1(r"case Circle _, Rect _ -> \"shapes\";", 'case Shape _, Circle _ -> "shapes";', t)


def m_switch_pattern_incompatible(t):
    return sub1(r"case Dot d -> \"dot:\" \+ d\.n;", 'case String x -> "dot:" + x;', t)


def m_switch_unconditional_dup(t):
    return sub1(r"case String s -> \"str:\" \+ s;", 'case String s -> "str:" + s; case String t -> "dup:" + t;', t)


def m_switch_broad_record_dominates(t):
    return sub1(r"case null -> \"null\";\s*case Wrap\(int id", 'case null -> "null"; case Wrap(var wid, _) -> "broad:" + wid; case Wrap(int id', t)


def m_instanceof_bad_type(t):
    return insert_before("    public static void main(String[] args) {", "    static boolean bad() { return \"x\" instanceof Integer; }\n", t)


def m_instanceof_var_scope(t):
    return sub1(r"if \(!\(value instanceof Wrap\(var id, Inner\(var name, _\)\)\)\) return \"not-wrap:\" \+ value;", 'if (!(value instanceof Wrap(var id, Inner(var name, _)))) { System.out.println("no"); }', t)


def m_instanceof_shadow(t):
    return sub1(r"value instanceof String s", "value instanceof String value", t)


def m_pattern_instanceof_arity(t):
    return sub1(r"value instanceof Wrap\(var id, Inner\(var name, _\)\)", "value instanceof Wrap(var id)", t)


MISTAKES = [
    ("sealed_missing_permit", m_sealed_missing_permit), ("sealed_duplicate_permit", m_sealed_duplicate_permit),
    ("sealed_permit_not_subtype", m_sealed_permit_not_subtype), ("permits_without_sealed", m_permits_without_sealed),
    ("sealed_final", m_sealed_final), ("permitted_without_modifier", m_permitted_without_modifier),
    ("non_sealed_no_parent", m_non_sealed_no_parent), ("sealed_no_subclasses", m_sealed_no_subclasses),
    ("enum_duplicate_constant", m_enum_duplicate_constant), ("enum_public_constructor", m_enum_public_constructor),
    ("enum_super_call", m_enum_super_call), ("enum_static_ref", m_enum_static_ref), ("enum_finalize", m_enum_finalize),
    ("enum_override_ordinal", m_enum_override_ordinal), ("enum_instantiate", m_enum_instantiate),
    ("enum_missing_case", m_enum_missing_case), ("enum_wrong_case_type", m_enum_wrong_case_type),
    ("enum_duplicate_values", m_enum_duplicate_values), ("enum_duplicate_valueof", m_enum_duplicate_valueof),
    ("enum_generic", m_enum_generic), ("enum_missing_impl", m_enum_missing_impl),
    ("record_instance_field", m_record_instance_field), ("record_instance_init", m_record_instance_init),
    ("record_compact_return", m_record_compact_return), ("record_compact_this_assign", m_record_compact_this_assign),
    ("record_compact_this_call", m_record_compact_this_call), ("record_canonical_param", m_record_canonical_param),
    ("record_canonical_super", m_record_canonical_super), ("record_canonical_throws", m_record_canonical_throws),
    ("record_noncanonical_no_this", m_record_noncanonical_no_this), ("record_missing_assignment", m_record_missing_assignment),
    ("record_double_assignment", m_record_double_assignment), ("record_accessor_return", m_record_accessor_return),
    ("record_accessor_static", m_record_accessor_static), ("record_accessor_private", m_record_accessor_private),
    ("record_accessor_throws", m_record_accessor_throws), ("record_component_forbidden", m_record_component_forbidden),
    ("record_component_duplicate", m_record_component_duplicate), ("record_component_modifier", m_record_component_modifier),
    ("record_component_var", m_record_component_var), ("record_extends", m_record_extends),
    ("record_missing_header", m_record_missing_header), ("pattern_arity_more", m_pattern_arity_more),
    ("pattern_arity_less", m_pattern_arity_less), ("pattern_duplicate_var", m_pattern_duplicate_var),
    ("pattern_non_record", m_pattern_non_record), ("pattern_top_var", m_pattern_top_var),
    ("pattern_incompatible_component", m_pattern_incompatible_component), ("switch_missing_shape_case", m_switch_missing_shape_case),
    ("switch_missing_stmt_case", m_switch_missing_stmt_case), ("switch_dominated_pattern", m_switch_dominated_pattern),
    ("switch_dominated_constant", m_switch_dominated_constant), ("switch_default_after_pattern", m_switch_default_after_pattern),
    ("switch_duplicate_constant", m_switch_duplicate_constant), ("switch_duplicate_default", m_switch_duplicate_default),
    ("switch_two_null", m_switch_two_null), ("switch_null_other", m_switch_null_other), ("switch_null_guard", m_switch_null_guard),
    ("switch_guard_not_boolean", m_switch_guard_not_boolean), ("switch_guard_assigns", m_switch_guard_assigns),
    ("switch_guard_constant_false", m_switch_guard_constant_false), ("switch_when_true_dominates", m_switch_when_true_dominates),
    ("switch_statement_rule_expr", m_switch_statement_rule_expr), ("switch_rule_block_normal", m_switch_rule_block_normal),
    ("switch_yield_outside", m_switch_yield_outside), ("switch_break_in_expr", m_switch_break_in_expr),
    ("switch_fall_into_pattern", m_switch_fall_into_pattern), ("switch_multi_pattern_var", m_switch_multi_pattern_var),
    ("switch_multi_pattern_dominated", m_switch_multi_pattern_dominated), ("switch_pattern_incompatible", m_switch_pattern_incompatible),
    ("switch_unconditional_dup", m_switch_unconditional_dup), ("switch_broad_record_dominates", m_switch_broad_record_dominates),
    ("instanceof_bad_type", m_instanceof_bad_type), ("instanceof_var_scope", m_instanceof_var_scope),
    ("instanceof_shadow", m_instanceof_shadow), ("pattern_instanceof_arity", m_pattern_instanceof_arity),
]


class Program:
    expected = ()
    mistaken = False

    def __init__(self, seed):
        self.r = random.Random(seed)
        self.mistakes = []

    def chance(self, p):
        return self.r.random() < p

    def valid_source(self):
        r = self.r
        explicit = self.chance(0.6)
        generic = self.chance(0.65)
        node = self.chance(0.7)
        init_word = r.choice(["abc", "xy", "z"])
        thr = r.randint(4, 6)
        a, b, c, d, e = r.randint(7, 9), r.randint(1, 3), r.randint(1, 3), r.randint(4, 6), r.randint(3, 5)
        while d * e <= 12:
            e += 1
        dot_big, dot_small = thr + r.randint(1, 3), r.randint(1, thr)
        lines = [
            "import java.util.*;",
            "class Main {",
            "    static int fuel = 400, guards = 0, accessW = 0;",
            f'    static final String INIT = switch ("{init_word}") {{ case "{init_word}" -> "init-{init_word}"; default -> "init-other"; }};',
            "    sealed interface Shape" + (" permits Circle, Rect, Dot, Kind" if explicit else "") + " { int size(); }",
            CIRCLE,
            "    interface Width { int w(); default String widthText() { return \"w=\" + w(); } }",
            "    static final class Dot implements Shape { final int n; Dot(int n) { this.n = n; } public int size() { return n; } public String toString() { return \"Dot(\" + n + \")\"; } }",
            RECT,
            KIND,
            WRAP,
            HOLDER,
            LAMBDA,
            f"    static int threshold() {{ guards++; return {thr}; }}",
            "    static int pick(String s) { return s.length() + guards; }",
            KIND_SWITCH,
            SHAPE_SWITCH,
            OBJECT_SWITCH,
            WRAP_SWITCH,
            STRING_SWITCH,
            GRADE,
            BOX_SWITCH,
            '    static String nullDefault(Object o) { return switch (o) { case null, default -> "nd:" + o; }; }',
            FALL,
            SHAPE_STMT,
            LOOP,
            CHECK,
            POSITIVE,
            COLLECTIONS,
        ]
        if generic:
            lines.append(GENERIC)
        if node:
            lines.append(NODE)
        body = [
            f"        Shape[] shapes = {{ new Circle(-{a}), new Rect({b}, {c}), new Rect({d}, {e}), new Dot({dot_big}), new Dot({dot_small}), Kind.SMALL, Kind.BIG }};",
            "        for (Shape s : shapes) System.out.println(\"shape=\" + s + \" sw=\" + shapeSwitch(s) + \" stmt=\" + shapeStmt(s));",
            f'        Object[] objects = {{ null, "ab", "longer", 4, 120, new Circle(2), new Rect(2, 3), new Cell<>("c"), new Cell<>(5), new Cell<>(null), new Wrap(1, null), new Wrap(2, new Inner(null, null)), new Wrap(3, new Inner("n", new LeafVal(4, 5))), new Wrap(5, new Inner("m", new LeafVal(1, 2))), new Wrap(6, new Inner("p", new LeafVal(0, 1))), new Wrap(7, new Inner(null, new LeafVal(8, 9))), new Wrap(8, new Inner("s", null)), new Wrap(9, "not-inner"), new Dot(6) }};',
            "        for (Object o : objects) System.out.println(\"obj=\" + o + \" os=\" + objectSwitch(o) + \" ws=\" + wrapSwitch(o) + \" nd=\" + nullDefault(o) + \" chk=\" + check(o) + \" pos=\" + positive(o) + \" sm=\" + small(o));",
            "        for (String s : new String[] { null, \"a\", \"abc\", \"z\", \"y\", \"q\" }) System.out.println(\"str=\" + s + \" ss=\" + stringSwitch(s) + \" gr=\" + grade(s) + \" sc=\" + stringCheck(s));",
            "        for (Integer n : new Integer[] { null, 1, 2, 7, 150 }) System.out.println(\"box=\" + n + \" bs=\" + boxSwitch(n));",
            "        System.out.println(\"kind=\" + kindSwitch(Kind.MID) + \" \" + kindSwitch(null) + \" names=\" + Kind.names());",
            '        System.out.println("fall=" + fall("xy") + "/" + fall(5) + "/" + fall(null) + "/" + fall(1.5));',
            "        System.out.println(\"loop=\" + loop(new Object[] { null, \"abc\", 4, new Circle(3), new Rect(2, 5), new Dot(7), Kind.BIG, new Wrap(9, null), 1.5 }));",
            '        System.out.println("lambda=" + LAMBDA.apply("xy") + "/" + LAMBDA.apply(3) + "/" + LAMBDA.apply(null) + "/" + LAMBDA.apply(new Wrap(8, null)));',
            "        Holder h = new Holder(\"q\");",
            '        System.out.println("holder=" + h.value + ":" + h.count + " init=" + INIT);',
            '        System.out.println("arg=" + pick(switch (shapes[0]) { case Circle c -> "c" + c.r(); case Rect r -> "r"; case Dot d -> "d"; case Kind k -> "k"; }));',
            '        System.out.println("guards=" + guards + " accessW=" + accessW + " made=" + Rect.made + " twice=" + Rect.twice(4) + " text=" + ((Width) new Rect(2, 3)).widthText());',
            "        collections();",
            "        try { System.out.println(shapeSwitch(new Rect(1, 13))); } catch (MatchException e) { System.out.println(\"match=\" + e.getClass().getSimpleName() + \":\" + (e.getCause() == null ? \"none\" : e.getCause().getMessage())); }",
            '        System.out.println("guards2=" + guards + " accessW2=" + accessW);',
        ]
        if generic:
            body.append('        System.out.println("g=" + gSwitch(new GA()) + "/" + gSwitch(new GB()) + "/" + gSwitch(new GC<>("g")) + "/" + gSwitch(new GC<>(5)) + "/" + gsSwitch(new GA()) + "/" + gsSwitch(new GC<>("s")));')
        if node:
            body.append('        System.out.println("node=" + nodeSwitch(new Leaf(4)) + "/" + nodeSwitch(new Pair(new Leaf(2), new Leaf(3))));')
        lines += ["    public static void main(String[] args) {", *body, "    }", "}"]
        return "\n".join(lines) + "\n"

    def text(self):
        text = self.valid_source()
        if self.chance(SHARE):
            self.mistaken = True
            count = self.r.choice([1, 1, 1, 2])
            for _ in range(count):
                for _ in range(20):
                    name, fn = self.r.choice(MISTAKES)
                    changed = fn(text)
                    if changed and changed != text:
                        text = changed
                        self.mistakes.append(name)
                        break
        lines = text.count("\n")
        if not 40 <= lines <= 150:
            raise ValueError(f"{lines} lines")
        return text


def batch(seed):
    made = {f"p{seed}_{i}": Program(f"{seed}/{i}") for i in range(BATCH)}
    texts = {name: program.text().encode() for name, program in made.items()}
    ours = programs.start()
    java = programs.oracle.ask([programs.oracle.request(name, {"Main.java": text}, main="Main") for name, text in texts.items()], *programs.OPTIONS)
    results = []
    rest = {n: t.decode() for n, t in texts.items()}
    while rest:
        try:
            out, _ = ours.communicate(programs.json.dumps(rest).encode(), timeout=60)
        except programs.subprocess.TimeoutExpired:
            ours.kill()
            out, _ = ours.communicate()
        results += [programs.json.loads(line) for line in out.splitlines() if line.endswith(b"}")]
        names = [n for n in rest if all(r["name"] != n for r in results)]
        rest = {n: rest[n] for n in names[1:]}
        if rest:
            ours = programs.start()
    counts = dict(programs=len(texts), valid=0, mistaken=0, valid_rejected=0, wrong_ok=0, wrong_other=0, unsupported=0, exceptions=0, lines=0)
    different = []
    for name, text in texts.items():
        program = made[name]
        kind, status, want, err, diagnostics = java[name]
        got = next((r for r in results if r["name"] == name), {"crash": "no answer, perhaps an endless loop"})
        if program.mistaken:
            counts["mistaken"] += 1
        else:
            counts["valid"] += 1
        if got.get("crash", "").startswith("the compiler"):
            different.append((name, text, got["crash"], "valid" if not program.mistaken else "wrong"))
            continue
        if "crash" in got and not got["crash"].startswith("the compiler"):
            different.append((name, text, f"runtime crash: {got['crash'][:200]}", "valid" if not program.mistaken else "wrong"))
            continue
        if "unsupported" in got:
            counts["unsupported"] += 1
            if program.mistaken:
                continue
            different.append((name, text, f"not supported yet: {got['unsupported']}", "valid unsupported"))
            continue
        if kind == "rejected":
            first = programs.oracle_error(diagnostics)
            if not first:
                counts["javac crash"] = counts.get("javac crash", 0) + 1
                continue
            if first.endswith("limit.code"):
                counts["too large"] = counts.get("too large", 0) + 1
                continue
            if program.mistaken:
                if got.get("error") == first:
                    continue
                if got.get("error") is None and ("status" in got or "out" in got):
                    counts["wrong_ok"] += 1
                else:
                    counts["wrong_other"] += 1
                different.append((name, text, f"first error: java {first}, ours {got.get('error') or 'ok'}", "wrong"))
                continue
            counts["valid_rejected"] += 1
            different.append((name, text, f"javac rejects a valid program: {first}, ours {got.get('error') or 'ok'}", "valid rejected"))
            continue
        if program.mistaken:
            counts["wrong_ok"] += 1
            different.append((name, text, "javac accepts a program meant to be wrong: " + str(program.mistakes), "wrong accepted"))
            continue
        if kind == "output" or len(want) == 4 << 20:
            counts["too much output"] = counts.get("too much output", 0) + 1
            continue
        if kind == "timeout":
            counts["too slow"] = counts.get("too slow", 0) + 1
            continue
        if kind != "ran":
            different.append((name, text, f"the JDK server says {kind}", "valid"))
            continue
        if b"VerifyError" in err[:200] or b"ClassFormatError" in err[:200]:
            counts["jdk verify error"] = counts.get("jdk verify error", 0) + 1
            continue
        if b"OutOfMemoryError: Java heap space" in err or "OutOfMemoryError: Java heap space" in got.get("err", ""):
            counts["too much memory"] = counts.get("too much memory", 0) + 1
            continue
        counts["exceptions"] += status != 0
        counts["lines"] += want.count(b"\n")
        mine = {"status": status, "out": want.decode("utf-8", "replace"), "err": programs.same_trace(err.decode("utf-8", "replace"))}
        if "err" in got:
            got["err"] = programs.same_trace(got["err"])
        problem = next((f"{k}: java {programs.show(v, got.get(k))}" for k, v in mine.items() if got.get(k) != v), None)
        if problem:
            different.append((name, text, problem, "valid"))
    return counts, different


def main():
    seconds = float(sys.argv[1]) if len(sys.argv) > 1 else 30
    seed = int(sys.argv[2]) if len(sys.argv) > 2 else random.randrange(10**6)
    java = programs.subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    programs.os.environ["PATH"] = f"{java}/bin{programs.os.pathsep}{programs.os.environ['PATH']}"
    programs.oracle.TIMEOUT = 120
    if not programs.oracle.CLASSES.exists():
        programs.oracle.build()
    KEEP.mkdir(parents=True, exist_ok=True)
    end = programs.time.time() + seconds
    total, kinds, number = {}, {}, 0
    workers = max(1, min(2, (programs.os.cpu_count() or 2) // 3))

    def work(k):
        done = []
        n = 0
        while programs.time.time() < end:
            done.append(batch(f"{seed}_{k}_{n}"))
            n += 1
        return done

    with programs.ThreadPoolExecutor(workers) as pool:
        for done in pool.map(work, range(workers)):
            for counts, different in done:
                for k, v in counts.items():
                    total[k] = total.get(k, 0) + v
                for name, text, problem, category in different:
                    number += 1
                    (KEEP / f"{name}.java").write_bytes(text)
                    key = f"{category}: {problem.split(':')[0]}"
                    kinds.setdefault(key, []).append((len(text), name, problem))
    for kind, found in kinds.items():
        print(f"{len(found)} x {kind}")
        for _, name, problem in sorted(found)[:4]:
            print(f"    target/patterns/{name}.java: {problem[:300]}")
    valid = total.get("valid", 0)
    rejected = total.get("valid_rejected", 0)
    share = 100.0 * rejected / valid if valid else 0.0
    print(f"seed {seed}: " + ", ".join(f"{v} {k}" for k, v in total.items()) + f", valid rejected {share:.2f}%, {number} different")
    return number > 0


SHARE = float(sys.argv[3]) if len(sys.argv) > 3 else 0.4

if __name__ == "__main__":
    sys.exit(main())
