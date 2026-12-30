#!/usr/bin/env python3
"""Programs made to break a compiler: endless questions about types, deep nesting, very long lists.

    tools/fuzz/hostile.py

Most programs come from experiments/javac-behavior/hostile.py, where javac itself crashes on many. Ours has to
answer each one within the limit of computing time, with a module, an error or "not supported yet".
"""
import pathlib, resource, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "experiments/javac-behavior"))
sys.dont_write_bytecode = True
import hostile

SECONDS = 10


def calls(statement):
    return ("class P<A, C> { P(A a, C c) { } } class B<T> { B(T t) { } } class Main { static <T> T id(T t) { return t; } static <T> T pick(T a, T b) { return a; } "
            "static <T> T many(T... t) { return t[0]; } public static void main(String[] args) { Object s = " + statement + "; } }")


def tree(start, depth):
    return '"a"' if depth == 0 else f"{start}({tree(start, depth - 1)}, {tree(start, depth - 1)})"


def around(start, n):
    return calls((start + "(") * n + '"a"' + ")" * n)


def nested(start, n, end, inside=""):
    return "class Main { void f(int v) { " + start * n + inside + end * n + " } }"


def lambdas(value):
    return ("interface F<A, B> { B f(A a); } interface G<B> { B g(); } interface H<A> { void h(A a); } class Main { static <A, B> B open(F<A, B> f) { return null; } "
            "static <B> B over(G<B> g) { return null; } static <A, B> B over(F<A, B> f) { return null; } static <A> void over(H<A> h) { } "
            "static <A> A many(F<A, A>... f) { return null; } static <A extends F<Object, A>> void m() { F<Object, Object> f = " + value + "; } }")


def streams(value):
    return "import java.util.stream.*; class Main { void f() { var v = " + value + "; } }"


def record_chain(n):
    decls = [f"record R0(int x) {{}}"] + [f"record R{i}(R{i - 1} v) {{}}" for i in range(1, n + 1)]
    pat = "int x"
    for i in range(n + 1):
        pat = f"R{i}({pat})"
    return "class Main { " + " ".join(decls) + f" boolean f(Object o) {{ return o instanceof {pat}; }} }}"


def switch_cases(n):
    arms = " ".join(f"case {i} -> {i % 7};" for i in range(n))
    return f"class Main {{ static int f(int x) {{ return switch (x) {{ {arms} default -> 0; }}; }} }}"


def enum_constants(n):
    names = ", ".join(f"C{i}" for i in range(n))
    return f"class Main {{ enum E {{ {names}; int code() {{ return ordinal(); }} }} static int f() {{ return E.C0.code(); }} }}"


def record_components(n):
    comps = ", ".join(f"int a{i}" for i in range(n))
    return f"class Main {{ record R({comps}) {{}} int f(R r) {{ return r.a0(); }} }}"


def sealed_wide(n):
    names = ", ".join(f"C{i}" for i in range(n))
    decls = [f"sealed interface S permits {names} {{}}"] + [f"static final class C{i} implements S {{}}" for i in range(n)]
    arms = " ".join(f"case C{i} c -> {i};" for i in range(n))
    return "class Main { " + " ".join(decls) + f" static int f(S s) {{ return switch (s) {{ {arms} }}; }} }}"


def sealed_deep(n):
    decls = [f"sealed interface S{i} permits S{i + 1} {{}}" for i in range(n)] + [f"static final class S{n} implements S{n - 1} {{}}"]
    return "class Main { " + " ".join(decls) + f" static int f(S0 s) {{ return switch (s) {{ case S{n} c -> 1; }}; }} }}"


def hard_exhaustive(n):
    decls = ["sealed interface B permits X, Y {}", "static final class X implements B {}", "static final class Y implements B {}"]
    comps = ", ".join(f"B b{i}" for i in range(n))
    arms = []
    for mask in range(1 << n):
        pat = ", ".join(f"{'Y' if mask >> i & 1 else 'X'} _" for i in range(n))
        arms.append(f"case R({pat}) -> {mask % 7};")
    return "class Main { " + " ".join(decls) + f" record R({comps}) {{}} static int f(R r) {{ return switch (r) {{ " + " ".join(arms) + " }; } } }"


# Calls whose type arguments are all open at the same time, and classes inside classes.
OURS = {
    "calls_deep": (lambda n: around("id", n), (100, 230, 5000)),
    "calls_second": (lambda n: around('pick("b", id', n).replace(")" * n, "))" * n), (100, 5000)),
    "new_deep": (lambda n: around("new B<>", n), (100, 230, 5000)),
    "calls_tree": (lambda n: calls(tree("pick", n)), (6, 10, 12, 15)),
    "new_tree": (lambda n: calls(tree("new P<>", n)), (6, 10, 12, 14)),
    "calls_wide": (lambda n: calls("many(" + ", ".join(f"id({i})" for i in range(n)) + ")"), (250, 2500, 20000)),
    "anonymous_deep": (lambda n: nested("new Object() { void g() { ", n, "} };", "int x = v;"), (20, 200, 5000)),
    "anonymous_arguments": (lambda n: "class Main { Main(Object o) { } Object f(int v) { return " + "new Main(" * n + "v" + ") { }" * n + "; } }", (20, 200, 5000)),
    "anonymous_diamond": (lambda n: "class B<T> { B(T t) { } } class Main { Object f(int v) { return " + "new B<>(" * n + "v" + ") { }" * n + "; } }", (5, 200, 5000)),
    "local_deep": (lambda n: nested("class L%d { void g() { ", n, "} }", "int x = v;").replace("%d", "") if n > 200 else "class Main { void f(int v) { " + "".join(f"class L{i} {{ void g() {{ " for i in range(n)) + "int x = v;" + "} }" * n + " } }", (20, 200, 5000)),
    "member_deep": (lambda n: "class Main { int v; " + "".join(f"class M{i} {{ int g{i}() {{ return v; }} " for i in range(n)) + "}" * n + " }", (20, 200, 5000)),
    "captured_many": (lambda n: "class Main { void f() { " + "".join(f"int v{i} = {i}; " for i in range(n)) + "new Object() { int x = " + " + ".join(f"v{i}" for i in range(n)) + "; }; } }", (100, 300, 3000)),
    "local_chain": (lambda n: "class Main { void f(int v) { class L0 { int g() { return v; } } " + "".join(f"class L{i + 1} extends L{i} {{ int h{i}() {{ return v; }} }} " for i in range(n)) + "} }", (50, 1000, 20000)),
    "type_names": (lambda n: "class Main { void f() { new java" + ".a" * n + "(); } }", (100, 5000, 20000)),
    "lambdas_deep": (lambda n: lambdas("x -> " * n + "null"), (20, 200, 5000)),
    "lambdas_blocks": (lambda n: lambdas("x -> { return " * n + "null" + "; }" * n), (20, 200, 5000)),
    "lambdas_typed": (lambda n: lambdas("over(() -> " * n + "1" + ")" * n), (20, 100, 5000)),
    "lambdas_overloads": (lambda n: lambdas("over(x -> " * n + "x" + ")" * n), (20, 100, 5000)),
    "lambdas_open": (lambda n: lambdas("open(x -> " * n + "x" + ")" * n), (20, 100, 5000)),
    "lambdas_wide": (lambda n: lambdas("many(" + ", ".join("x -> x" for i in range(n)) + ")"), (100, 1000, 5000)),
    "references_wide": (lambda n: lambdas("many(" + ", ".join("Object::toString" if i % 2 else "java.util.Objects::requireNonNull" for i in range(n)) + ")"), (100, 1000, 5000)),
    "references_deep": (lambda n: lambdas("over(" * n + "Main::over" + ")" * n), (20, 100, 5000)),
    "references_results": (lambda n: lambdas("over((Object a) -> " * n + "Main::open" + ")" * n), (20, 100, 5000)),
    "lambdas_choices": (lambda n: lambdas("over(" + "f == null ? x -> x : " * n + "Main::over)"), (20, 200, 5000)),
    "lambdas_switches": (lambda n: lambdas("over(" + "switch (1) { case 1 -> x -> x; default -> " * n + "Main::over" + "; }" * n + ")"), (20, 100, 3000)),
    "lambdas_statements": (lambda n: "interface R { void f(); } class Main { static void run(R r) { } static void run(R r, int x) { } void f() { " + "run(() -> { " * n + "int x = 1;" + " });" * n + " } }", (20, 200, 5000)),
    "stream_chain": (lambda n: streams("Stream.of(1, 2)" + ".map(x -> x + 1).filter(x -> x > 1)" * (n // 2) + ".toList()"), (100, 1000, 5000)),
    "stream_types": (lambda n: streams("Stream.of(1, 2)" + ".map(x -> java.util.List.of(x))" * n + ".toList()"), (20, 100, 1000)),
    "stream_inside": (lambda n: streams("Stream.of(1)" + ".flatMap(x -> Stream.of(x)" * n + ")" * n + ".toList()"), (10, 50, 1000)),
    "collectors_deep": (lambda n: streams("Stream.of(1, 2).collect(" + "Collectors.groupingBy(x -> x, " * n + "Collectors.toList()" + ")" * n + ")"), (5, 50, 200, 5000)),
    "collectors_mapped": (lambda n: streams("Stream.of(1, 2).collect(" + "Collectors.mapping(x -> x, " * n + "Collectors.toList()" + ")" * n + ")"), (5, 50, 200, 5000)),
    "conditions": (lambda n: calls("id(" + "args == null ? id(1) : " * n + 'id("a"))'), (100, 5000)),
    "record_chain": (record_chain, (5, 30, 100)),
    "switch_cases": (switch_cases, (1000, 5000, 20000)),
    "enum_constants": (enum_constants, (1000, 5000, 20000)),
    "record_components": (record_components, (50, 250, 300)),
    "sealed_wide": (sealed_wide, (50, 200, 1000)),
    "sealed_deep": (sealed_deep, (30, 100, 300)),
    "hard_exhaustive": (hard_exhaustive, (5, 8, 10)),
}

def answer(path):
    limit = lambda: resource.setrlimit(resource.RLIMIT_CPU, (SECONDS, SECONDS))
    run = subprocess.run([ROOT / "compiler/target/release/qahwac", "types", path], capture_output=True, text=True, preexec_fn=limit)
    if run.returncode < 0:
        return f"ended by signal {-run.returncode}; it has {SECONDS} s of computing time"
    return run.stderr[-300:] if run.returncode else ""


with tempfile.TemporaryDirectory() as folder:
    paths = []
    for name, (program, sizes) in {**hostile.CASES, **OURS}.items():
        for size in sizes:
            path = pathlib.Path(folder, f"{name}_{size}.java")
            # Our library has no lists yet, but these programs only need the names.
            path.write_text(program(size).replace("import java.util.*;", "interface List<E>{} interface Set<E>{}"))
            paths.append(path)
    with ThreadPoolExecutor(6) as pool:
        wrong = [f"{p.stem}: {a}" for p, a in zip(paths, pool.map(answer, paths)) if a]
print("\n".join(wrong + [f"{len(paths)} programs, {len(wrong)} without an answer"]))
sys.exit(bool(wrong))
