#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"

mise x java@25 -- java Initialization.java 2>&1 | diff -u expected.txt -
printf '%s\n' 'JDK 25 output matched expected.txt'
