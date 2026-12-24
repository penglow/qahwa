# A fast front end inside WebAssembly (E1, D4)

Searched: 2026-12-23. Versions: Rust 1.100.1, Node 22.24.0 (V8 12.4.254.21-node.57), javac 25 (Temurin), Apple M6.

## Question

E1: what makes the fastest front ends fast, and which of those tricks still help inside WebAssembly with `--liftoff-only`? D4: how long do the reading, checking and generating stages take in the WebAssembly build, compared with native?

## Short answer

A flat tree stored in postorder is the trick that clearly pays off under Liftoff: parsing is 2.7x faster than with a boxed tree and the tree is 2.5x smaller. SIMD scanning does not pay on ordinary code. Lexing plus parsing runs at about 175 MB/s under Liftoff, roughly 2.4x slower than native. Checking and code generation do not exist yet, so most of D4 is still open.

## Evidence

Setup: a throwaway Java lexer and parser in `experiments/frontend/`. The input `Methods` is 60,708 bytes, 800 small methods, 28,008 tokens. Times are milliseconds, median of 15 runs after 3 warm-ups. The machine was busy with other agents (load average about 3.6), so treat differences under about 20% as noise. Repeat: `tools/bench sh experiments/frontend/repeat.sh` (report in `target/results.json`, minima included).

| Stage | Native | Wasm, `--liftoff-only` | Wasm, default Node |
|---|---|---|---|
| Lex | 0.087 (min 0.087) | 0.173 (0.171) | 0.161 (0.156) |
| Parse, building the tree | 0.059 (0.057) | 0.173 (0.172) | 0.171 (0.123) |
| Walk the tree (a hash, not a checker) | 0.040 (0.039) | 0.060 (0.040) | 0.066 (0.052) |

- [measured] Under Liftoff, lexing is 2.0x and parsing 2.9x slower than native. Other runs that day gave 1.7x to 3x.
- [measured] The default-Node column comes from an earlier run of the same build.
- [measured] "Default Node" may not have finished optimizing within 18 runs. Do not read it as the optimized speed.
- [measured] The native and Wasm builds produced identical token and tree hashes on all 15 inputs and every variant.

Tree layout, same parser and same information, under Liftoff:

| Tree | Parse | Walk | Bytes |
|---|---|---|---|
| Flat, postorder | 0.173 | 0.060 | 179,224 |
| Flat, with child indexes | 0.247 | 0.109 | 307,236 |
| Boxed nodes | 0.475 | 0.090 | 448,060 |

- [measured] All three rows come from the same run.

Scanning:

- [measured] On `Methods`, lexing took 0.173 with a byte table, 0.272 with SIMD and 0.207 with 64-byte bitmaps. Native SIMD also lost (0.161 against 0.087).
- [measured] On `LongRuns` (104,613 bytes, mostly long strings and comments), bitmaps took 0.039 against 0.073 for the table. SIMD took 0.076.
- [measured] With the flat tree, a bump allocator was equal to or up to 10% faster than dlmalloc (0.346 against 0.385 in the final run).

Cold start, which is what a student's run sees (`experiments/frontend/cold.sh`, 11 fresh processes, parser module of 56.6 KB):

- [measured] Compile and instantiate: 0.19 ms median (min 0.17).
- [measured] First lex, parse and walk of `Methods`: 1.15 ms median (min 1.13) under Liftoff, against about 0.35 ms warm. The likely causes are first-call compilation and memory growth [guessed].

Deep nesting (the prototype is recursive and stops at depth 256):

- [measured] 253 nested parentheses parse; 254 give a depth error. 1,100 parentheses, unary operators, generic types and blocks all give an error, not a crash. A chain of 1,024 `+` parses at depth 3, because left-leaning chains are a loop.
- [measured] With the limit removed (`sh experiments/frontend/depth.sh`), Liftoff with Node's default stack reaches 1,274 parentheses, 2,284 nested `if` blocks or 3,656 bare blocks before `RangeError`. With `--stack-size=7800`: 11,597, 20,780 and 33,250. `RangeError` can be caught by the JavaScript host.
- [measured] javac 25 accepts 1,000 nested parentheses and fails with `StackOverflowError` at 5,000. So a limit of 256 would reject programs javac accepts.

The tricks E1 asks about, inside Wasm under Liftoff:

| Trick | Verdict here |
|---|---|
| Flat tree in arrays | Helps a lot [measured] |
| SIMD scanning | Hurts on ordinary code, helps on long comments and strings [measured] |
| One block freed at once (bump allocator) | Small or no gain with a flat tree [measured] |
| Compact ids, interned names | Used in every variant, so not compared |
| Parsing without recursion | Not measured |

## Where the frontier is

- [read] Zig stores tokens and syntax nodes as separate arrays per field, 5 bytes per token and 13 bytes per node, with no end offsets ([pull request 7920](https://github.com/ziglang/zig/pull/7920), merged 2021). Match the idea.
- [read] Carbon stores the parse tree in postorder, checks it in that order, and parses with an explicit state stack instead of recursion ([parse](https://docs.carbon-lang.dev/toolchain/docs/parse.html), [toolchain](https://docs.carbon-lang.dev/toolchain/docs/)). Match the postorder tree. Skip the state stack for now.
- [read, search summary only] simdjson finds structure in 64-byte blocks turned into bit sets ([paper](https://arxiv.org/abs/1902.08318)). Skip: our own test shows no gain on code-like input.
- [guessed] We found no published front end speeds measured under a baseline Wasm compiler. We did not search thoroughly enough to say none exist.

## Who chose differently

Carbon avoids recursion so that hostile input cannot overflow the stack; we accept a depth limit because it is simpler. Zig keeps child indexes in each node; our postorder layout without them was faster to build and smaller.

## What it means for Qahwa

1. Use one flat postorder tree with numeric ids. Have the checker walk it in order. Do not build boxed nodes.
2. Start with a byte-table lexer. Consider bitmap scanning later, only for comment and string bodies.
3. Keep recursive descent with loops for left-leaning chains. Set the depth limit near javac's (about 2,000 levels), and run the compiler with a larger stack. Catch `RangeError` in the host as a backstop. Later recursive passes use the same stack, so measure them too.
4. Do not spend effort on speeding up lexing and parsing further. Well under 2 ms covers a 60 KB cold run, and student programs are likely much smaller [guessed].
5. Judge performance with fresh-process runs, not warm loops.

## Still unknown

- D4: time for checking and generating, natively and under Liftoff. Time each stage from the first working pipeline.
- Whether the flat tree stays faster when a real checker needs parents or random access to children. Try the checker on it early.
- Cost of interning names and of UTF-8 decoding, separately. Neither was isolated.
- Whether `--stack-size=7800` is safe on Leet70's Linux containers, or whether a Worker with a set stack size is better.
- Parsing without recursion was not measured.
