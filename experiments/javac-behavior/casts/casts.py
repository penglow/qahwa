#!/usr/bin/env python3
"""List every checkcast javac emits, per method of Casts.java, with the instruction after it."""
import re
import subprocess
import sys
from pathlib import Path

here = Path(__file__).resolve().parent
out = Path(sys.argv[1])
src = (here / "Casts.java").read_text().splitlines()
only = sys.argv[2:]
for path in sorted(out.glob("Casts*.class"), key=lambda p: p.stem):
    cls = path.stem
    text = subprocess.run(
        ["javap", "-J-XX:-UsePerfData", "-c", "-p", "-constants", path],
        capture_output=True, text=True, check=True, timeout=5,
    ).stdout
    for block in re.split(r"\n\n", text):
        m = re.search(r"^  (\S.*?)\s*(?:throws .*)?;\n    Code:\n(.*)", block, re.S | re.M)
        if not m:
            continue
        sig, code = m.group(1), m.group(2).splitlines()
        name = re.search(r"([\w$]+)\(", sig)
        name = name.group(1) if name else sig
        if only and not any(o in name for o in only):
            continue
        ins = [re.sub(r"^\s*\d+:\s*", "", c).strip() for c in code if re.match(r"^\s*\d+:", c)]
        casts = []
        for i, c in enumerate(ins):
            if c.startswith("checkcast"):
                t = re.search(r"class (.*)$", c).group(1).strip('"')
                nxt = re.sub(r"\s+#\d+(, *\d+)?\s*", " ", ins[i + 1]).replace("// ", "")
                casts.append(f"{t} -> {nxt}")
        if cls != "Casts" and not casts and "Object" not in sig:
            continue
        line = next((l.strip() for l in src if re.search(r"\b%s\(" % re.escape(name), l) and "static" in l), sig) if cls == "Casts" and "lambda$" not in name else f"{cls}: {sig}"
        print(f"{line}\n      " + ("\n      ".join(casts) if casts else "-- no cast"))
