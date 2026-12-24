# Local reuse and Liftoff inlining

From the repository root, with Node 22 available through `mise` and the repo's `.tools/bin/wasm-tools` installed, run

```sh
tools/bench mise x node@22 -- node --liftoff-only experiments/locals/run.mjs
```

Each Wasm module exports the same driver. It invokes a kernel once per iteration. The kernel evaluates the same integer helper twice, once with the seed and once with its bitwise complement, then subtracts the results. The driver advances the seed by an odd stride and folds every kernel result into a returned checksum.

| Variant | How the kernel evaluates the helper | Kernel locals before padding |
| --- | --- | ---: |
| `call` | Two direct Wasm calls to one helper | 0 |
| `inline fresh` | Two copies, each with its own argument slot and four temporaries | 10 |
| `inline reused` | Two copies that use the same five slots | 5 |

The first result stays on the Wasm operand stack, so its local slots can be reused for the second copy. Each row adds zero to four unused `i32` locals to sweep the fresh variant from 10 to 14 declared locals without adding work to the Wasm body. Counts exclude parameters. The inline variants differ only in the local declarations and indices.

The runner assembles and strips custom sections in memory. It validates every binary with `wasm-tools validate --features=wasm1` and `WebAssembly.validate`. It compares all outputs, including timed checksums, against a JavaScript reference and checks that the tested seeds produce distinct observable results for the one-iteration and timed cases. It warms each module, then measures 21 runs of one million iterations per module with rotated order. The reported median and minimum include the common Wasm driver loop and the driver-to-kernel call. Byte counts cover the full stripped binary. Compilation and instantiation are outside the timed region.

To inspect the kernel at function index 0 around the boundary, run

```sh
mise x node@22 -- node --liftoff-only --no-wasm-lazy-compilation \
  --print-wasm-code-function-index=0 --input-type=module -e '
    import { assemble } from "./experiments/locals/kernels.mjs";
    for (const [variant, padding] of [["inline fresh", 2], ["inline fresh", 3], ["inline reused", 3]]) {
      console.log(variant, padding);
      new WebAssembly.Module(assemble(variant, padding));
    }
  '
```

See [F3 local-reuse results](../../docs/research/f3-locals.md) for the measured versions, results, and limits of the comparison.
