#!/usr/bin/env python3
"""A fake compiler. It replays the .expected file, except for one deliberate fault chosen by the test's name."""
import os
import re
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
command, name = sys.argv[1], Path(sys.argv[2]).stem
expected = (HERE / f"{name}.expected").read_bytes()

if command == "compile":
    if name == "CompilerTimeout":
        time.sleep(60)
    if name == "CompilerCrash":
        os.abort()
    if name == "NotSupportedYet":
        print("not supported yet: arrays", file=sys.stderr)
        sys.exit(2)
    if name == "WronglyRejected":
        sys.exit("1:1: compiler.err.not.stmt")
    if not expected.startswith(b"javac: ok") and name != "BadWronglyAccepted":
        error = expected.decode().splitlines()[0]
        if name == "BadWrongPosition":
            error = "999" + error
        if name == "BadWrongKey":
            error = error.split(" ")[0] + " compiler.err.not.stmt"
        sys.exit(error)
    Path(sys.argv[3]).write_bytes(b"\0asm\1\0\0\0\xff" if name == "InvalidModule" else b"\0asm\1\0\0\0")
else:
    if name == "RunTimeout":
        time.sleep(60)
    if name == "RunCrash":
        sys.exit(70)
    status, size, rest = re.fullmatch(rb"javac: ok\nexit: (\d+)\nstdout: (\d+) bytes\n(.*)", expected, re.DOTALL).groups()
    out, err = rest[:int(size)], rest[int(size):].split(b"\n", 1)[1]
    sys.stdout.buffer.write(b"wrong\n" if name == "WrongOutput" else out)
    sys.stderr.buffer.write(err)
    sys.exit(3 if name == "WrongExitStatus" else int(status))
