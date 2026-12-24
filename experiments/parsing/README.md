# Parsing and pass-order probes (notes A7 and E4)

Repeat:

```sh
mise x java@temurin-25 -- sh experiments/parsing/mistakes.sh > experiments/parsing/javac-mistakes.txt
mise x java@temurin-25 -- sh experiments/parsing/grammar.sh > experiments/parsing/javac-grammar.txt
mise x node@22 -- node experiments/parsing/sections.mjs
```

Versions: JDK `java@temurin-25`, Node v22.24.0. Nothing here is timed.

- `mistakes.sh`: what javac prints for common student mistakes.
- `grammar.sh`: how javac reads ambiguous-looking constructs, and a few more mistakes.
- `sections.mjs`: WebAssembly ordering rules that limit a one-pass emitter. Expected output:
  `true, false, true, true, false, false`.
