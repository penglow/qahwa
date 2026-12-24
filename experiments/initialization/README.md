# Initialization and throwable traces

Run from the repository root.

```sh
bash experiments/initialization/check-java.sh
tools/bench mise x node@22 -- node --liftoff-only experiments/initialization/bench.mjs
```

## JDK 25 observations

Temurin 25.0.5.1+2-LTS matched the [exact output](expected.txt).

- The zero-trip loop returned 0. The next call initialized the class once and returned 14.
- For `=`, the RHS logged before initialization and the field became 3. For `+=`, initialization logged before the RHS and the field became 13.
- Both qualified constant reads returned 11 before either class initialized. The inherited nonconstant field initialized its declaring parent and returned 12. The child initialized at its own field read and returned 13.
- Recursive use read the pending fields as `0` and `null`. The completed class exposed 42, 7, and a non-null reference.
- The initializer ran once. The first access threw `ExceptionInInitializerError` with cause `IllegalStateException`. The retry threw `NoClassDefFoundError` with cause `ExceptionInInitializerError`.
- Reading `Direct.MARK` initialized only `Direct`. Using `Implementation` initialized `DefaultRoot`, `OwnDefault`, then the class. The interface that only inherited a default method and the interface with no defaults initialized at their own field reads.
- The throwable kept its identity and full trace through both throws. The checked fixture frames were `makeThrowable:106`, `checkTrace:125`, and `main:102`. The throw at line 110 and rethrow at line 120 left those frames intact.

## Liftoff observations

Apple M6 arm64, Node 22.24.0, V8 12.4.254.21-node.57, wasm-tools 1.264.0. Each variant had 21 samples of 20,000,000 accesses and returned 140,000,000 every time.

| Guard placement | Checks per sample | Median ns/access | Min ns/access |
| --- | ---: | ---: | ---: |
| Per access | 20,000,000 | 0.894 | 0.701 |
| First use after the zero-trip test | 1 | 0.809 | 0.777 |
| Prior successful initialization | 0 | 0.827 | 0.643 |

The runner validates the hand-written Wasm and checks the checksum, guard count, and initialization flag. Both guarded variants leave a fresh instance uninitialized on zero iterations. Each timed sample uses a fresh instance. The third variant initializes it before timing. The per-access time includes the counter increment, and the median and minimum give different rankings.
