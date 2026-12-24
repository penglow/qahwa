#!/usr/bin/env python3
"""Compile generated cases in fresh, resource-bounded javac processes."""

import argparse
import os
import random
import re
import signal
import statistics
import subprocess
import sys
import tempfile
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
BENCH = HERE.parents[1] / "tools" / "bench"
WALL_SECONDS = 3
HEAP_MIB = 96
RSS_MIB = 256
REPEATS = 3
CASES = {}


def case(*sizes):
    def add(f):
        CASES[f.__name__] = (f, sizes)
        return f
    return add


def main(body, members=""):
    return "class T {\n%s\nstatic void m(){\n%s\n}\n}\n" % (members, body)


# ---- types that make subtyping loop or explode ----

@case(0)
def kp1_cycle(n):
    return "class N<Z>{} class C extends N<N<? super C>>{ N<? super C> cast(C c){return c;} }"


@case(0)
def kp2_expanding(n):
    return "class N<Z>{} class C<X> extends N<N<? super C<C<X>>>>{ N<? super C<X>> cast(C<X> c){return c;} }"


@case(8, 12, 14, 16, 20)
def kp3_exponential_proof(n):
    s = "class N<Z>{} class C0<X> extends N<N<? super X>>{}\n"
    for i in range(1, n + 1):
        s += f"class C{i}<X> extends C{i-1}<C{i-1}<X>>{{}}\n"
    return s + f"class A{{}} class T{{ N<? super C{n}<A>> cast(C{n}<N<? super A>> c){{return c;}} }}"


@case(8, 12)
def kp4_exponential_cycle(n):
    s = "class N<Z>{} class C0<X> extends N<N<? super X>>{}\n"
    for i in range(1, n):
        s += f"class C{i}<X> extends C{i-1}<C{i-1}<X>>{{}}\n"
    s += f"class C{n}<X> extends C{n-1}<C{n-1}<C{n}<X>>>{{}}\n"
    return s + f"class A{{}} class T{{ N<? super C{n}<A>> cast(C{n}<N<? super A>> c){{return c;}} }}"


@case(0)
def tate_fig4_decl2(n):
    return ("import java.util.*; abstract class C<P extends List<? super C<D>>> implements List<P>{}\n"
            "abstract class D implements List<C<? extends List<? super C<D>>>>{}")


@case(0)
def tate_fig9_implicit(n):
    return ("import java.util.*; abstract class C<P extends List<List<? extends List<? super C<?>>>>> implements List<P>{}\n"
            "class T{ List<? extends List<? super C<?>>> f(C<?> c){return c;} }")


@case(0)
def tate_fig10_growing_context(n):
    return ("import java.util.*; abstract class C<P,Q extends P> implements List<List<? super C<List<Q>,?>>>{}\n"
            "class T{ List<? super C<?,?>> f(C<?,?> c){return c;} }")


@case(0)
def tree_equatable(n):
    return ("interface Eq<T>{} interface L<E> extends Eq<L<? extends Eq<? super E>>>{}\n"
            "class Tree implements L<Tree>{ static <T extends Eq<? super T>> void same(T a){}  void f(Tree t){ same(t); Eq<? super Tree> e = t; } }")


@case(3, 10, 30, 100, 200)
def grigore_machine(n):
    """The example subtyping machine printed in Grigore's paper, with a tape of n letters.
    It sweeps back and forth, so the work grows with the square of n."""
    tape = "E<? super E<? super Z>>"
    for _ in range(n):
        tape = "L<? super N<? super %s>>" % tape
    return ("interface Z{} interface N<x>{} interface L<x>{} interface Qlr<x>{} interface Qrl<x>{}\n"
            "interface E<x> extends Qlr<N<? super Qr<? super E<? super E<? super x>>>>>,"
            "Qrl<N<? super Ql<? super E<? super E<? super x>>>>>{}\n"
            "interface Ql<x> extends L<N<? super Ql<? super L<? super N<? super x>>>>>,E<Qlr<? super N<? super x>>>{}\n"
            "interface Qr<x> extends L<N<? super Qr<? super L<? super N<? super x>>>>>,E<Qrl<? super N<? super x>>>{}\n"
            f"class T{{ {tape} f(Qr<? super E<? super E<? super Z>>> v){{return v;}} }}")


@case(0)
def recursive_lub(n):
    return main("var x = java.util.List.of(1, \"a\", 2.0, 'c', 1L, new java.util.ArrayList<String>()); x.get(0).foo();")


@case(5, 10, 20, 40)
def nested_list_of_mixed(n):
    e = '1, "a"'
    for _ in range(n):
        e = "java.util.List.of(%s), java.util.Set.of(1)" % e
    return main("var x = java.util.List.of(%s);" % e)


@case(10, 50, 200)
def recursive_bounds_chain(n):
    ps = ", ".join(f"T{i} extends Comparable<T{(i+1) % n}>" for i in range(n))
    return "class T<%s>{ static <A extends T<%s>> void f(A a){} void g(){ f(null); T<%s> t = null; f(t);} }" % (
        ps, ",".join("?" * n), ",".join("?" * n))


# ---- nesting ----

@case(100, 1000, 3000, 10000, 100000)
def parens(n):
    return main("int x = " + "(" * n + "1" + ")" * n + ";")


@case(100, 1000, 3000, 10000, 100000)
def blocks(n):
    return main("{" * n + "}" * n)


@case(1000, 3000, 10000, 100000)
def binary_left(n):
    return main("int a=1; int x = a" + "+a" * n + ";")


@case(1000, 3000, 10000, 100000)
def string_concat_vars(n):
    return main('String a="x"; String x = a' + "+a" * n + ";")


@case(1000, 10000, 100000)
def string_concat_literals(n):
    return main('String x = "a"' + '+"a"' * n + ";")


@case(100, 1000, 3000, 10000)
def unary(n):
    return main("int a=1; int x = " + "- " * n + "a;")


@case(100, 1000, 3000, 10000)
def ternary_chain(n):
    return main("int a=1; int x = " + "a==0?1:" * n + "2;")


@case(100, 1000, 3000, 10000)
def else_if_chain(n):
    return main("int a=1; " + "if(a==0){a=1;} else " * n + "{}")


@case(100, 1000, 3000)
def nested_if(n):
    return main("int a=1; " + "if(a==0){" * n + "}" * n)


@case(100, 300, 1000, 3000, 10000)
def generic_type_depth(n):
    return "import java.util.*; class T{ " + "List<" * n + "String" + ">" * n + " f; }"


@case(255, 256, 10000, 100000)
def array_dims(n):
    return "class T{ int" + "[]" * n + " f; }"


@case(50, 100, 200)
def nested_classes(n):
    return "".join("class C%d{" % i for i in range(n)) + "}" * n


@case(100, 1000, 3000)
def method_chain(n):
    return "class T{ T a(){return this;} void m(){ a()" + ".a()" * n + "; } }"


@case(100, 1000, 3000)
def stringbuilder_chain(n):
    return main("var s = new StringBuilder()" + ".append(1)" * n + ";")


@case(10, 100, 1000)
def nested_calls_plain(n):
    return "class T{ static int f(int x){return x;} static void m(){ int y = " + "f(" * n + "1" + ")" * n + "; } }"


@case(5, 10, 15, 20, 50, 100)
def nested_calls_generic(n):
    return "class T{ static <X> X id(X x){return x;} static void m(){ String y = " + "id(" * n + '"a"' + ")" * n + "; } }"


@case(5, 8, 10, 12, 20)
def nested_diamond(n):
    return ("class T<U>{ T(){} T(T<U> o){} T(U u){} static <U> T<U> m(T<U> s){return s;} static void f(){ T<String> c = "
            + "m(new T<>(" * n + "))" * n + "; } }")


@case(50, 100, 200, 400)
def list_of_entries(n):
    n = min(n, 400)
    return ("import java.util.*; class T{ static <E> List<E> of(E... e){return null;} static void m(){ List<Map.Entry<String,Integer>> l = of("
            + ",".join('Map.entry("k%d",%d)' % (i, i) for i in range(n)) + "); } }")


@case(3, 5, 6, 7, 8, 10)
def nested_lambda_overloads(n):
    fs = "".join(f"interface F{i}{{ {t} a({t} x); }} static void r(F{i} f){{}} static int s(F{i} f){{return 0;}}\n"
                 for i, t in enumerate(["int", "long", "String", "Object"]))
    e = "x%d" % (n - 1)
    for i in reversed(range(n)):
        e = "s(x%d -> { %s })" % (i, ("return x%d;" % i) if i == n - 1 else e + "; return x%d;" % i)
    return "class T{\n%s static void m(){ %s; } }" % (fs, e)


@case(3, 5, 6, 7, 8, 10)
def nested_lambda_generic(n):
    e = "1"
    for i in range(n):
        e = "s(() -> %s)" % e
    return ("import java.util.function.*; import java.util.concurrent.Callable; class T{\n"
            "static <X> X s(Supplier<X> f){return null;} static <X> X s(Callable<X> f){return null;}\n"
            "static void m(){ Object o = %s; } }" % e)


@case(5, 10, 20, 100, 300)
def nested_lambda_single(n):
    e = "1"
    for i in range(n):
        e = "s(() -> %s)" % e
    return ("import java.util.function.*; class T{ static <X> X s(Supplier<X> f){return null;}\n"
            "static void m(){ Object o = %s; } }" % e)


@case(3, 5, 7, 9)
def nested_anonymous_diamond(n):
    e = "null"
    for i in range(n):
        e = "id(new A<>(){ Object f(){ return %s; } })" % e
    return ("class T{ static abstract class A<X>{ abstract Object f(); } static <X> A<X> id(A<X> a){return a;} static <X> A<X> id(A<X> a, int... b){return a;}\n"
            "static void m(){ Object o = %s; } }" % e)


@case(5, 10, 20, 200)
def nested_switch_expr(n):
    e = "1"
    for i in range(n):
        e = "switch(a){ case 1 -> %s; default -> 0; }" % e
    return main("int a=1; int x = id(%s);" % e, "static <X> X id(X x){return x;}")


# ---- flow analysis and code growth ----

@case(5, 10, 15, 20, 25, 100)
def nested_loops(n):
    return main("int a=0; " + "while(a<9){" * n + "a++;" + "}" * n)


@case(5, 10, 15, 20, 25)
def nested_loops_lambda(n):
    e = "a++;"
    return main("int a=0; " + "for(int i%d=0;;){ Runnable r%d=()->{ int a%d=0; " * 0 + "do{" * n + e + "}while(a<9);" * n)


@case(5, 10, 14, 18, 24)
def nested_finally(n):
    s = "a++;"
    for _ in range(n):
        s = "try{a++;}finally{%s}" % s
    return main("int a=0; " + s)


@case(100, 1000, 3000)
def many_locals_many_loops(n):
    return main("".join(f"int v{i};" for i in range(n)) + "boolean b=true;" + "".join(f"while(b){{v{i}=1;b=false;}}" for i in range(n)))


# ---- exhaustiveness ----

@case(6, 8, 10, 12, 16)
def exhaustiveness(n):
    """One pattern per 3-SAT clause: covering every record value means the formula is unsatisfiable."""
    rnd = random.Random(1)
    comps = ",".join(f"S a{i}" for i in range(n))
    rows = []
    for _ in range(int(n * 6)):
        lits = {v: rnd.choice("AB") for v in rnd.sample(range(n), 3)}
        rows.append("case R(" + ",".join(f"{lits.get(i,'S')} _" for i in range(n)) + ")->1;")
    return ("sealed interface S{} record A() implements S{} record B() implements S{} record R(%s){}\n"
            "class T{ int f(R r){ return switch(r){ %s }; } }" % (comps, "\n".join(rows)))


# ---- constants ----

@case(14, 15, 16, 20, 24, 27, 30, 40)
def doubling_constant_string(n):
    s = 'static final String S0="ab";\n' + "".join(
        f"static final String S{i}=S{i-1}+S{i-1};\n" for i in range(1, n + 1))
    return "class T{\n%s}" % s


@case(65534, 65535, 65536, 1000000)
def string_literal_length(n):
    return 'class T{ static final String S="%s"; }' % ("a" * n)


@case(10, 1000, 100000, 1000000)
def int_literal_digits(n):
    return "class T{ int x=" + "9" * n + "; }"


@case(1000, 100000, 1000000)
def double_literal_digits(n):
    return "class T{ double x=0." + "9" * n + "e5; double y=1e" + "9" * 9 + "; }"


@case(1000, 100000, 1000000)
def zeros_then_digit_double(n):
    return "class T{ double x=" + "0" * n + "1.5; double y=0." + "0" * n + "1; }"


# ---- volume ----

@case(100, 1000, 5000)
def overloads_reference(n):
    s = "".join(f"static void f(C{i} x){{}}" for i in range(n))
    c = "".join(f"static class C{i}{{}}" for i in range(n))
    return "class T{ %s %s static void m(){ f(new C0()); f(null); } }" % (c, s)


@case(100, 1000, 3000)
def overloads_chain_ambiguous(n):
    c = "static class C0{}" + "".join(f"static class C{i} extends C{i-1}{{}}" for i in range(1, n))
    s = "".join(f"static void f(C{i} x){{}}" for i in range(n))
    return "class T{ %s %s static void m(){ f(null); } }" % (c, s)


@case(1000, 3000, 8000, 20000)
def big_switch(n):
    return "class T{ static int f(int a){ switch(a){ " + "".join(f"case {i}: return {i}+a;" for i in range(n)) + " default: return 0; } } }"


@case(1000, 5000, 12000)
def big_string_switch(n):
    return "class T{ static int f(String a){ switch(a){ " + "".join(f'case "s{i}": return {i};' for i in range(n)) + " default: return 0; } } }"


@case(5000, 20000)
def big_method(n):
    return main("int a=0; " + "a=a*31+7;\n" * n)


@case(5000, 10000, 100000)
def big_array_init(n):
    return "class T{ static int[] A={" + ",".join(str(i * 7) for i in range(n)) + "}; }"


@case(255, 256, 1000)
def many_params(n):
    return "class T{ static void f(" + ",".join(f"int p{i}" for i in range(n)) + "){} }"


@case(20000, 70000)
def many_fields(n):
    return "class T{ " + "".join(f"int f{i};\n" for i in range(n)) + "}"


@case(20000, 70000)
def many_methods(n):
    return "class T{ " + "".join(f"void f{i}(){{}}\n" for i in range(n)) + "}"


@case(1000, 3000)
def enum_constants(n):
    return "enum T{ " + ",".join(f"C{i}" for i in range(n)) + "}"


@case(65535, 65536, 1000000)
def long_identifier(n):
    return "class T{ int %s; }" % ("a" * n)


@case(250, 256, 300)
def long_class_name(n):
    return "class T{} class %s{}" % ("a" * n)


@case(1000000, 10000000, 50000000)
def whitespace(n):
    return "class T{" + " " * n + "}"


@case(100000, 1000000)
def many_statements_file(n):
    k = n // 100
    return "class T{" + "".join("static void m%d(){int a=0;%s}\n" % (i, "a++;" * 100) for i in range(k)) + "}"


# ---- inheritance ----

@case(2, 1000, 5000)
def cyclic_inheritance(n):
    return "\n".join(f"class C{i} extends C{(i+1)%n}{{}}" for i in range(n))


@case(100, 1000, 3000, 10000)
def inheritance_chain(n):
    return "class C0{}\n" + "\n".join(f"class C{i} extends C{i-1}{{}}" for i in range(1, n)) + f"\nclass T{{ C0 f(C{n-1} c){{return c;}} }}"


@case(10, 16, 20, 24)
def interface_diamonds(n):
    s = "interface I0a{} interface I0b{}\n"
    for i in range(1, n):
        s += f"interface I{i}a extends I{i-1}a,I{i-1}b{{}} interface I{i}b extends I{i-1}a,I{i-1}b{{}}\n"
    return s + f"class T implements I{n-1}a,I{n-1}b{{ I0a f(T t){{return t;}} }}"


@case(10, 16, 20, 24)
def expanding_supertypes(n):
    """Each level doubles the type argument, so the full supertype has 2^n nodes."""
    s = "interface P<A,B>{} interface I0<X>{ X get(); }\n"
    for i in range(1, n):
        s += f"interface I{i}<X> extends I{i-1}<P<X,X>>{{}}\n"
    return s + f"class T{{ void f(I{n-1}<String> t){{ String s = t.get(); }} }}"


@case(0)
def cyclic_bounds(n):
    return "class T<A extends B, B extends C, C extends A>{} "


# ---- many errors ----

@case(50, 1000, 100000)
def many_type_errors(n):
    return "class T{" + "".join('int f%d="a";\n' % i for i in range(n)) + "}"


@case(50, 1000, 100000)
def many_syntax_errors(n):
    return "class T{" + "int = ;\n" * n + "}"


@case(1000, 10000, 100000)
def open_braces_only(n):
    return "class T{ void m()" + "{" * n


@case(1000, 10000)
def open_parens_only(n):
    return "class T{ int x=" + "(" * n


@case(1000, 100000)
def random_tokens(n):
    rnd = random.Random(2)
    toks = "class interface { } ( ) [ ] < > , ; . = + ? : -> :: @ int x if else for switch case new record enum \"s\" 1 'c'".split()
    return " ".join(rnd.choice(toks) for _ in range(n))


# Include controls at small sizes as well as cases that hit different limits.
DEFAULT = (
    "kp1_cycle:0", "kp2_expanding:0", "kp3_exponential_proof:8", "kp3_exponential_proof:16",
    "grigore_machine:3", "grigore_machine:30",
    "nested_lambda_single:10", "nested_lambda_single:100",
    "parens:100", "parens:3000", "generic_type_depth:100", "generic_type_depth:3000",
    "expanding_supertypes:10", "expanding_supertypes:24",
    "doubling_constant_string:14", "doubling_constant_string:15",
    "array_dims:255", "array_dims:256", "many_type_errors:50",
)


def classify(status, output):
    diagnostics = re.findall(r"^(?:.*?\.java:\d+:\d+: |- )(compiler\.err\.[\w.]+)", output, re.M)
    if status == 0:
        return "accepted (exit 0)"
    for failure in ("StackOverflowError", "OutOfMemoryError"):
        if failure in output:
            return f"{failure} (exit {status})"
    if diagnostics and status == 1:
        keys = ", ".join(dict.fromkeys(diagnostics))
        return f"`{keys}` (exit 1; {len(diagnostics)} shown)"
    return f"unexpected exit {status}: {output[:140].strip()}"


def trial(source, work):
    (work / "T.java").write_text(source, encoding="utf-8")
    command = [
        "javac", f"-J-Xmx{HEAP_MIB}m", "-J-Xss512k", "-J-XX:+UseSerialGC",
        "-J-XX:ActiveProcessorCount=2", "-J-XX:-UsePerfData",
        "-J-XX:MaxMetaspaceSize=96m", "-J-XX:ReservedCodeCacheSize=32m",
        "-J-XX:MaxDirectMemorySize=16m", "-J-Djava.io.tmpdir=.",
        "-XDrawDiagnostics", "-Xmaxerrs", "5", "-nowarn", "-proc:none", "T.java",
    ]
    with (work / "diagnostics.txt").open("w+") as diagnostics:
        start = time.monotonic()
        peak = 0
        limit = None
        with subprocess.Popen(command, cwd=work, stdout=diagnostics, stderr=subprocess.STDOUT,
                              start_new_session=True) as process:
            try:
                while process.poll() is None:
                    remaining = WALL_SECONDS - (time.monotonic() - start)
                    if remaining <= 0:
                        limit = "wall limit"
                        break
                    try:
                        process.wait(timeout=min(0.05, remaining))
                        break
                    except subprocess.TimeoutExpired:
                        pass
                    sample = subprocess.run(
                        ["ps", "-o", "rss=", "-p", str(process.pid)], capture_output=True,
                        text=True, timeout=0.25, check=False,
                    ).stdout.strip()
                    if sample:
                        peak = max(peak, int(sample))
                        if peak > RSS_MIB * 1024:
                            limit = "RSS limit"
                            break
            finally:
                if process.poll() is None:
                    try:
                        os.killpg(process.pid, signal.SIGKILL)
                    except ProcessLookupError:
                        pass
                    process.wait()
        elapsed = time.monotonic() - start
        diagnostics.seek(0)
        outcome = limit or classify(process.returncode, diagnostics.read(256_000))
    return elapsed, peak / 1024, outcome


def outcomes_with_default_stack(selections):
    """Outcomes only, no times: javac's own default stack, 512 MiB heap, stopped after 5 s."""
    print("Outcomes only. javac's default stack (2 MiB on this machine), heap 512 MiB, stopped after 5 s.")
    print("| case | size | outcome |\n|---|---:|---|", flush=True)
    for name, size in selections:
        with tempfile.TemporaryDirectory(prefix=".hostile-", dir=HERE) as work:
            (Path(work) / "T.java").write_text(CASES[name][0](size), encoding="utf-8")
            command = ["javac", "-J-Xmx512m", "-XDrawDiagnostics", "-Xmaxerrs", "5", "-nowarn", "-proc:none", "T.java"]
            try:
                done = subprocess.run(command, cwd=work, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                      text=True, timeout=5, check=False)
                outcome = classify(done.returncode, done.stdout)
            except subprocess.TimeoutExpired:
                outcome = "stopped after 5 s"
        print(f"| `{name}` | {size} | {outcome} |", flush=True)


def report(selections):
    print(f"Three fresh processes per row. Wall {WALL_SECONDS} s, heap {HEAP_MIB} MiB, "
          f"stack 512 KiB, sampled RSS cutoff {RSS_MIB} MiB.", flush=True)
    print("| case | size | source bytes | median s | min s | max sampled RSS MiB | outcomes |", flush=True)
    print("|---|---:|---:|---:|---:|---:|---|", flush=True)
    with tempfile.TemporaryDirectory(prefix=".hostile-", dir=HERE) as temp:
        for name, size in selections:
            source = CASES[name][0](size)
            results = []
            for _ in range(REPEATS):
                with tempfile.TemporaryDirectory(dir=temp) as run:
                    results.append(trial(source, Path(run)))
            times, peaks, outcomes = zip(*results)
            summary = ", ".join(f"{outcomes.count(o)}/3 {o}" for o in dict.fromkeys(outcomes))
            print(f"| `{name}` | {size} | {len(source.encode('utf-8'))} | "
                  f"{statistics.median(times):.3f} | {min(times):.3f} | {max(peaks):.1f} | {summary} |",
                  flush=True)
            if any(o.startswith("unexpected exit") for o in outcomes):
                raise RuntimeError(f"javac runner failed for {name}:{size}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("case", nargs="*", help="exact NAME or NAME:SIZE from --list")
    parser.add_argument("--list", action="store_true", help="list all inherited generators and sizes")
    parser.add_argument("--print", nargs=2, metavar=("NAME", "SIZE"), dest="source")
    parser.add_argument("--default-stack", action="store_true", help="outcomes only, with javac's default stack")
    parser.add_argument("--under-bench", action="store_true", help=argparse.SUPPRESS)
    args = parser.parse_args()
    if args.list:
        for name, (_, sizes) in CASES.items():
            print(name, *sizes)
    elif args.source:
        name, size = args.source
        print(CASES[name][0](int(size)), end="")
    else:
        selections = []
        for value in args.case or DEFAULT:
            name, separator, size = value.partition(":")
            if name not in CASES or (separator and not size.isdecimal()):
                parser.error(f"unknown case or size: {value}")
            sizes = (int(size),) if separator else CASES[name][1]
            if any(n not in CASES[name][1] for n in sizes):
                parser.error(f"use a listed size for {name}")
            selections.extend((name, n) for n in sizes)
        if args.default_stack:
            outcomes_with_default_stack(selections)
        elif args.under_bench:
            report(selections)
        else:
            subprocess.run([BENCH, sys.executable, __file__, "--under-bench", *args.case], check=True)
