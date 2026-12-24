# How few passes?

Searched: 2026-12-23. Versions: Node 22.24.0 (V8 12.4), TPDE paper arXiv 2505.22610, JLS 25.

## Question

How few passes over the program are possible, given forward references, inference, definite assignment, whole-program devirtualization, local reuse and WebAssembly's section order? What is the equivalent of TPDE's one analysis pass and one code generation pass?

## Short answer

Each application method body needs **two walks after parsing**: one to check it, one to emit it. Between them sits a whole-program step that reads small per-method summaries, not bodies. Library bodies need neither when they are precompiled. One walk that both checks and emits is possible only by giving up devirtualization and inlining, or by patching code, and is not worth it. [guessed: the cost of the two designs was not measured]

## Evidence

### What forces an order

| Need | Consequence | Mark |
|---|---|---|
| A member may be used before its declaration, in any file | Collect all type names, then supertypes, then member signatures, before any body. These walk declarations only | [read] JLS §6.3, §8.2 |
| `var`, inference, lambdas | Local to a statement. The check walk may visit an argument again while choosing an overload; it is not a second pass (see A1) | [read] §15.12.2, §18.5 |
| Definite assignment and reachability | Defined by the structure of statements. One walk with bit sets should do; the loop rules depend on the end of the body, so check those when the loop closes | rules [read] chapter 16, §14.22; one walk [guessed] |
| Effectively final captures | A later assignment can disqualify an earlier capture: record captures, decide when the variable's scope ends | [read] §4.12.4 |
| Constants | Static finals may refer to later ones in other classes: evaluate on demand with a cycle mark | [read] §15.29, §12.4.1 |
| Devirtualization | "Only one target" is known only when reachability stops growing (see D2). Emit after it | [read] `d2-reachability.md` |
| Inlining | The callee must already be checked | follows from the above |
| GC types | A supertype must have a lower type index than its subtype, even inside one recursion group | [measured] `sections.mjs` |
| Section order | Function section must precede code, types come first. This orders the **output**, not the passes: fill one buffer per section, concatenate at the end | [measured] `sections.mjs` |
| Call indices | Assign at link time and they are known when emitting. Padded 5-byte LEB numbers are also valid if one ever must be patched | [measured] `sections.mjs` |
| Locals declared before the body | Buffer the body, write the local declarations after it | [read] binary format, code section |

### Local reuse needs no liveness pass

[read] Java scopes are nested, and definite assignment guarantees a variable is written before it is read. So a free list per WebAssembly type works during emission: take a slot at the declaration, return it when the scope ends. Scratch temporaries and inlined callees' locals use the same lists. [measured, `f3-locals.md`] On Node 22 Liftoff, a kernel with 13 fresh locals took 8.10 ns per iteration against 1.69 ns with reused slots and 4.12 ns with calls. Reference locals should be nullable so that reuse across scopes validates. [guessed: confirm with the B1 layout]

### TPDE

[read] [TPDE](https://arxiv.org/html/2505.22610) takes SSA input, does one analysis pass (loops, block layout, liveness, use counts) and one pass that selects instructions, allocates registers and encodes (§3.3). On LLVM IR it compiles 8–24x faster than LLVM -O0 with similar run time; the analysis pass is 12% of its time. On WebAssembly inside Wasmtime it compiles 4.27x faster than Cranelift but 1.74x **slower** than Winch, and 37% of its time goes on building Cranelift IR first (§6).

[read] Qahwa's target removes most of that analysis. Java control flow is already structured, so no block layout or loop finding. The engine allocates registers, so no liveness. What Qahwa must analyse instead is whole-program: which classes are instantiated, which methods are reached, which calls have one target.

[guessed] The lesson to take is TPDE's measured one: translating between forms costs more than the analysis. Go from the checked tree to bytes (F4 reached the same recommendation).

## The pass list

| # | Pass | Over | Reads | Writes |
|---|---|---|---|---|
| 1 | Lex | app source bytes | source | token arrays, interned names, matching-bracket links |
| 2 | Parse | app tokens | tokens | flat syntax tree, list of types, members and method body roots |
| 3 | Declare (names, supertypes, signatures) | declarations only | tree headers, prebuilt library tables | class and member tables, hierarchy, override sets |
| 4 | Check | every app body, once | tree, tables | per-node type and symbol, locals, constants, errors; a **summary** per method: calls, virtual sites, allocations, class-initialization triggers, captures, size |
| 5 | Link | summaries only (library summaries prebuilt) | summaries, hierarchy | reachable set, devirtualized sites, inline choices, type order, type, function, field and table indices |
| 6 | Emit | reachable app bodies, once | tree, pass 4 side arrays, pass 5 numbers | code bytes per function, local slots, line positions, strings and globals |
| 7 | Assemble | reachable library bodies and section buffers | precompiled spans, pass 5 numbers | the module, sections in required order |

Pass 4 checks **all** application code, including unreachable methods, because javac reports their errors. It stops before pass 5 if there is any error.

Passes 1 and 2 can be fused (parser pulls tokens) if measurement says so; the prototype keeps them apart and gets bracket links from the lexer. Passes 4 and 6 should stay apart.

## Where the frontier is

TPDE and copy-and-patch are the known results for back ends: one code generation pass, plus analysis where registers need it. For Java to WasmGC no comparable published number was found (not searched exhaustively). Match the shape; copy-and-patch of library bodies (E3) is the part that skips passes entirely.

## Who chose differently

- [read] TPDE's Wasmtime back end pays for an IR translation it does not need (§6).
- [read] J2CL and TeaVM build a tree or SSA form and run separate optimization passes; see H1 and H2. They optimize for output, not for compile time in a run-once setting.
- Winch and Liftoff emit machine code in one pass over Wasm and skip optimization. That works because their input has already been checked and linked.

## What it means for Qahwa

1. Build the seven passes above. Make each a function with explicit input and output arrays, so no pass reaches back.
2. Keep method summaries small and append-only; they are the only thing pass 5 reads, and the format the precompiled library stores.
3. Do not build a per-function IR, liveness or block layout. Add an SSA region only where F4 shows a need.
4. Allocate local slots in pass 6 by scope. Decide inlining in pass 5 using the slot count **after** reuse.
5. Emit each section into its own buffer.

## Still unknown

- The time split between the passes. No end-to-end compiler exists yet (parser timings are E1's subject). Time each pass from the first day, natively and under `--liftoff-only`.
- Whether fusing lexing with parsing, or checking with summary building, matters under Liftoff.
- How often overload resolution re-walks an argument in real student code: count it.
- Whether lowering needs a small rewrite of its own (string switch, pattern switch, `try` with `finally`) or can do it inside pass 6. [guessed: inside]

Repeat: `mise x node@22 -- node experiments/parsing/sections.mjs`.
