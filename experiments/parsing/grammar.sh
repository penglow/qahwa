#!/bin/sh
# Which way javac reads ambiguous-looking Java, plus more student mistakes.
# Run: mise x java@temurin-25 -- sh experiments/parsing/grammar.sh
top=$(mktemp -d "${TMPDIR:-/tmp}/qahwa-parsing.XXXXXX")
c() {
  d="$top/$1"; mkdir "$d"; printf '%b\n' "$2" > "$d/Main.java"
  printf '== %s\n' "$1"; cat -n "$d/Main.java"
  javac -J-Xshare:auto -XDrawDiagnostics -Xmaxerrs 6 -d "$d/out" "$d/Main.java" 2>&1 && echo OK
}
H='class Main {\n  static void f(int a, int b, int c, int d) {\n'
T='\n  }\n}'
c less-than-args   "class Main {\n  static void g(boolean x, boolean y) {}\n  static void f(int a, int b, int c, int d) { g(a < b, c > (d)); }\n}"
c cast-minus-prim  "${H}    int x = (int) -a;$T"
c cast-minus-ref   "${H}    Object x = (Integer) -a;$T"
c paren-minus      "${H}    int x = (a) -b;$T"
c yield-neg        "${H}    int x = switch (a) { default -> { yield -1; } };\n    int yield = 0; yield = 1; yield++;$T"
c contextual-names "${H}    int record = 1, sealed = 2, permits = 3, when = 4; int var = record + sealed + permits + when;$T"
c type-named-var   "class var {}"
c split-gt         "${H}    int x = a > > 1;$T"
c split-generic    "${H}    java.util.List<java.util.List<java.util.List<String> > > x = null; a >>>= 1;$T"
c when-guard       "record P(int when) {}\nclass Main {\n  static int f(Object o) { return switch (o) { case P(var when) when when > 0 -> when; default -> 0; }; }\n}"
c extra-brace-mid  "class Main {\n  static int n;\n  static void f() {\n    n++;\n  }}\n  static void g() { n++; }\n  public static void main(String[] args) { g(); }\n}"
c method-in-method "class Main {\n  void f() {\n    if (true) {\n      f();\n  }\n  void g() {}\n}"
c eq-for-eqeq      "${H}    if (a = b) {}$T"
c missing-op       "${H}    int x = a b;$T"
c compact-ok       "int n = 1;\nvoid main() { IO.println(n); }"
rm -rf "$top"
