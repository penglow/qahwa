#!/usr/bin/env python3
"""Time the oracle server against stock javac plus java. Run through tools/bench."""
import statistics, time
import oracle

N, REPS = 10, 3
paths = [oracle.HERE / "traps" / f"{name}.java" for name in ("Text", "Messages", "Exit", "Input", "Overflow")] * 2
requests = [oracle.request(str(i), {p.name: p.read_bytes()}, b"4 5 6 end\n") for i, p in enumerate(paths)]
for label, work in (("stock javac + java", lambda: [oracle.real(p, b"4 5 6 end\n") for p in paths]),
                    ("server, one new JVM", lambda: oracle.ask(requests))):
    times = []
    for _ in range(REPS):
        start = time.monotonic()
        work()
        times.append(time.monotonic() - start)
    print(f"{label}: {N} programs, min {min(times):.2f} s, median {statistics.median(times):.2f} s")
