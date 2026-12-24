# Research pause, 23 December 2026

Reconstructed from the 11 interrupted sessions and the working tree. These are leads to verify. No benchmark result here is ready to guide the design. The [research index](README.md) maps each topic to its planned notes.

Each directory below is under `experiments/`. The drafts and experiments are untracked in this checkout. Preserve them before switching machines. Some scratch output is in `/tmp/qahwa-*` and may disappear.

| Directory | Where to resume |
|---|---|
| inference | Retry BodyChecks.java now that the file exists. Run each Blowup.java family in a separate process with a timeout. The nested overload case stalled at depth 16. Save the type traces for A1–A2. |
| javac-behavior | Reconcile the count for the 52 spec comparison programs in spec-diffs.txt. Check the hostile-input report in /tmp/qahwa-javac-behavior against the cast and diagnostic fixtures. |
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
