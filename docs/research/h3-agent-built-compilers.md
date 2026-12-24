# Agent-built compilers

Searched: 2026-12-23. Versions: TinyMonOS and Typed Template Fuzzing (arXiv v1), tsrs 0.14.0 in the October report, Anthropic's February C compiler report. Results below are reported by the authors.

## Question

What have agents built, how did teams keep compiler work moving, and which checks should Qahwa try?

## Short answer

Recent projects show two ways to keep a large implementation verifiable. TinyMonOS used several small oracles before switching its build over to its own toolchain. The tsrs team fixed package boundaries and compared outputs with a pinned TypeScript compiler throughout the port. Anthropic's C compiler shows how to split a failing whole-program build into smaller jobs once progress stalls.

For Qahwa, start with a fast reference comparison at the source boundary and preserve the failing source through every reduction. Compare output behavior on the JDK and in Node. Record each performance experiment with its inputs, exact settings and correctness result.

## Evidence

- [read] **TinyMonOS, November 2026.** One Claude Sonnet 5 session built a small x86 OS and a toolchain for its C dialect. Its final bootstrap produced byte-identical second and third generations. The author reports 6.2 hours of agent activity replacing the host tools, spread across four days. The experiment first checked its kernel rewrite with GCC, compared flat linker output against `objcopy`, and used the bootstrap fixed point after switching over. Four scripted checks ran 125 times, with 23 failures. Serial-console output and timeouts made failures visible to the agent, including hangs and crashes. [TinyMonOS §§3–5](https://arxiv.org/html/2611.38658v1#S5)
- [read] **tsrs, October 2026.** The authors describe an agent-led Rust port of the existing TypeScript Go compiler. They pinned the upstream implementation, agreed on package interfaces before filling in implementations, and reused the upstream conformance suite. After adding a type printer the initial comparison reached 13,458 of 13,462 matching error baselines. Later they found a change that passed the suite while dropping diagnostics. They profiled and made one change at a time, checking output parity before measuring. The initial report gives 2.5–5× faster checking and roughly one third of the memory across 17 public projects at matched compiler revision and worker count. These are measurements for TypeScript, using a port with the reference implementation available. [Owner engineering, “The loop,” “Numbers” and the coverage discussion](https://building.owner.com/tsrs)
- [read] **Anthropic's C compiler, February 2026.** Sixteen Opus 4.6 agents built a Rust compiler in nearly 2,000 sessions over two weeks. The reported Linux 6.9 build reached x86, ARM and RISC-V. The x86 real-mode step still used GCC, and the demonstration used GCC's assembler and linker. When agents converged on the same kernel failure, the researcher mixed GCC-built and agent-compiled translation units to isolate files. Interacting files still needed delta debugging. The work split compiler throughput and generated-code efficiency into separate jobs. The author reports that generated code remained slower than unoptimized GCC output. [Anthropic, “Running Claude in parallel” and “Stress testing the limits of agent teams”](https://www.anthropic.com/research/building-c-compiler)
- [read] **Typed Template Fuzzing, October 2026.** The authors used model-generated typed templates with ordinary mutation and instantiation afterward. Their Java experiment produced 39,800 valid, distinct mutants out of 43,573 (91.3%). It was more likely to generate valid Java than Fuzz4All in that setup, yet had slightly lower line coverage there. The paper lists 97.10% validity for the Java-specific Hephaestus in its comparison. Validity and useful new coverage need separate measures. [Typed Template Fuzzing §5, Tables 5 and 6](https://arxiv.org/html/2610.31342v1)

## Where the frontier is

[read] The strongest evidence here covers three different challenges. Anthropic built a kernel-scale C prototype from scratch, TinyMonOS closed the bootstrap loop for a small dialect, and tsrs measured a competitive checker for an established language. The studies had different scope, models, time budgets and access to reference code. Qahwa can match their checks for observable behavior and raise the bar with Java diagnostics, Wasm validation and separate Liftoff compile and run measurements. The published speedups give no estimate for a Java 25 compiler running in Wasm.

## Who chose differently, and why

[read] TinyMonOS moved from a working reference build to a self-hosted fixed point as it replaced the host tools. Anthropic kept GCC in the test harness to isolate failures in a much larger existing program. tsrs kept its reference in the loop to track upstream behavior. Qahwa can keep JDK 25 as a test oracle from the first milestone and compare repeated Qahwa builds for determinism. Independent behavior checks still matter because a deterministic compiler can deterministically miscompile a program.

## What it means for Qahwa

| Idea to test | First check |
|---|---|
| Validate the test harness itself | Feed the harness four deliberately bad outcomes: a wrong value, a wrong rejection, a trap where Java catches an exception, and a timeout. Require separate verdicts and save the input, seed and command with each failure. |
| Give each failure an owner and a reproducible case | Route discrepancies by first observable stage: acceptance and diagnostics, Wasm validation, or execution. Minimize the set of source files, then reduce within files while preserving the same discrepancy. Java and Wasm outputs give the comparison at the source boundary, so no object-file ABI is needed. |
| Make regressions visible during optimization | For one control-flow kernel, compare optimized and unoptimized output against the JDK and validate both modules. Check repeatable Wasm bytes within each build mode, then use `tools/bench` to report first and later compile time, first run time, and raw byte size. |
| Apply typed templates to the hard type rules | During generics work, compare a small deterministic corpus of typed holes and deliberately invalid mutations against the ordinary generator at equal test time. Record distinct programs, valid fraction, JLS rows exercised and unique mismatches after reduction. |

## Still unknown

- How much work stage-based routing saves on failures that cross phase boundaries. When milestone 1 has a compiler, record time to a minimized case on the first few real discrepancies and check whether the recorded stage led to the fix.
- Whether a fast rotating sample catches regressions in the same areas as the full suite. Compare their results on deliberate output and diagnostic faults before relying on the short check during development.
- Whether typed templates reach more inference cases than grammar generation at the same cost. Compare once generic overload resolution exists, using the same time budget and oracle.
