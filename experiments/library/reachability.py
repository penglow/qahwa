#!/usr/bin/env python3
"""Closed-world worklist over a fixed graph modeled on Reachability.java."""
from collections import deque


DISPATCH = {"Base.value": {"Live": "Live.value", "Dead": "Dead.value", "Dormant": "Dormant.value"}}
INITIALIZERS = {"Live": ("Base", "Defaulted"), "Dormant": ("Base",)}
EDGES = {
    "invoke": [("site", "Base.value")],
    "make": [("alloc", "Live")],
    "Live.<clinit>": [("call", "Helper.markLive")],
    "Live.value": [("call", "Library.answer")],
    "Dormant.touch": [("init", "Dormant")],
}


def reachable(first, second, *, replay_sites=True, replay_receivers=True):
    edges = {**EDGES, "main": [("call", first), ("call", second),
                              ("mention", "Dead"), ("call", "Dormant.touch")]}
    work = deque([("call", "main")])
    seen = {event: set() for event in ("call", "site", "alloc", "init", "mention")}
    trace = []

    def join(site, receiver):
        if target := DISPATCH[site].get(receiver):
            work.append(("call", target))

    while work:
        event, name = work.popleft()
        if name in seen[event]:
            continue
        seen[event].add(name)
        if event == "call":
            work.extend(edges.get(name, ()))
        if event == "site":
            trace.append(f"site {name}")
            if replay_receivers:
                for receiver in seen["alloc"]:
                    join(name, receiver)
        if event == "alloc":
            trace.append(f"allocate {name}")
            work.append(("init", name))
            if replay_sites:
                for site in seen["site"]:
                    join(site, name)
        if event == "init":
            work.extend(("init", parent) for parent in INITIALIZERS.get(name, ()))
            work.append(("call", f"{name}.<clinit>"))
    return seen, trace


def main():
    expected = {"main", "invoke", "make", "Live.value", "Library.answer", "Helper.markLive",
                "Live.<clinit>", "Base.<clinit>", "Defaulted.<clinit>", "Dormant.<clinit>", "Dormant.touch"}
    for first, second, expected_trace in [
        ("invoke", "make", ["site Base.value", "allocate Live"]),
        ("make", "invoke", ["allocate Live", "site Base.value"]),
    ]:
        seen, trace = reachable(first, second)
        assert trace == expected_trace, trace
        assert seen["call"] == expected, seen
        assert seen["alloc"] == {"Live"} and seen["mention"] == {"Dead"}, seen
        print(f"{' -> '.join(trace)}: {', '.join(sorted(seen['call']))}")

    # Negative controls: removing either direction loses a real method and its transitive callee.
    site_first, _ = reachable("invoke", "make", replay_sites=False)
    alloc_first, _ = reachable("make", "invoke", replay_receivers=False)
    for seen in [site_first, alloc_first]:
        assert expected - seen["call"] == {"Live.value", "Library.answer"}, seen
    print("Both one-sided controls miss Live.value and Library.answer")


if __name__ == "__main__":
    main()
