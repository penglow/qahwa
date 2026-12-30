# Probes for sealed types and pattern switches

Run from the repository root with JDK 25 (Temurin 25.0.5.1+2):

```sh
python3 experiments/sealed/casts.py
python3 experiments/sealed/casts.py --compiler 'COMMAND'
python3 experiments/sealed/families.py
python3 experiments/sealed/families.py --compiler 'COMMAND'
java experiments/sealed/SwitchProbe.java
```

- `casts.py`: generates random families of sealed/final/non-sealed classes, interfaces,
  records and enums with a fixed seed, writes every pair `(T) s` and `s instanceof T` as its
  own program, and prints javac's answer (`ok` or `line:column: key`) for each pair. The default
  seed and family count give 648 pairs. `--compiler` takes the compiler command contract of
  `tools/tests check` (`COMMAND compile FILE.java OUT.wasm`) and prints the pairs that differ.
- `families.py`: generates random sealed families (interfaces, abstract/concrete sealed
  classes, nested record patterns, pairs, generics, enums, diamond shapes, intersections,
  type variables) and random switches in expression and statement, arrow and colon forms.
  Each line is `<id> <form> <family> => <answer>` with javac's first error key (`ok`,
  `not.exhaustive`, `not.exhaustive.statement`, ...). `--print-source` prints each program
  too; `--compiler` compares with another compiler.
- `SwitchProbe.java`: prints the run-time facts about null, MatchException, accessor call
  order, merging of cases, guards and stack-trace lines.

No library or compiler source was read; every answer comes from running the JDK.
