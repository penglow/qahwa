# Prior-art measurements

Run from the repository root with the existing artifacts.

```sh
tools/bench experiments/prior-art/run.sh
```

The command reads `/tmp/qahwa-prior` by default. Set `PRIOR` if the artifacts are elsewhere. It needs the unpacked [xcc demo bundle](https://tyfkda.github.io/xcc/wccfiles.zip) in `xccdemo/`, the ravac checkout at `359f4c5d` and its existing release executable at `ravac-target/release/ravac`, and the Virgil checkout at `270a8c0d` with its bundled `bin/Aeneas.jar`. Use the installed mise Node 22 and Temurin 25 (or set `JAVA_HOME` to the JDK to test). The command reports the installed versions and hashes the binaries and archives. It writes temporary output under `.tools/`. The demo bundle URL is mutable, so match the hashes for a comparison with this run.

## Repeat on 2026-12-23

Apple M6, macOS 27.2.1 (26B7131), Node 22.24.0, Temurin 25.0.5.1+2. Each Java timing includes a new compiler process after one discarded warm-up. The command checks that both compilers' outputs print the expected results on the JDK. The xcc compiler stays in Wasm. Its first compile is the first instance after loading the module in a fresh Node process, and later compiles instantiate the same module again. File I/O and instantiation are included in compile timing. Node startup, loading the module and running the output are outside that interval. The output prints `Hello` as expected.

| Measurement | Compiler bytes | Median | Minimum |
|---|---:|---:|---:|
| xcc compiler read and module creation, Liftoff (5 processes) | 348,977 | 0.43 ms | 0.41 ms |
| xcc first compile after load, Liftoff (5 processes) | | 5.86 ms | 5.61 ms |
| xcc later compiles, Liftoff (19 per process) | | 1.99 ms | 1.78 ms |
| ravac, `Hello.java` (20 processes) | 14,505,488 | 4.7 ms | 4.0 ms |
| ravac, `Words.java` (20 processes) | | 7.2 ms | 6.9 ms |
| javac, `Hello.java` (7 processes) | | 163.5 ms | 152.9 ms |
| javac, `Words.java` (7 processes) | | 225.6 ms | 214.2 ms |

For later xcc compiles, the reported median is the median of the five process medians and the minimum is the lowest sample. Those medians were 1.96, 1.99, 1.99, 2.27 and 2.37 ms. The default-V8 control ran once (0.39 ms load, 5.93 ms first compile, 1.95 ms median and 1.77 ms minimum over 19 later compiles). The earlier handoff trial reported 2.7 ms median for later xcc compiles and 6.2 and 9.1 ms for ravac. The inputs stayed the same, but the timings moved between runs.

| Output or library file | Bytes |
|---|---:|
| xcc, C hello world with `printf` | 10,484 |
| xcc, C library and startup archives combined | 78,252 |
| Virgil, hello world, WasmGC | 3,607 |
| Virgil, hello world, linear memory with its own GC | 6,779 |

The xcc compiler and two archives total 427,229 bytes, before headers. The hashes for this repeat are below.

```text
5da90aad85c6b249f98b22f8acd46c058d28e356c267e32044970a5d1b6ab61d  ravac
3f8c2e41fcb0b590d4ac83a69bf1832236dcf569818b460500773645b075f2a7  cc
3585e3e0ef5592b92f7367a3f5990a71d946599a8255432d4e2a5c2bffee06f2  wlibc.a
e905ea5c56d957b57759d9d6db1845b509d4e1fa30d4c1f51548c8a110194874  wcrt0.a
```

Virgil's size comparison uses its bundled JVM-hosted compiler. Its saved self-compiled WasmGC compiler (`vout/Aeneas.wasm`, 2,130,740 bytes) fails to load in Node 22.24.0 with `invalid value type 0x65 @+78144`. The same file fails validation with wasm-tools 1.264.0. Repeat the load check with the saved file.

```sh
"$(mise where node@22)/bin/node" --liftoff-only -e 'new WebAssembly.Module(require("node:fs").readFileSync(process.argv[1]))' "${PRIOR:-/tmp/qahwa-prior}/vout/Aeneas.wasm"
```

See [H2](../../docs/research/h2-other-java-to-wasm.md) for comparisons and remaining checks.
