# Testing experiments

From the repository root, run all checks (tested with Python 3.14.10 and Temurin 25.0.5.1+2, macOS arm64).

```sh
mkdir -p .tools/testing-tmp && TMPDIR="$PWD/.tools/testing-tmp" mise x java@temurin-25 -- sh -c 'python3 -B experiments/testing/oracle/oracle.py build && python3 -B experiments/testing/oracle/oracle.py diagnostics && python3 -B experiments/testing/oracle/oracle.py traps && python3 -B -m unittest discover -s experiments/testing/jls -v && python3 -B experiments/testing/jls/jls.py report experiments/testing/oracle/traps'
```

The [oracle](oracle/README.md) compares stock JDK results with the fast harness. The [JLS index](jls/README.md) checks rule references against Java SE 25. Expected probe differences print as `DIFFERENT`. The speed comparison is separate: `tools/bench mise x java@temurin-25 -- python3 -B experiments/testing/oracle/bench.py`. The command exits nonzero on a regression in the checked comparisons.
