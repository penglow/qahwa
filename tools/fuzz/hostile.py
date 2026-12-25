#!/usr/bin/env python3
"""Programs made to break a compiler: endless questions about types, deep nesting, very long lists.

    tools/fuzz/hostile.py

The programs come from experiments/javac-behavior/hostile.py, where javac itself crashes on many. Ours has to
answer each one within the limit of computing time, with a module, an error or "not supported yet".
"""
import pathlib, resource, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "experiments/javac-behavior"))
sys.dont_write_bytecode = True
import hostile

SECONDS = 10


def answer(path):
    limit = lambda: resource.setrlimit(resource.RLIMIT_CPU, (SECONDS, SECONDS))
    run = subprocess.run([ROOT / "compiler/target/release/qahwac", "types", path], capture_output=True, text=True, preexec_fn=limit)
    if run.returncode < 0:
        return f"ended by signal {-run.returncode}; it has {SECONDS} s of computing time"
    return run.stderr[-300:] if run.returncode else ""


with tempfile.TemporaryDirectory() as folder:
    paths = []
    for name, (program, sizes) in hostile.CASES.items():
        for size in sizes:
            path = pathlib.Path(folder, f"{name}_{size}.java")
            # Our library has no lists yet, but these programs only need the names.
            path.write_text(program(size).replace("import java.util.*;", "interface List<E>{} interface Set<E>{}"))
            paths.append(path)
    with ThreadPoolExecutor(6) as pool:
        wrong = [f"{p.stem}: {a}" for p, a in zip(paths, pool.map(answer, paths)) if a]
print("\n".join(wrong + [f"{len(paths)} programs, {len(wrong)} without an answer"]))
sys.exit(bool(wrong))
