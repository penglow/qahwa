#!/usr/bin/env python3
"""Check the dump's standard-offset timeline against JDK's values in window.tsv.

Usage: python3 check_window.py data/zones.tsv data/window.tsv
"""
import sys


def main():
    zones_path, window_path = sys.argv[1], sys.argv[2]
    rules = {}
    for line in open(zones_path, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if p[0] == "RULESET":
            rules[int(p[1])] = {"base": None, "std": []}
        elif p[0] == "RULESET_BASE":
            rules[int(p[1])]["base"] = (int(p[2]), int(p[3]))
        elif p[0] == "STDTRANS":
            rules[int(p[1])]["std"].append((int(p[2]), int(p[3]), int(p[4])))

    def std_at(ri, t):
        r = rules[ri]
        off = r["base"][0]
        for st, b, a in r["std"]:
            if st <= t:
                off = a
            else:
                break
        return off

    # WINDOW_BASE columns: ri, offset, stdOffset; epoch is WINDOW_START.
    start = None
    for line in open(window_path, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if p[0] == "WINDOW_START":
            start = int(p[1])
            break
    bad_base = bad_trans = checked = 0
    for line in open(window_path, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if p[0] == "WINDOW_BASE":
            ri = int(p[1])
            off, std = int(p[2]), int(p[3])
            checked += 1
            if std_at(ri, start) != std:
                bad_base += 1
        elif p[0] == "WINDOW_TRANS":
            ri = int(p[1])
            t = int(p[2])
            sbo, sao = int(p[5]), int(p[6])
            checked += 2
            if std_at(ri, t - 1) != sbo or std_at(ri, t) != sao:
                bad_trans += 1
    print(f"checked={checked} base_mismatches={bad_base} transition_mismatches={bad_trans}")
    if bad_base or bad_trans:
        sys.exit(1)


if __name__ == "__main__":
    main()
