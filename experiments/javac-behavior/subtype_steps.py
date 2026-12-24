#!/usr/bin/env python3
"""Count the work a plain Java subtype check does, to choose limits for Qahwa.

A small model: classes with one or more supertypes, `? super` arguments, no capture or bounds.
A type is a variable name (str) or (class, arg, ...); the argument ("?", T) means `? super T`.
One step is one question "is S a subtype of T?". Questions already on the stack answer no,
because an endless proof is not a proof. The memo keeps finished answers of one top-level check.
"""
import sys

sys.setrecursionlimit(20000)


class Limit(Exception):
    pass


def subst(t, env):
    if isinstance(t, str):
        return env.get(t, t)
    return (t[0], *(subst(a, env) for a in t[1:]))


def size(t):
    return 1 if isinstance(t, str) else 1 + sum(size(a) for a in t[1:])


def supertype(s, name, table):
    """The parameterization of class `name` that `s` inherits, or None."""
    if s[0] == name:
        return s
    params, parents = table[s[0]]
    env = dict(zip(params, s[1:]))
    for p in parents:
        found = supertype(subst(p, env), name, table)
        if found:
            return found
    return None


def check(table, s, t, max_steps, max_depth, memo=True):
    done, stack = {}, set()
    seen = {"steps": 0, "depth": 0, "largest": 0}

    def sub(s, t, depth):
        key = (s, t)
        if memo and key in done:
            return done[key]
        if key in stack:
            return False
        seen["steps"] += 1
        seen["depth"] = max(seen["depth"], depth)
        seen["largest"] = max(seen["largest"], size(s), size(t))
        if seen["steps"] > max_steps:
            raise Limit("step limit")
        if depth > max_depth:
            raise Limit("depth limit")
        stack.add(key)
        up = supertype(s, t[0], table)
        ok = up is not None and all(contains(a, b, depth) for a, b in zip(up[1:], t[1:]))
        stack.discard(key)
        done[key] = ok
        return ok

    def contains(a, b, depth):
        if b[0] != "?":
            return a == b
        lower = a[1] if a[0] == "?" else a
        return sub(b[1], lower, depth + 1)

    try:
        answer = "yes" if sub(s, t, 1) else "no"
    except Limit as e:
        answer = str(e)
    return answer, seen


def sup(t):
    return ("?", t)


def kp1():
    table = {"N": (["Z"], []), "C": ([], [("N", sup(("N", sup(("C",)))))])}
    return table, ("C",), ("N", sup(("C",)))


def kp2():
    table = {"N": (["Z"], []), "A": ([], []),
             "C": (["X"], [("N", sup(("N", sup(("C", ("C", "X"))))))])}
    return table, ("C", ("A",)), ("N", sup(("C", ("A",))))


def kp3(n):
    table = {"N": (["Z"], []), "A": ([], []), "C0": (["X"], [("N", ("N", sup("X")))])}
    for i in range(1, n + 1):
        table[f"C{i}"] = (["X"], [(f"C{i-1}", (f"C{i-1}", "X"))])
    a = ("A",)
    return table, (f"C{n}", ("N", sup(a))), ("N", sup((f"C{n}", a)))


def nested(n):
    """An ordinary use: Comparator<? super Comparator<? super ... A>> passed to its own type."""
    table = {"N": (["Z"], []), "A": ([], [])}
    t = ("A",)
    for _ in range(n):
        t = ("N", sup(t))
    return table, t, t


if __name__ == "__main__":
    print("| input | memo | answer | steps | depth | largest type (nodes) |\n|---|---|---|---:|---:|---:|")
    cases = [("kp1 cycle", kp1()), ("kp2 expanding", kp2())]
    cases += [(f"kp3 n={n}", kp3(n)) for n in (2, 4, 6, 8, 10, 12, 16)]
    cases += [("nested 5", nested(5)), ("nested 50", nested(50))]
    for name, (table, s, t) in cases:
        for memo in (True, False):
            answer, seen = check(table, s, t, 10_000, 100, memo)
            print(f"| {name} | {'yes' if memo else 'no'} | {answer} | {seen['steps']} | {seen['depth']} | {seen['largest']} |")
    print("\nThe same with depth 5,000, to see where the answer would have been:\n")
    for n in (4, 6, 8, 10):
        answer, seen = check(*kp3(n), 10_000, 5_000)
        print(f"kp3 n={n}: {answer}, steps {seen['steps']}, depth {seen['depth']}, largest type {seen['largest']}")
