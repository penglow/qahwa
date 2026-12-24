#!/bin/sh
# lub growth in the real javac: 5 to 7 once each, 8 stopped after 10 s. Hold: about 25 s.
cd "$(dirname "$0")" || exit 1
work=../../.tools/inf-lub; mkdir -p "$work"
javac -proc:none -d "$work" Blowup.java
for n in 5 6 7 8; do java -Xmx1g -Xss8m -cp "$work" Blowup lub "$n" quiet 1 10000 | head -4; done
