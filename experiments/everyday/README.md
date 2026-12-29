# Probes of the everyday library (F13)

Black-box probes of the real JDK; no library source was read. Each takes a few seconds:

```sh
java experiments/everyday/StreamProbe.java
java experiments/everyday/FormatProbe.java
java experiments/everyday/ScanProbe.java
java experiments/everyday/TreeCalls.java
```

Run on 2026-12-29 with OpenJDK 25.0.5.1 (Temurin). Nothing is timed.

- `StreamProbe.java`: which functions a chain of stream calls runs, in which order, and what it leaves out.
- `FormatProbe.java`: every conversion of `String.format` with every flag, and wrong formats.
- `ScanProbe.java`: what `Scanner` takes as a number, what stays in the input, lines, and `BufferedReader`.
- `TreeCalls.java`: which keys `TreeMap` and its views give to the comparator.
- `instanceof.txt`: statements around `x instanceof Type name`; put each into a method and compile it with `javac -XDrawDiagnostics`.
