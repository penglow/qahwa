#!/usr/bin/env python3
"""Start the oracle server and compare it with the real `javac` and `java`.

    oracle.py build                 compile the server into oracle/target
    oracle.py run FILE.java...      print what the JDK does with each file (one program per file)
    oracle.py traps                 compare runtime probes with stock javac and java
    oracle.py diagnostics           compare diagnostic positions and keys with stock javac
"""

import re
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TARGET = HERE / "target"
CLASSES = TARGET / "classes"
SETTINGS = ["-Duser.language=en", "-Duser.country=US", "-Duser.timezone=UTC",
            "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", f"-Djava.io.tmpdir={TARGET}"]
FAST = ["-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1"]
TIMEOUT = 20
ERROR_KEY = re.compile(rb"^(.+?:\d+:\d+: compiler\.err\.[\w.]+)", re.MULTILINE)


def build():
    CLASSES.mkdir(parents=True, exist_ok=True)
    subprocess.run(["javac", "-d", CLASSES, *HERE.glob("src/qahwa/oracle/*.java")], check=True, timeout=TIMEOUT)


def command(*options, flags=FAST):
    return ["java", *flags, *SETTINGS, "-cp", str(CLASSES), "qahwa.oracle.Oracle", *options]


def request(name, files, stdin=b"", main="-"):
    parts = [f"run {name} {main} {len(files)} {len(stdin)}\n".encode()]
    for file, content in files.items():
        parts += [f"{file} {len(content)}\n".encode(), content]
    return b"".join(parts) + stdin


def answers(stream):
    """Yield (id, kind, status, out, err, diagnostics)."""
    while head := stream.readline():
        name, kind, status, *sizes = head.decode().split()
        yield name, kind, int(status), *(stream.read(int(size)) for size in sizes)


def ask(requests, *options, flags=FAST):
    done = subprocess.run(command(*options, flags=flags), input=b"".join(requests), stdout=subprocess.PIPE,
                          check=True, timeout=TIMEOUT)
    import io
    return {answer[0]: answer[1:] for answer in answers(io.BytesIO(done.stdout))}


def real(path, stdin, *javac):
    """javac, then java -cp: the behaviour that everything else is compared with."""
    with tempfile.TemporaryDirectory(dir=TARGET) as directory:
        compiled = subprocess.run(["javac", *javac, "-XDrawDiagnostics", "-d", directory, path], capture_output=True,
                                  timeout=TIMEOUT)
        if compiled.returncode:
            return "rejected", compiled.returncode, b"", compiled.stderr
        ran = subprocess.run(["java", *SETTINGS, "-cp", directory, path.stem], input=stdin, capture_output=True,
                             timeout=TIMEOUT)
        return "ran", ran.returncode, ran.stdout, ran.stderr


def traps():
    stdin = b"4 5 6 end\n"
    paths = sorted(HERE.glob("traps/*.java"))
    requests = [request(path.stem, {path.name: path.read_bytes()}, stdin) for path in paths]
    server = ask(requests)
    debug = ask(requests, "--javac", "-g")
    failed = []
    for path in paths:
        expected = real(path, stdin)
        if expected[0] != "ran" or (path.stem != "Unstable" and server[path.stem][:4] != expected):
            failed.append(path.stem)
        if path.stem == "Messages":
            debug_expected = real(path, stdin, "-g")
            if debug[path.stem][:4] != debug_expected or debug_expected == expected:
                failed.append("Messages (-g)")
        launcher = subprocess.run(["java", *SETTINGS, path], input=stdin, capture_output=True, timeout=TIMEOUT)
        ways = {"server": server[path.stem][:4], "server, javac -g": debug[path.stem][:4], "java File.java": ("ran", launcher.returncode, launcher.stdout, launcher.stderr)}
        for way, got in ways.items():
            print(f"{path.stem:14} {way:17} {'same' if got == expected else 'DIFFERENT'}")
            if got != expected:
                for what, a, b in zip(("kind", "status", "stdout", "stderr"), expected, got):
                    if a != b:
                        a, b = (x.decode(errors="replace").splitlines() if isinstance(x, bytes) else [x] for x in (a, b))
                        first = next((i for i, (x, y) in enumerate(zip(a, b)) if x != y), min(len(a), len(b)))
                        print(f"    {what} line {first + 1}:\n      real: {''.join(map(str, a[first:first + 1]))}\n      this: {''.join(map(str, b[first:first + 1]))}")
    if failed:
        sys.exit(f"runtime cross-check failed for {', '.join(failed)}")


def diagnostics():
    paths = sorted(HERE.glob("rejected/*.java"))
    requests = [request(path.stem, {path.name: path.read_bytes()}) for path in paths]
    failed = False
    for options, counts in (((), (1, 1, 3)), (("--should-stop=ifError=FLOW",), (12, 2, 8))):
        server_options = ("--javac", *options) if options else ()
        server = ask(requests, *server_options)
        print(options[0] if options else "default javac")
        for path, count in zip(paths, counts, strict=True):
            kind, status, _, err = real(path, b"", *options)
            got_kind, got_status, out, got_err, keys = server[path.stem]
            expected = ERROR_KEY.findall(err)
            got = ERROR_KEY.findall(keys)
            same = ((kind, status) == (got_kind, got_status) == ("rejected", 1)
                    and not (out or got_err) and expected == got and len(expected) == count)
            print(f"  {path.name}: {len(expected)} stock, {len(got)} server, {'same' if same else 'DIFFERENT'}")
            if not same:
                print(f"    stock: {expected}\n    server: {got}")
                failed = True
    if failed:
        sys.exit("diagnostic cross-check failed")


def main():
    if sys.argv[1:] == ["build"]:
        build()
        return
    if not CLASSES.exists():
        build()
    if sys.argv[1:] == ["traps"]:
        traps()
    elif sys.argv[1:] == ["diagnostics"]:
        diagnostics()
    elif sys.argv[1:2] == ["run"] and len(sys.argv) > 2:
        paths = [Path(path) for path in sys.argv[2:]]
        for name, (kind, status, out, err, diagnostic_text) in ask([request(str(i), {path.name: path.read_bytes()}) for i, path in enumerate(paths)]).items():
            print(f"== {paths[int(name)]}: {kind}, status {status}")
            sys.stdout.write(diagnostic_text.decode() + out.decode(errors="replace") + err.decode(errors="replace"))
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
