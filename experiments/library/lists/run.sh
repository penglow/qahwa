#!/bin/sh
# What lists, inner classes and wrong generics do in the JDK. Prints everything.
cd "$(dirname "$0")" || exit 1
out=$(mktemp -d)
jdk() { mise x java@temurin-25 -- "$@"; }
jdk javac -nowarn -Xlint:none -d "$out" Members.java Lists.java Inner.java
for c in Members Lists Inner; do echo "== $c"; jdk java -cp "$out" $c 2>&1; done
echo "== Wrong"; jdk javac -XDrawDiagnostics -d "$out" Wrong.java 2>&1
rm -r "$out"
