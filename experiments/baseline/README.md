# Baseline: javac + TeaVM as Leet70 runs them

One command (all 25 Java answers: sizes, compile and case times, memory; about 6 s):

```
tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/baseline/all.mjs
```

Versions: Node 22.24.0, Temurin 25.0.5.1 (`javac`/`java`), wasm-tools from `tools/setup`, Leet70 `main` at 8fc93cf4.

Every script reads a **copy** of Leet70 (never the checkout) from `$LEET70`, default `/tmp/qahwa-leet70-new`. It needs `code-runner/`, `src/`, `question-bank/` and `tests/fixtures/`. None of Leet70's files are stored here.

Prefix each with `tools/bench mise x node@22.24.0 java@temurin-25 -- node --liftoff-only experiments/baseline/`:

| Script | What it does |
|---|---|
| `all.mjs` | All Java answers in one compiler process |
| `compile.mjs` | Cold and warm, 3 rounds, answers 1, 13, 25 (30 s budget) |
| `bench.mjs` | Our 20 programs in `bench/` against the JDK; `ROUNDS=1` fits in 30 s |
| `probes.mjs` | 77 behaviour probes against the JDK; `--follow-ups` for variants; names select a subset |
| `verify.mjs` | Checks the instrumented path against Leet70's own runner (passed: 12 results and one error matched) |
| `memory.mjs` | Heap over hundreds of compiles (**not run**; takes minutes) |

Not timing, so no lock needed:

| Script | What it does |
|---|---|
| `classify.mjs` | Sorts the saved probe mismatches by cause |
| `libs.mjs` | Counts library classes and methods the programs refer to |
| `gc-limit.mjs` | How much WasmGC data a worker can hold (add `--max-old-space-size=256` to the node flags) |

Early unchecked trial runs were moved out of the repository to `.tools/` (they named Leet70 questions).
