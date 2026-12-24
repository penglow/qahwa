# javac behavior

What the real `javac` and the Eclipse compiler (ECJ) do on small programs. Used by notes A3 to A6 in `docs/research/`.

## Repeat

From the repository root. This compiles all 417 programs and rewrites `results/*.out` in a few seconds:

```
E=$PWD/experiments/javac-behavior; export ECJ_JAR=/tmp/qahwa-javac-behavior/ecj-3.47.0.jar; for f in spec-diffs follow-ups phases cascades students; do (mkdir -p /tmp/qahwa-snippets/$f && cd /tmp/qahwa-snippets/$f && mise x java@temurin-25 -- java $E/Snippets.java $E/$f.txt -run > $E/results/$f.out 2>&1); done
```

Leave out `ECJ_JAR` to run `javac` only. The jar is ECJ 3.47.0 from Maven Central (`org.eclipse.jdt:ecj:3.47.0`), SHA-256 `3f3b20eb897228435ed74d7f15de7a2ca637af3156a46e1000a61230bde70562`. It is not in the repository.

`Snippets.java` also takes a name filter after the file, `-src` to print each program, and `-tally` to count error codes. It writes its working files to the current directory, so run it from an empty one.

## Files

| File | Programs | What it shows | Note |
|---|---:|---|---|
| `spec-diffs.txt` | 73 | programs where `javac` and the specification are said to differ | A5 |
| `follow-ups.txt` | 29 | how far the interesting differences reach | A5 |
| `phases.txt` | 69 | which errors hide which others | A6 |
| `cascades.txt` | 18 | errors printed when many lines depend on one mistake | A6 |
| `students.txt` | 228 | typical student mistakes, one per program | A6 |

The `JLS:` labels in `spec-diffs.txt` come from bug reports and are not all right. The two labels for 8391610 (exceptions in switch guards) are the wrong way round. Note A5 says which labels were checked against the text.

## Other experiments here

- `hostile.py` writes `results/hostile.md`: inputs that make a type checker run forever or overflow. Used by A3. Run `python3 experiments/javac-behavior/hostile.py --help` for its options.
- `casts/`: which casts `javac` inserts. Used by A4.

## Versions

Temurin 25.0.5.1+2, ECJ 3.47.0, macOS on Apple silicon. Nothing here is timed.
