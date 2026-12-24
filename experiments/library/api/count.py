#!/usr/bin/env python3
"""Count declared public and protected members in the library sample.

It also packs the signatures (names, generic types, flags) into a dense binary form, to see what the
type checker's knowledge of the library costs before any method body is stored.

Usage: python3 count.py [--dump] [--counts path] with JDK 25 on PATH.
"""
import argparse
import json
import lzma
import re
import subprocess
import zlib
from collections import Counter
from pathlib import Path

EXCEPTIONS = """Throwable Exception RuntimeException Error ArithmeticException ArrayIndexOutOfBoundsException
ArrayStoreException AssertionError ClassCastException CloneNotSupportedException IllegalArgumentException
IllegalStateException IndexOutOfBoundsException InterruptedException NegativeArraySizeException
NullPointerException NumberFormatException OutOfMemoryError StackOverflowError StringIndexOutOfBoundsException
UnsupportedOperationException VirtualMachineError LinkageError ExceptionInInitializerError MatchException
IncompatibleClassChangeError""".split()

GROUPS = {
    # What the planned library list names, plus the supertypes and helpers those classes force on us.
    "lang": ["java.lang." + c for c in """Object String StringBuilder Math Integer Long Double Float Short Byte
        Character Boolean Number Void System Comparable Iterable CharSequence Appendable AutoCloseable Runnable Enum Record
        StackTraceElement Cloneable Override FunctionalInterface Deprecated SuppressWarnings SafeVarargs""".split()]
        + ["java.io.PrintStream", "java.io.Serializable", "java.io.Closeable"],
    "exceptions": ["java.lang." + c for c in EXCEPTIONS] + ["java.util." + c for c in
        "NoSuchElementException ConcurrentModificationException EmptyStackException InputMismatchException".split()],
    "util": ["java.util." + c for c in """Collection SequencedCollection List ArrayList LinkedList Map Map$Entry HashMap
        LinkedHashMap TreeMap SortedMap NavigableMap SequencedMap Set HashSet LinkedHashSet TreeSet SortedSet NavigableSet
        SequencedSet Queue Deque ArrayDeque PriorityQueue Iterator ListIterator Arrays Collections Objects
        Comparator Optional OptionalInt OptionalLong OptionalDouble Random AbstractCollection AbstractList
        AbstractSequentialList AbstractMap AbstractSet AbstractQueue RandomAccess StringJoiner
        IntSummaryStatistics LongSummaryStatistics DoubleSummaryStatistics PrimitiveIterator PrimitiveIterator$OfInt
        PrimitiveIterator$OfLong PrimitiveIterator$OfDouble""".split()],
    "wider": ["java.util." + c for c in "Stack Vector BitSet EnumMap EnumSet Scanner UUID Spliterator".split()]
        + ["java.util.stream.StreamSupport", "java.lang.Class"],
    "stream": ["java.util.stream." + c for c in """BaseStream Stream IntStream LongStream DoubleStream Collector
        Collectors Stream$Builder Collector$Characteristics""".split()],
}


def run(*args):
    return subprocess.run(args, capture_output=True, text=True, check=True)


def function_package():
    settings = run("java", "-XshowSettings:properties", "-version").stderr
    home = re.search(r"java\.home = (.*)", settings).group(1)
    out = run("jimage", "list", "--include", "regex:/java.base/java/util/function/.*", home + "/lib/modules").stdout
    return sorted("java.util.function." + n for n in re.findall(r"function/(\w+)\.class", out))


def members(classes):
    """Public and protected members as javap prints them. No bytecode, no private members, no source."""
    out = run("javap", "-protected", *classes).stdout
    result = {}
    for block in re.findall(r"^([^\n]+\{)\n(.*?)^}\s*$", out, re.M | re.S):
        head, body = block
        name = re.search(r"\b(?:class|interface) ([\w.$]+)", head).group(1)
        result[name] = (head, [line.strip()[:-1] for line in body.splitlines() if line.endswith(";")])
    if list(result) != classes:
        raise ValueError("javap did not produce exactly the requested classes in order")
    return result


def kind(line, cls):
    if "(" not in line:
        return "field"
    name = re.search(r"([\w.$]+)\(", line).group(1)
    return "ctor" if name == cls else "method"


def varint(n):
    b = bytearray()
    while True:
        b.append((n & 127) | (128 if n > 127 else 0))
        n >>= 7
        if not n:
            return bytes(b)


def pack(all_members):
    """A straightforward dense form: one name table, one type table, one row per member."""
    rows = []
    for cls, (head, body) in all_members.items():
        rows.append((cls, "head", re.sub(r"\b(public|final|abstract|class|interface|sealed|non-sealed)\b", "", head[:-1]), 0))
        for l in body:
            l = re.sub(r"\b(java\.(lang|util|io)\.)((function|stream)\.)?", "", l)
            flags = sum(1 << i for i, w in enumerate("public protected static abstract default final native synchronized".split())
                        if re.search(rf"\b{w}\b", l))
            l = re.sub(r"\b(public|protected|static|abstract|default|final|native|synchronized)\b ?", "", l)
            l = re.sub(r" throws .*", "", l)
            rows.append((cls, "m", l, flags))
    member_names, type_strings, coded = Counter(), Counter(), []
    for cls, k, l, flags in rows:
        if k == "head":
            coded.append(("head", l.strip()))
            type_strings[l.strip()] += 1
            continue
        m = re.match(r"(?:(<.*?>(?= [\w(])) )?(.*?)([\w$.]+)(?:\((.*)\))?$", l)
        tparams, ret, name, params = m.groups()
        parts, depth, cur = [], 0, ""
        for ch in params or "":
            depth += (ch == "<") - (ch == ">")
            if ch == "," and depth == 0:
                parts.append(cur.strip()); cur = ""
            else:
                cur += ch
        if cur.strip():
            parts.append(cur.strip())
        sig = [tparams or "", ret.strip()] + parts
        member_names[name.split(".")[-1]] += 1
        for s in sig:
            type_strings[s] += 1
        coded.append((flags, name.split(".")[-1], params is not None, sig))
    ni = {n: i for i, (n, _) in enumerate(member_names.most_common())}
    ti = {n: i for i, (n, _) in enumerate(type_strings.most_common())}
    # Type strings are themselves sequences of a few hundred words and punctuation signs.
    toks = Counter(t for s in ti for t in re.findall(r"[\w$]+|\S", s))
    ki = {n: i for i, (n, _) in enumerate(toks.most_common())}
    type_bytes = b"".join(varint(len(ts := re.findall(r"[\w$]+|\S", s))) + b"".join(varint(ki[t]) for t in ts) for s in ti)
    row_bytes = bytearray()
    for c in coded:
        if c[0] == "head":
            row_bytes += b"\xff" + varint(ti[c[1]])
        else:
            row_bytes += varint(c[0]) + varint(ni[c[1]]) + varint(len(c[3]) - 1)
            for s in c[3]:
                row_bytes += varint(ti[s])
    name_bytes = "\0".join(ni).encode() + "\0".join(ki).encode()
    return {"names": name_bytes, "types": type_bytes, "rows": bytes(row_bytes)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dump", action="store_true")
    parser.add_argument("--counts", type=Path)
    parser.add_argument("--pack", type=Path, help="write the packed signature parts into this directory")
    args = parser.parse_args()
    groups = {**GROUPS, "function": function_package()}
    classes = [cls for group in groups.values() for cls in group]
    if len(set(classes)) != len(classes) or len(groups["function"]) != 43:
        raise ValueError("unexpected JDK 25 sample class list")
    everything = members(classes)
    # Independently count the same declared members with the public reflection API.
    reflection = dict(line.split(maxsplit=1) for line in run(
        "java", str(Path(__file__).with_name("Count.java")), *classes
    ).stdout.splitlines())
    columns = {"types": 6, "method": 8, "ctor": 7, "field": 7, "abstract": 10,
               "native": 8, "java body": 11, "bridge": 8, "synthetic": 10}

    def row(name, counts):
        print(f"{name:<12}" + "".join(f"{counts[key]:>{width}}" for key, width in columns.items()))

    row("group", dict(zip(columns, ("types", "methods", "ctors", "fields", "abstract", "native",
                                    "java body", "bridges", "synthetic"))))
    total = Counter()
    for g, group in groups.items():
        counts = Counter()
        for cls in group:
            c = Counter(types=1)
            for line in everything[cls][1]:
                k = kind(line, cls)
                c[k] += 1
                if k != "field":
                    modifiers = line.split("(", 1)[0].split()
                    c["abstract" if "abstract" in modifiers else "native" if "native" in modifiers else "java body"] += 1
            reflected = [int(n) for n in reflection[cls].split()]
            compared = ("method", "ctor", "field", "abstract", "native")
            if [c[k] for k in compared] != reflected[:5]:
                raise ValueError(f"{cls}: javap and reflection differ: {c} vs {reflected}")
            c["bridge"], c["synthetic"] = reflected[5:]
            counts += c
        row(g, counts)
        total += counts
    row("total", total)
    print("javap and reflection agree per type")
    if args.dump:
        for cls, (_, b) in everything.items():
            print(cls, len(b))
    if args.counts:
        args.counts.write_text(json.dumps({cls: len(body) for cls, (_, body) in everything.items()}))
    parts = pack(everything)
    raw = b"".join(parts.values())
    if args.pack:
        for label, data in parts.items():
            (args.pack / label).write_bytes(data)
    text = "\n".join("\n".join((head, *body, "}")) for head, body in everything.values()).encode()
    print("\nLossy signature estimate, bytes:", {k: len(v) for k, v in parts.items()}, "total", len(raw))
    for label, data in [("Lossy packed estimate", raw), ("Normalized javap declarations", text)]:
        print(f"{label}: {len(data)} raw, {len(zlib.compress(data, 9))} zlib, {len(lzma.compress(data, preset=9))} xz")


main()
