# E8. Virtual calls and inlining in stored library code

Searched: 23 December 2026 (experiment only, no literature search). Versions: Node 22.24.0 (V8 12.4.254.21) with `--liftoff-only`; wasm-tools 1.264.0; Apple M6, macOS arm64. Repeat: `tools/bench mise x node@22 -- node --liftoff-only experiments/holes/run.mjs time`.

## Question

[Design section 5](../design.md) has two untested ideas for library bodies stored as WebAssembly with holes. Can one stored body take whichever form of virtual call the program needs? Can a stored body be inlined by editing only its holes?

## Short answer

Yes to both, with three rules for stored code (below). One `indexOf` body worked with 0, 1, 2, 3, 4 and 6 targets. A stored `ArrayList.get` was inlined twice into one loop and went from 2.1 to 1.3 ns per element. The weak point is size: a hole costs 2.1 bytes on average, and more than half of that is local numbers. Only methods small enough to inline should pay for those.

## Evidence

### Virtual call holes

[measured] The stored `indexOf(Object)` keeps the receiver in a local, pushes receiver and argument, then has one hole (method `equals`, line, receiver's local). The linker writes:

| Targets | What goes in the hole | Linked `indexOf` | ns per element, minimum of run 1 / run 2 |
|---:|---|---:|---:|
| 0 | `unreachable` | 77 B | not timed |
| 1 | `call` | 78 B | 2.71 / 2.78 |
| 1, inlined | the body of `equals` | not recorded | 2.02 / 2.07 |
| 2 | class number test, two calls | 93 B | 2.96 / 3.01 |
| 3 | two tests, three calls | 108 B | not timed |
| 4 | three tests, four calls | 123 B | 3.27 / 3.23 |
| 6 | class number + offset, `call_indirect` | 85 B | 3.92 / 3.96 |

- The comparisons need no extra locals. The arguments stay on the operand stack and enter each `if` as block parameters, because an `if` may name a function type as its block type.
- With 200 types and functions in front, indices take two bytes and the same stored bodies still link and run.
- Times include the loop. Each call to `indexOf` used one receiver throughout, so this is not a test of mixed receivers.

### Inlining stored bodies

[measured] The stored `get` has a null check and a bounds check with separate cold exits, and an early return from inside two blocks. To inline it, the linker:

1. pops the arguments into locals, last one first;
2. opens a block with the method's result type;
3. copies the body, mapping each local number;
4. writes `br depth` where the plain copy has `return`;
5. closes the block.

Branches inside the body do not change: their depths are relative and never leave the body.

| Two `get` calls per step | Bytes of caller | Locals | Median, run 1 / 2 | Minimum, run 1 / 2 |
|---|---:|---:|---:|---:|
| plain calls | 77 | 2 | 2.14 / 2.61 ns | 2.09 / 2.14 ns |
| inlined, fresh locals | 175 | 6 | 1.32 / 1.61 ns | 1.26 / 1.28 ns |
| inlined, reused locals | 170 | 4 | 1.30 / 1.55 ns | 1.27 / 1.29 ns |

Times are per `get`, with its share of the loop, from 21 samples per run. Other agents were working on the machine, so prefer the minimums. Each inlined `get` adds about 47 bytes to the caller.

[measured] All 1,464 checks passed over 36 modules. They cover:

- index too large, negative index, null list, and a null element;
- a value waiting on the caller's operand stack while the inlined body runs;
- a body that returns from inside its own `try`, with a failing `get` inlined under that handler, all inlined into a caller (the handler was a catch-all, not our tag);
- a null receiver, tested after the arguments and just before the virtual hole;
- two copies sharing locals, and `equals` inlined into `indexOf` inlined into a caller;
- the place of each failure: the offset in the engine's stack trace matched the linker's position map, including the chain of inlined methods.

### What the stored format needs

| Hole | Record holds | Bytes here | Tested |
|---|---|---:|---|
| Local number | stored local number | 2 | yes |
| Type index (unsigned) | type name | 2 | yes |
| Heap type or block type (signed) | type name | 2 | yes |
| Class number (signed constant) | class name | 2 | yes |
| Return | number of blocks open there | 2 | yes |
| Direct call | method, line | 3 | yes |
| Virtual call | method, line, receiver's local | 4 | yes |
| Global, string, interface range | name | 2 [guessed] | no |

- A record is the distance from the previous hole (1 byte), kind and operand together (1 byte), then the extras. Operands of 15 and up take another byte. A real library has more names, so expect 3 bytes for most type and call holes [guessed].
- The hole replaces the whole instruction for calls and returns, because the instruction changes. For the others it replaces only the number.
- **Also stored per body:** parameter types, local types and result type. They contain type names too. They are not counted in the sizes below.
- **Position table:** no offsets need storing. In these bodies every place that can throw is a call, so the line sits in the call's record and the linker notes the offset as it writes. One virtual call can give several entries with the same line. A stored `throw` instruction would need a line as well.

| Body | Linked | Fixed bytes | Records | Holes | Records for locals |
|---|---:|---:|---:|---:|---:|
| `indexOf` | 78 | 54 | 40 | 19 | 24 |
| `get` | 39 | 25 | 22 | 10 | 8 |
| caller `sum` | 77 | 51 | 42 | 20 | 28 |
| caller `find2` | 19 | 9 | 14 | 6 | 8 |
| `equals` | 36 | 26 | 16 | 8 | 6 |
| **Total** | **249** | **165** | **134** | **63** | **74** |

Stored size is 299 bytes, 20% more than linked. Writing local numbers as fixed bytes would make it about 262, 5% more (calculated, not built).

### Where the idea breaks

1. **[measured] Code that relies on cleared locals.** WebAssembly sets locals to zero on entry to a function, not to an inlined block. A body relying on that returned 15 instead of 10 once its slot was reused. With fresh slots it still failed inside a loop: 30 instead of 15. Writing the zero explicitly fixed both.
2. **[measured] A target that takes its own class as receiver.** The hole comes after the arguments, so the receiver is buried under them and cannot be cast there. The validator rejected both the call and the inlined form.
3. **[measured] One added number is not enough to shift locals.** Reuse needs slots of matching types, so the linker used a small map from stored local to slot. It costs no stored bytes.
4. **[guessed] Recursion.** The linker follows its inlining choices blindly, so pass 5 must never choose a cycle.

## Where the frontier is

Not searched for this note. [E3](e3-precompiled-library.md) covers related work on copying precompiled code.

## Who chose differently

Not searched. E3 describes LLVM's linking format, which fills in numbers but keeps the instructions.

## What it means for Qahwa

Keep code with holes as the plan, and remove the [idea] label from both points. Rules for stored code:

1. **Set every local before reading it.** The build tool that makes the library should check this.
2. **All targets of a virtual method share one function type,** with the receiver as declared in the base class, and cast it on entry. This is already the rule in [B2](b2-interface-calls-and-type-tests.md) for table calls; it must hold for direct calls from stored code too.
3. **Keep the receiver of a virtual call in a local,** and test it for null after the arguments, because Java evaluates the arguments first. This form is tested.
4. **Two kinds of stored body.** Small methods get holes for locals and returns. The rest keep both as fixed bytes and cannot be inlined.
5. **One routine, "call method M here",** decides between call and inline for direct holes, for each branch of a comparison, and for the student's own code.

The fallback to checked trees is not needed for correctness. Size is still open, so risk 1 in the design stays.

## Still unknown

- Size and link speed on real library code. These are small hand-written bodies, and the linker is JavaScript. Milestone 2's `String`, `StringBuilder` and `ArrayList` will tell.
- The cost of the cast on entry when there is only one target. A second body entry without the cast would avoid it, at the price of more code.
- First-run time. All timings are from warm loops.
