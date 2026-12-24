# Research pause, 23 December 2026

Reconstructed from the 11 interrupted sessions and the working tree. These are leads to verify. No benchmark result here is ready to guide the design. The [research index](README.md) maps each topic to its planned notes.

Each directory below is under `experiments/`. The drafts and experiments are untracked in this checkout. Preserve them before switching machines. Some scratch output is in `/tmp/qahwa-*` and may disappear.

| Directory | Where to resume |
|---|---|
| inference | Check whether BodyChecks.java finished. Keep Blowup.java timings separate from verbose diagnostics and bound both runs. Save the type traces for A1–A2. |
| javac-behavior | Reconcile the count for the 52 spec comparison programs in spec-diffs.txt. Regenerate the hostile-input report. Only its header survived. |
| objects | Check that array.copy really copies the requested length. The 8 and 1,024 character trials took nearly the same time. Finish the string comparison and repeat the quick dispatch and allocation runs. |
| failures | Compare br_on_null with ref.is_null in loops. Verify that shared exception exits preserve the failing source location. Finish stack and trace probes. |
| library | Check branch depths in the lowering code, then finish the linker that expands tokens to Wasm. Compare the stored forms on the same input. |
| frontend | Rebuild the Rust parser natively and for Wasm after the recursion limit edit. Check deeply nested expressions and classify the module descriptors and templates skipped in the first corpus run. |
| optimizer | Add a controlled local reuse comparison. Separate first-call costs from repeated runs and check the effect of unused functions and Binaryen passes. |
| liftoff | Fix inputs that converge to constants before trusting the microbenchmarks. Recheck nullable field costs and separate lazy compilation, eager compilation and instantiation in startup.mjs. |
| testing | Recheck the Messages fixture and compare the oracle with stock javac on mixed syntax and flow errors. Verify the JLS sentence identifiers using # to avoid subsection collisions. |
| prior-art | Finish checking the figures in [H2](h2-other-java-to-wasm.md) and the open questions in [H1](h1-j2cl.md). H3 on agent-built compilers is missing from disk. |
| baseline | Check compact Java 25 main handling and classify the JDK mismatches in results/probes.json before interpreting them. Confirm which benchmark rounds finished and document the Leet70 interface. |

When work resumes, record a repeat command in each experiment's README and serialize timing runs with `tools/bench`. Keep trial results separate from verified measurements.

## Evidence recovered from the sessions

“Saved” means the output was still present locally at handoff. “Reported” means the agent described the result in chat. Neither means the experiment was repeated during handoff.

### Java and testing

- **Inference, saved.** In `/tmp/qahwa-inference/blowup.txt`, the least-upper-bound test passes two classes with shared interfaces to Arrays.asList. Six interfaces took 553 ms, seven took 6.7 s and eight exceeded 10 s. The agent separately corrected its earlier nested-overload diagnosis. Verbose resolution notes stalled there. Use `traces/T3Null.java` to check the reported unexpected unboxing of a null conditional arm against JLS §15.25.
- **Checker, saved.** `/tmp/qahwa-javac-behavior/` contains spec-diffs.out and students.out. Keep compiler acceptance, inserted runtime casts and recovery diagnostics separate when summarizing them. The casts directory includes heap pollution cases.
- **Front end, reported.** The parser matched brackets up front and kept each greater-than sign as a separate token to handle generic types. The agent reported a first pass over 10,482 files. Check the excluded module and template inputs before quoting coverage. The prototype stops at its first error, so the run says little about recovery.
- **Testing, reported.** On one mixed-error fixture, javac reported three errors normally and eight with `--should-stop=ifError=FLOW`. Use default javac as the reference for visible diagnostics. Test the extra flag separately for collecting more errors.

### Runtime and speed

- **Objects, saved.** `results/dispatch-quick.txt` under the objects experiment used one process. For one target on Node 22 Liftoff, the reported medians were 1.15 ns for a direct call, 1.98 ns for call_indirect and 2.42 ns for call_ref. Some overhead-adjusted values elsewhere went negative. Repeat before selecting a dispatch design.
- **Failures, reported.** The agent saw exnref work without flags from Node 22.19.0 and a later threshold of 22.22.3 for JSTag with try_table. Verify both with c1-support.mjs. The saved catch22.txt and catch26.txt in `/tmp/qahwa-failures/` distinguish direct calls from calls crossing JavaScript frames.
- **Library, saved.** `/tmp/qahwa-library/count.txt` lists 41,417 bytes of packed signatures for the sampled API, 18,078 after deflate and 15,112 after xz. This excludes implementations. The planned comparison covers typed trees, tokens expanded at link time and relocatable code.
- **Liftoff, reported.** A call rose from about 0.8 to 6.6 ns when locals increased from 12 to 13. Check the generated code and repeat on the target architecture before treating that count as a threshold.
- **Optimizer, reported.** Three levels of inlining slowed one workload until the agent reused locals. Repeat with identical bodies and only local allocation changed. Compare with the Liftoff experiment above. First-call cost matters for programs run once.

### Comparisons

- **Prior art, saved.** H1 is a source review of J2CL. The agent did not run it. H2 and the prior-art scripts cover local comparisons including ravac and xcc. Keep their different inputs and outputs explicit. H2 refers to a baseline note that has yet to be written.
- **Leet70, saved.** The baseline report in `results/probes.json` records 30 exact matches among 77 targeted probes. Several differences concern collection iteration order. Separate those from exception behavior and harness issues before counting bugs. The agent reported running all 20 benchmark programs on the JDK. The compile log in `/tmp/qb/` was empty, so completion of the five-round run is unconfirmed.
