#!/bin/sh
# Does the host's JavaScript Math give the same bits as Java's Math and StrictMath?
set -eu
cd "$(dirname "$0")/../../.."
mise x java@temurin-25 -- java -version
mise x java@temurin-25 -- java experiments/library/math/MathBits.java | mise x node@22 -- node experiments/library/math/compare.mjs
