# JDK oracle experiment

From the repository root, rebuild and compare the runtime and rejection probes.

```sh
mise x java@25 -- sh -c 'python3 -B experiments/testing/oracle/oracle.py build && python3 -B experiments/testing/oracle/oracle.py diagnostics && python3 -B experiments/testing/oracle/oracle.py traps'
```

Verified with Temurin 25.0.5.1+2 and Python 3.14.10 on macOS arm64. The reference is a stock `javac -XDrawDiagnostics` compile followed, on success, by a fresh `java -cp` run. `diagnostics` checks ordered file, line, column, and error keys for the three rejection fixtures, both with default phases and with `--should-stop=ifError=FLOW`. `traps` checks stdout, stderr, and exit status for the default server. It compares the `-g` run of `Messages` against a fresh stock `-g` compile as well.

The `-g` and source-file launcher columns compare against the default stock compile. Differences there are observations. `Unstable` deliberately prints unspecified iteration order and hash values, so its output equality is observational too. The in-process server executes fixture code and is intended for trusted fixtures. Use `tools/bench` for timing comparisons. Generated classes and temporary runner files live under ignored `target/`.
