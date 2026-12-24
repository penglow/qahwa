# D2. Reachability through virtual calls and class initialization

Searched: 2026-12-23. Measured with Python 3.14.10 and Temurin 25.0.5.1+2. Repeat with `sh experiments/library/repeat.sh`.

## Question

Which library methods must be kept when both new receiver types and new virtual call sites can become reachable while traversing the program?

## Short answer

Use a closed-world worklist. A new virtual site must see already discovered compatible receiver types, and a new receiver type must see already discovered compatible sites. Each target can reveal more calls and allocations. A class literal, class initialization and receiver allocation are distinct events.

## Evidence

**[read]** Virtual and interface dispatch selects an implementation from the actual receiver class and its supertypes. For initialization, instance creation, invocations of static methods declared by the type, writes to its static fields and reads of its non-constant static fields are active uses. A class also initializes its superclass and the prescribed superinterfaces that declare defaults, including synthetic defaults. An interface's own initialization does not recursively initialize all of its superinterfaces. A class literal does not cause initialization. [JLS 25 §§12.4.1–12.4.2](https://docs.oracle.com/javase/specs/jls/se25/html/jls-12.html#jls-12.4.1), [§15.8.2](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.8.2), [§15.12.4.4](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.12.4.4).

**[measured]** [`reachability.py`](../../experiments/library/reachability.py) visits the same graph twice. In one traversal it discovers `Base.value` before the `Live` allocation, and in the other it discovers `Live` first. Both retain the same 11 modeled method and initializer nodes, including `Live.value` and its transitive `Library.answer` callee. Removing the corresponding replay in each traversal drops exactly those two nodes. `Dead` is mentioned as a class literal and its initializer and override stay out. `Dormant.touch` and `Dormant.<clinit>` stay in, and `Dormant.value` stays out because no `Dormant` is allocated. The Python fixture pre-resolves dispatch and models only the relevant edges, so it tests the traversal rather than Java name lookup or call lowering.

**[measured]** The companion [Java program](../../experiments/library/Reachability.java) returned `42` and logged `base default live dormant`. The execution order has `make()` allocate the receiver before any actual virtual invocation. The two orders above are discovery orders during static analysis. The Python initializer edges model membership. Java's runtime handles their ordering and once-only execution in this fixture.

## Where the frontier is

**[read]** The evaluated RTA variant in GraalVM Native Image reduced analysis time by 64% and overall build time by 35% on Spring Petclinic, with a 15% larger image than points-to analysis. The results establish a precision-and-build-time tradeoff for a large native application. The Qahwa fixture supplies neither a speed comparison nor an estimate for small Wasm programs. [Stefanović et al., MPLR 2023, §2.2 and Evaluation](https://codrutstancu.com/papers/3617651.3622980.pdf).

## Who chose differently

**[read]** GraalVM Native Image normally tracks receiver flow with points-to analysis. Its 2025 ECOOP work describes flow-sensitive local analysis and saturation to bound cost. TeaVM has a cheaper fast mode that resolves virtual calls from propagated types, including handling array receivers, and a precise analyzer for finer dependency information. Either system can use finer information than a single instantiated-type set for the whole program. [ECOOP 2025, GraalVM points-to discussion](https://drops.dagstuhl.de/storage/00lipics/lipics-vol333-ecoop2025/html/LIPIcs.ECOOP.2025.19/LIPIcs.ECOOP.2025.19.html), [TeaVM fast virtual consumer, `consume`](https://github.com/konsoletyper/teavm/blob/fc0abd2ce732dc7e1b1cd3753e97915c0ebe66ae/core/src/main/java/org/teavm/dependency/FastVirtualCallConsumer.java), [TeaVM precise analyzer](https://github.com/konsoletyper/teavm/blob/fc0abd2ce732dc7e1b1cd3753e97915c0ebe66ae/core/src/main/java/org/teavm/dependency/PreciseDependencyAnalyzer.java).

## What it means for Qahwa

Model direct calls, virtual sites, allocation, initializer triggers and metadata references explicitly in checked-body summaries. Start from the app entry and any required runtime or host roots. Include compiler-generated forms such as bridges, lambda objects, boxing and exception paths in the same closure. Keep the static member's declaring type for initialization. Treat dispatch-table entries conservatively until the fixed point, then assign final IDs. Keeping an initializer reachable permits the runtime to execute it when Java requires active use.

## Still unknown

How much receiver imprecision remains in Leet70 workloads and whether indexing pending sites by receiver supertype pays off. Add fixtures for inherited defaults and covariant bridges, initializers allocating more receivers during analysis, arrays, failed/cyclic initialization, and hidden runtime roots. Compare the resulting execution and retained bytes with a baseline that retains every possible implementation of each reachable virtual signature.
