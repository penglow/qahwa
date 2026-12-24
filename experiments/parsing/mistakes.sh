#!/bin/sh
# Writes each broken program to its own temp directory and prints what javac says.
# Run: mise x java@temurin-25 -- sh experiments/parsing/mistakes.sh
top=$(mktemp -d "${TMPDIR:-/tmp}/qahwa-parsing.XXXXXX")
c() { # name, source
  d="$top/$1"; mkdir "$d"; printf '%b\n' "$2" > "$d/Main.java"
  printf '== %s\n' "$1"; cat -n "$d/Main.java"
  javac -J-Xshare:auto -XDrawDiagnostics -Xmaxerrs 6 -d "$d/out" "$d/Main.java" 2>&1
}
H='class Main {\n  static void f() {\n'
T='\n  }\n}'
c semi-local      "${H}    int x = 1\n    x++;$T"
c semi-call       "${H}    System.out.println(1)$T"
c semi-return     'class Main {\n  static int f() {\n    return 1\n  }\n}'
c semi-field      'class Main {\n  int x = 1\n  void f() {}\n}'
c paren-call      "${H}    System.out.println(1;$T"
c paren-if        "${H}    int x = 1;\n    if (x > 0 { x++; }$T"
c paren-noopen    "${H}    int x = 1;\n    if x > 0) { x++; }$T"
c paren-extra     "${H}    System.out.println(1));$T"
c bracket         "${H}    int[] a = new int[3];\n    a[0 = 1;$T"
c brace-eof       "${H}    int x = 1;\n  }"
c brace-method    'class Main {\n  static void f() {\n    if (true) {\n      f();\n  }\n  static void g() {}\n}'
c brace-extra     'class Main {\n  static void f() {\n    }\n  }\n  static void g() {}\n}'
c brace-noopen    "${H}    int x = 1;\n    if (x > 0)\n      x++;\n      x++;\n    }$T"
c for-commas      "${H}    for (int i = 0, i < 3, i++) {}$T"
c else-semi       "${H}    int x = 1;\n    if (x > 0); { x++; } else { x--; }$T"
c string-open     "${H}    String s = \"abc;\n    f();$T"
c comment-open    "${H}    /* abc\n    f();$T"
c reserved        "${H}    int goto = 1;$T"
c missing-type    'class Main {\n  static f() {}\n}'
c stray-else      "${H}    else { f(); }$T"
c semi-after-sig  'class Main {\n  static void f(); {\n  }\n}'
c yield-call      "${H}    yield(1);$T"
c var-array       "${H}    var a[] = new int[1];$T"
c gt-ge           "${H}    java.util.List<java.util.List<Integer>>x=null;\n    java.util.List<Integer>=null;$T"
rm -rf "$top"
