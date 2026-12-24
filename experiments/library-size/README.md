# Library code size

Question and results: [`docs/research/e9-library-code-size.md`](../../docs/research/e9-library-code-size.md).

Repeat, from the repository root:

```sh
experiments/library-size/run.sh
```

It takes a few seconds, times nothing, and writes only to `/tmp/qahwa-libsize`.

| File | What it is |
|---|---|
| `lib/*.java` | our own `StringBuilder` (`Text`), `ArrayList` (`Items`), `HashMap` (`Table`) and number code (`Numbers`), written from the public API documentation |
| `lib/Check.java` | random comparison with the JDK |
| `tool/Measure.java` | throwaway translator from `javac`'s checked tree (public `com.sun.source` API) to WebAssembly with holes and to a compact tree; prints the sizes |
| `tool/Count.java` | counts the JDK's methods for the planned library list |
| `methods.csv` | sizes per method, from the run on 23 December 2026 |

`run.sh` prints two tables. In the second, null checks on array fields are removed.

Limits: the WebAssembly is validated but never run, and the tree has no decoder. `HashMap` has no tree buckets.

Versions: Temurin 25 through mise, wasm-tools 1.264.0 in `.tools/bin`.
