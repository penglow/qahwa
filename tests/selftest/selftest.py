#!/usr/bin/env python3
"""Prove that tools/tests check reports every verdict: one deliberately wrong case each, and three correct ones."""
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
WANT = {
    "Good": None, "GoodUncaught": None, "BadGood": None,
    "WrongOutput": "wrong output", "WrongExitStatus": "wrong exit status",
    "BadWronglyAccepted": "wrongly accepted", "WronglyRejected": "wrongly rejected",
    "BadWrongPosition": "wrong error position or key", "BadWrongKey": "wrong error position or key",
    "CompilerCrash": "crash", "RunCrash": "crash", "InvalidModule": "invalid module",
    "CompilerTimeout": "timeout", "RunTimeout": "timeout", "NotSupportedYet": "not supported yet",
}
done = subprocess.run([HERE.parent.parent / "tools/tests", "check", "--timeout", "5", "--compiler",
                       f"'{sys.executable}' '{HERE / 'fake.py'}'", HERE], capture_output=True, text=True)
print(done.stdout + done.stderr, end="")
got = [(Path(path).stem, verdict) for verdict, path, _ in (line.split(": ", 2) for line in done.stdout.splitlines()[:-1])]
want = [(name, verdict) for name, verdict in WANT.items() if verdict]
if sorted(got) != sorted(want) or done.returncode != 1 or f"{len(WANT)} tests: " not in done.stdout:
    sys.exit(f"SELF-TEST FAILED\nwant {sorted(want)}\ngot  {sorted(got)}")
print("self-test passed: every verdict was reported, and nothing else")
