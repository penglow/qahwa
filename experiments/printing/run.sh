#!/bin/sh
# Compare Num and Ints with the JDK; the parts run side by side. Usage: run.sh [count]
cd "$(dirname "$0")" || exit 1
out=$(mktemp -d /tmp/qahwa-printing.XXXXXX)
java() { mise x java@temurin-25 -- "$@"; }
java javac -d "$out" *.java || exit 1
for part in double float special parse; do
  java java -XX:+UseSerialGC -cp "$out" Check "${1:-10000000}" $part &
done
java java -XX:+UseSerialGC -cp "$out" CheckText 50000 &
wait
../../tools/bench mise x java@temurin-25 -- timeout 30 java -cp "$out" Bench
java javap -c -p -cp "$out" Num > "$out/Num.txt"; ls -l "$out/Num.class"
