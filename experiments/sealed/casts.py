#!/usr/bin/env python3
"""Generated casts and instanceof tests inside random sealed families, compared with javac.

    python3 experiments/sealed/casts.py [--seed N] [--families N]
    python3 experiments/sealed/casts.py --compiler COMMAND [--seed N] [--families N]

Without --compiler, prints one line for every pair `(T) s` and `s instanceof T` with javac's
answer: `ok` or `line:column: key`.  With --compiler, runs `COMMAND compile FILE.java OUT.wasm`
(exit 0 or 4 accepted, 1 rejected with stderr lines `line:column: key`, 2 not supported) for every
pair and prints the pairs whose answer differs from javac's.
"""
import argparse
import concurrent.futures
import pathlib
import random
import re
import shlex
import subprocess
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
ERROR = re.compile(r"^([^:]+\.java):(\d+):(\d+): compiler\.err\.([\w.-]+)", re.M)


def extra_decls(rng, names):
    """One unrelated declaration block, adding one or more type names."""
    choices = [
        lambda p: ([f"    static final class {p}F {{}}"], [f"{p}F"]),
        lambda p: ([f"    interface {p}J {{}}"], [f"{p}J"]),
        lambda p: ([f"    sealed interface {p}SJ permits {p}FJ {{}}",
                    f"    static final class {p}FJ implements {p}SJ {{}}"], [f"{p}SJ", f"{p}FJ"]),
        lambda p: ([f"    static class {p}C {{}}"], [f"{p}C"]),
        lambda p: ([f"    record {p}R(int x) {{}}"], [f"{p}R"]),
        lambda p: ([f"    enum {p}E {{ P, Q }}"], [f"{p}E"]),
    ]
    decls, used = [], []
    for i, prefix in enumerate(names):
        block, add = rng.choice(choices)(prefix)
        decls.extend(block)
        used.extend(add)
    return decls, used


def make_family(rng, fid):
    """Return (declaration lines, [type names]) for one valid random family nested in a class."""
    decls, types = [], []
    if rng.random() < 0.65:
        # sealed interface root; records and enums can be permitted
        root = "I"
        recipes = {
            "A": (["static final class A implements I {}"], ["A"]),
            "R": (["record R(int x) implements I {}"], ["R"]),
            "E": (["enum E implements I { X, Y }"], ["E"]),
            "EB": (["enum EB implements I { X { }, Y }"], ["EB"]),
            "NC": (["static non-sealed class NC implements I {}", "static final class NCSub extends NC {}"], ["NC", "NCSub"]),
            "NI": (["non-sealed interface NI extends I {}", "static final class NIC implements NI {}"], ["NI", "NIC"]),
            "SI": (["sealed interface SI extends I permits G {}", "static final class G implements SI {}"], ["SI", "G"]),
            "SR": (["sealed interface SR extends I permits GR {}", "record GR(int x) implements SR {}"], ["SR", "GR"]),
        }
        keys = list(recipes)
        rng.shuffle(keys)
        chosen = keys[:rng.randint(3, 4)]
        permitted = []
        for k in chosen:
            block, add = recipes[k]
            decls.extend(block)
            types.extend(add)
            permitted.append(add[0])
        head = [f"    sealed interface {root} permits {', '.join(permitted)} {{}}"]
        types.insert(0, root)
    else:
        # sealed class root; permitted types are final/sealed/non-sealed classes
        root = "S"
        recipes = {
            "A": (["static final class A extends S {}"], ["A"]),
            "B": (["static final class B extends S {}"], ["B"]),
            "NC": (["static non-sealed class NC extends S {}", "static final class NCSub extends NC {}"], ["NC", "NCSub"]),
            "SS": (["sealed static class SS extends S permits G {}", "static final class G extends SS {}"], ["SS", "G"]),
            "AS": (["sealed abstract static class AS extends S permits AG {}", "static final class AG extends AS {}"], ["AS", "AG"]),
        }
        keys = list(recipes)
        rng.shuffle(keys)
        chosen = keys[:rng.randint(3, 4)]
        permitted = []
        for k in chosen:
            block, add = recipes[k]
            decls.extend(block)
            types.extend(add)
            permitted.append(add[0])
        head = [f"    static sealed class {root} permits {', '.join(permitted)} {{}}"]
        types.insert(0, root)
    prefixes = [f"Z{i}" for i in range(rng.randint(2, 3))]
    more, extra_types = extra_decls(rng, prefixes)
    return head + decls + more, types + extra_types


def build_pairs(seed, families):
    rng = random.Random(seed)
    pairs = []
    for fam in range(families):
        decls, types = make_family(rng, fam)
        for source in types:
            for target in types:
                if source == target:
                    continue
                for form in ("cast", "typeof"):
                    pid = f"P{len(pairs):03d}"
                    if form == "cast":
                        method = f"    static Object m({source} s) {{ return ({target}) s; }}"
                    else:
                        method = f"    static boolean m({source} s) {{ return s instanceof {target}; }}"
                    source_text = "\n".join([f"class {pid} {{", *decls, method, "}"]) + "\n"
                    pairs.append((pid, source, target, form, source_text))
    return pairs


def javac_answers(pairs, java, directory):
    paths = []
    for pid, _, _, _, text in pairs:
        path = directory / f"{pid}.java"
        path.write_text(text)
        paths.append(str(path))
    done = subprocess.run([f"{java}/bin/java", str(ROOT / "tools/fuzz/Javac.java"), *paths],
                          capture_output=True, text=True, timeout=180)
    if done.returncode != 0:
        sys.exit("Javac ended with status %d\n%s" % (done.returncode, done.stderr[-2000:]))
    answers = {}
    for line in done.stdout.splitlines():
        m = re.match(r"^(.+) (ok|(\d+:\d+): compiler\.err\.([\w.-]+)|crash)$", line)
        if not m:
            sys.exit(f"unexpected answer line: {line}")
        pid = pathlib.Path(m.group(1)).stem
        answers[pid] = "ok" if m.group(2) == "ok" else ("crash" if m.group(2) == "crash" else f"{m.group(3)}: {m.group(4)}")
    return {pid: answers.get(pid, "missing") for pid, *_ in pairs}

def compiler_answers(pairs, command, directory):
    (directory / "out").mkdir()
    def one(pair):
        pid, _, _, _, text = pair
        path = directory / f"{pid}.java"
        path.write_text(text)
        module = directory / "out" / f"{pid}.wasm"
        try:
            done = subprocess.run([*command, "compile", str(path), str(module)],
                                  capture_output=True, text=True, timeout=20)
        except subprocess.TimeoutExpired:
            return pid, "timeout"
        if done.returncode == 2:
            return pid, "not supported yet"
        if done.returncode in (0, 4):
            return pid, "ok"
        if done.returncode == 4:
            # There is no `main` to start, but the program is right.
            return pid, "ok"
        if done.returncode == 1:
            first = done.stderr.splitlines()[0] if done.stderr.splitlines() else ""
            m = re.match(r"^(\d+:\d+|-): (?:compiler\.err\.)?([\w.-]+)$", first.strip())
            if m:
                return pid, f"{m.group(1)}: {m.group(2)}"
        return pid, f"compiler status {done.returncode}"
    with concurrent.futures.ThreadPoolExecutor(4) as pool:
        return dict(pool.map(one, pairs))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--seed", type=int, default=20261230)
    parser.add_argument("--families", type=int, default=4)
    parser.add_argument("--compiler", help="compiler command, as in tools/tests check")
    args = parser.parse_args()
    java = subprocess.run(["mise", "where", "java@temurin-25"], capture_output=True, text=True, check=True).stdout.strip()
    pairs = build_pairs(args.seed, args.families)
    with tempfile.TemporaryDirectory(prefix="qahwa-casts-") as name:
        directory = pathlib.Path(name)
        expected = javac_answers(pairs, java, directory)
        if not args.compiler:
            for pid, source, target, form, _ in pairs:
                print(f"{pid}  {form:6}  {source} -> {target}  =>  {expected[pid]}")
            return 0
        got = compiler_answers(pairs, shlex.split(args.compiler), directory)
    bad = 0
    for pid, source, target, form, _ in pairs:
        if expected[pid] != got[pid]:
            bad += 1
            print(f"{pid} {form} {source} -> {target}: javac {expected[pid]}, compiler {got[pid]}")
    print(f"{len(pairs)} pairs, {bad} differ")
    return bad > 0


if __name__ == "__main__":
    sys.exit(main())
