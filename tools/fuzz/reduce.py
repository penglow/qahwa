#!/usr/bin/env python3
"""Make a Java program smaller while a command still finds the same fault in it.

    tools/fuzz/reduce.py FILE.java COMMAND

COMMAND runs in a shell with the program's path in $F, and must end with status 0 while the fault is there.
The smaller program is written to FILE.small.java.
"""
import os, pathlib, re, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

TOKEN = re.compile(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|[\w$]+(?:\.\w+)*|\s+|>>>?=?|<<=?|->|\+\+|--|&&|\|\||[-+*/%&|^!=<>]=|.', re.S)
CLOSE = {"(": ")", "{": "}", "[": "]"}
path, command = pathlib.Path(sys.argv[1]), sys.argv[2]


def faulty(tokens):
    with tempfile.TemporaryDirectory() as d:
        file = pathlib.Path(d, "Main.java")
        file.write_text("".join(tokens))
        return subprocess.run(command, shell=True, env={**os.environ, "F": str(file)}, stdin=subprocess.DEVNULL, capture_output=True).returncode == 0


def candidates(t):
    """Smaller token lists, the ones that remove most first."""
    ends, stack = {}, []
    for i, x in enumerate(t):
        if x in CLOSE:
            stack.append(i)
        elif x in CLOSE.values() and stack:
            ends[stack.pop()] = i
    out = []
    starts = [0] + [i + 1 for i, x in enumerate(t) if x in ("{", "}", ";", ":", "->")]
    for s in starts:  # one statement, member or class
        i = s
        while i < len(t) and t[i] not in (";", "}", "{"):
            i = ends.get(i, i) + 1 if t[i] == "(" else i + 1
        if i < len(t) and t[i] != "}":
            out.append(t[:s] + t[ends.get(i, i) + 1:])
    for a, b in ends.items():
        if t[a] == "{":
            out.append(t[:a] + t[a + 1:b] + t[b + 1:])
        if t[a] == "(":
            out += [t[:a] + t[b + 1:], t[:a] + ["1"] + t[b + 1:], t[:a] + ["true"] + t[b + 1:], t[:a] + t[a + 1:b] + t[b + 1:]]
    solid = [i for i, x in enumerate(t) if x.strip()]
    for n in (8, 4, 3, 2, 1):
        out += [t[:solid[k]] + t[solid[k + n - 1] + 1:] for k in range(len(solid) - n + 1)]
    return sorted((c for c in out if len(c) < len(t) or sum(map(len, c)) < sum(map(len, t))), key=len)


tokens = TOKEN.findall(path.read_text())
if not faulty(tokens):
    sys.exit("the command does not find the fault in the whole program")
workers = max(1, (os.cpu_count() or 2) - 2)
with ThreadPoolExecutor(workers) as pool:
    again = True
    while again:
        again = False
        options = candidates(tokens)
        for i in range(0, len(options), workers):
            group = options[i:i + workers]
            hit = next((c for c, bad in zip(group, pool.map(faulty, group)) if bad), None)
            if hit:
                tokens, again = hit, True
                break
small = path.with_suffix(".small.java")
small.write_text("".join(tokens))
print(re.sub(r"\n\s*\n+", "\n", small.read_text()))
