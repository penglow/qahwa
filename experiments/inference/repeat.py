"""Run the JDK 25 inference probes from the repository root via tools/bench."""

import os
import subprocess
import sys
import tempfile
from pathlib import Path


FIXTURES = (
    "T1GroupingBy", "T2OverloadedRef", "T2bad", "T3Conditional", "T3Null",
    "T4Recursive", "T4bad", "T5Capture", "T5bad",
    "T6Lub",
)


def run(command, timeout=5, allowed=(0,)):
    result = subprocess.run(
        [str(arg) for arg in command], text=True, stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT, timeout=timeout, check=False,
    )
    if result.returncode not in allowed:
        sys.stdout.write(result.stdout)
        result.check_returncode()
    return result.stdout


def main(jdk, traces_only):
    here = Path(__file__).resolve().parent
    os.chdir(here)
    with tempfile.TemporaryDirectory(prefix="inference-", dir=here.parents[1] / ".tools") as work:
        options = ("-Xmx1g", "-Xss8m", "-XX:+PerfDisableSharedMem", f"-Djava.io.tmpdir={work}")
        java = (jdk / "bin/java", *options, "-cp", work)
        javac = (jdk / "bin/javac", *("-J" + flag for flag in options), "-proc:none", "-d", work)
        version = run((*java, "-version"))
        if not version.startswith('openjdk version "25.'):
            sys.exit(version)
        print(version.rstrip(), flush=True)
        run((*javac, "Blowup.java", "BodyChecks.java", "ShowTypes.java", "traces/T3Null.java"))
        for name in FIXTURES:
            path = f"traces/{name}.java"
            if name.endswith("bad"):
                run((*javac, "-XDrawDiagnostics", path), timeout=4, allowed=(1,))
            else:
                run((*javac, path), timeout=4)
        print("=== traces ===", flush=True)
        traces = "".join(run((*java, "ShowTypes", f"traces/{name}.java"), timeout=4)
                         for name in FIXTURES)
        for args in ((), ("false-arm",)):
            traces += "== T3Null runtime " + ("zero arm" if args else "null arm") + "\n"
            traces += run((*java, "T3Null", *args), timeout=4)
        print(traces, end="", flush=True)
        expected = here / "results/traces.txt"
        if expected.exists() and traces != expected.read_text():
            sys.exit("Type/diagnostic/runtime trace differs from results/traces.txt")

        if traces_only:
            return
        print("=== timings ===", flush=True)
        matrix = (
            ("generic", (512,)),
            ("no-params", (4, 16)),
            ("no-params-2", (4, 16, 64)),
            ("explicit-2", (16,)),
            ("implicit-2", (16,)),
            ("list-entry", (10, 40, 80)),
            ("lub", (4, 5, 6, 7)),
        )
        for family, sizes in matrix:
            for size in sizes:
                for mode in ("quiet", "verbose"):
                    print(run((*java, "Blowup", family, size, mode), allowed=(0, 124)),
                          end="", flush=True)
        for shape, depth in ((-1, 0), (1, 6), (6, 1), (6, 4), (6, 6), (8, 6)):
            print(run((*java, "BodyChecks", shape, depth)), end="", flush=True)


if __name__ == "__main__":
    try:
        main(Path(sys.argv[1]).resolve(), "--traces" in sys.argv)
    except subprocess.TimeoutExpired as error:
        if error.stdout:
            sys.stdout.write(error.stdout.decode(errors="replace"))
        sys.exit(f"Process timeout after {error.timeout}s: {error.cmd}")
