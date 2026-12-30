#!/usr/bin/env python3
"""Measure packed sizes for java.time zone data.

Usage:
  python3 pack.py zones data/zones.tsv
  python3 pack.py names data/names.tsv
  python3 pack.py calendars data/calendars.tsv

All sizes are bytes. "Deflate" means Python zlib raw deflate at level 9
(wbits=-15), used as a stand-in for a gzip-like packer. Every packed form
is unpacked and checked against the plain dump before its size is printed.
"""

import calendar
import sys
import zlib
from collections import defaultdict
from datetime import datetime, timedelta

EPOCH = datetime(1970, 1, 1)
SEP = "\t"


def deflate(b: bytes) -> bytes:
    c = zlib.compressobj(level=9, wbits=-15)
    return c.compress(b) + c.flush()


class Writer:
    def __init__(self):
        self.b = bytearray()

    def u(self, n: int):
        assert n >= 0, n
        while n >= 0x80:
            self.b.append((n & 0x7F) | 0x80)
            n >>= 7
        self.b.append(n)

    def s(self, n: int):
        self.u((n << 1) if n >= 0 else ((-n << 1) - 1))

    def raw(self, data: bytes):
        self.b.extend(data)

    def string(self, s: str):
        data = s.encode("utf-8")
        self.u(len(data))
        self.raw(data)

    def blob(self, data: bytes):
        self.u(len(data))
        self.raw(data)

    def bytes(self) -> bytes:
        return bytes(self.b)


class Reader:
    def __init__(self, data: bytes):
        self.data = data
        self.pos = 0

    def u(self) -> int:
        shift = 0
        n = 0
        while True:
            byte = self.data[self.pos]
            self.pos += 1
            n |= (byte & 0x7F) << shift
            if byte < 0x80:
                return n
            shift += 7

    def s(self) -> int:
        n = self.u()
        return (n >> 1) if not (n & 1) else -((n + 1) >> 1)

    def raw(self, n: int) -> bytes:
        out = self.data[self.pos:self.pos + n]
        assert len(out) == n
        self.pos += n
        return out

    def string(self) -> str:
        return self.raw(self.u()).decode("utf-8")

    def blob(self) -> bytes:
        return self.raw(self.u())

    def done(self):
        assert self.pos == len(self.data), (self.pos, len(self.data))


# ---------------------------------------------------------------- zone dump

def parse_zones(path):
    zones = []
    rules = {}
    current = None
    for line in open(path, encoding="utf-8"):
        p = line.rstrip("\n").split(SEP)
        k = p[0]
        if k == "ZONE":
            zones.append(p[1])
        elif k == "RULESET":
            i = int(p[1])
            rules[i] = {
                "zones": p[3].split(","),
                "base_std": 0, "base_wall": 0, "fixed": False,
                "trans": [], "std": [], "last": [],
            }
        elif k == "RULESET_BASE":
            r = rules[int(p[1])]
            r["base_std"] = int(p[2])
            r["base_wall"] = int(p[3])
            r["fixed"] = p[4] == "true"
        elif k == "TRANS":
            rules[int(p[1])]["trans"].append(tuple(int(x) for x in p[2:7]))
        elif k == "STDTRANS":
            rules[int(p[1])]["std"].append(tuple(int(x) for x in p[2:5]))
        elif k == "LASTRULE":
            r = rules[int(p[1])]
            tdef = {"UTC": 0, "WALL": 1, "STANDARD": 2}[p[7]]
            r["last"].append((
                int(p[2]), int(p[3]), int(p[4]), int(p[5]),
                p[6] == "true", tdef, int(p[8]), int(p[9]), int(p[10]),
            ))
    zr = {}
    for i in sorted(rules):
        for z in rules[i]["zones"]:
            assert z not in zr
            zr[z] = i
    assert sorted(zr) == sorted(zones)
    for r in rules.values():
        assert len(r["last"]) in (0, 2)
    return zones, [rules[i] for i in sorted(rules)], zr


# ------------------------------------------------------------ name encoding

def common_prefix(a: bytes, b: bytes) -> int:
    n = min(len(a), len(b))
    i = 0
    while i < n and a[i] == b[i]:
        i += 1
    return i


def encode_names_naive(ids):
    w = Writer()
    w.u(len(ids))
    for s in ids:
        w.string(s)
    return w.bytes()


def encode_names_linked(ids):
    """Front-coded names: link back to the previous sorted name."""
    w = Writer()
    w.u(len(ids))
    prev = b""
    for i, s in enumerate(ids):
        cur = s.encode("utf-8")
        p = common_prefix(prev, cur) if i > 0 else 0
        w.u(1 if i > 0 else 0)          # link distance back (0 = no link)
        w.u(p)                           # bytes copied from linked name
        w.u(len(cur) - p)
        w.raw(cur[p:])
        prev = cur
    return w.bytes()


def decode_names_linked(data):
    r = Reader(data)
    n = r.u()
    out = []
    for i in range(n):
        back = r.u()
        p = r.u()
        suffix = r.raw(r.u())
        if back == 0:
            assert i == 0 and p == 0
            name = suffix
        else:
            assert back == 1 and i > 0
            name = out[i - back][:p] + suffix
        out.append(name)
    r.done()
    return [x.decode("utf-8") for x in out]


def encode_mapping(ids, zr, nrules):
    by_rule = [[] for _ in range(nrules)]
    for idx, z in enumerate(ids):
        by_rule[zr[z]].append(idx)
    w = Writer()
    for lst in by_rule:
        w.u(len(lst))
        prev = -1
        for idx in lst:
            w.u(idx - prev - 1)
            prev = idx
    return w.bytes()


def decode_mapping(data, ids, nrules):
    r = Reader(data)
    zr = {}
    seen = set()
    for ri in range(nrules):
        cnt = r.u()
        prev = -1
        for _ in range(cnt):
            idx = prev + 1 + r.u()
            assert 0 <= idx < len(ids) and idx not in seen
            seen.add(idx)
            zr[ids[idx]] = ri
            prev = idx
    r.done()
    assert len(seen) == len(ids)
    return zr


# --------------------------------------------------------- ruleset sections

def encode_meta(rules):
    w = Writer()
    fixed_bits = bytearray((len(rules) + 7) // 8)
    for i, r in enumerate(rules):
        w.s(r["base_std"])
        w.s(r["base_wall"] - r["base_std"])
        if r["fixed"]:
            fixed_bits[i // 8] |= 1 << (i % 8)
    w.raw(bytes(fixed_bits))
    return w.bytes()


def decode_meta(data, n):
    r = Reader(data)
    out = []
    for _ in range(n):
        base_std = r.s()
        base_wall = base_std + r.s()
        out.append({"base_std": base_std, "base_wall": base_wall, "fixed": False})
    bits = r.raw((n + 7) // 8)
    for i in range(n):
        out[i]["fixed"] = bool(bits[i // 8] & (1 << (i % 8)))
    r.done()
    return out


def encode_wall_a(rules):
    w = Writer()
    for r in rules:
        trans = r["trans"]
        w.u(len(trans))
        prev_t = 0
        prev_off = r["base_wall"]
        for t, bo, ao, sbo, sao in trans:
            assert bo == prev_off, (t, bo, prev_off)
            w.s(t - prev_t)
            w.s(ao - bo)
            prev_t = t
            prev_off = ao
    return w.bytes()


def decode_wall_a(data, metas):
    r = Reader(data)
    out = []
    for i, rmeta in enumerate(metas):
        n = r.u()
        prev_t = 0
        prev_off = rmeta["base_wall"]
        trans = []
        for _ in range(n):
            t = prev_t + r.s()
            ao = prev_off + r.s()
            trans.append((t, prev_off, ao))
            prev_t = t
            prev_off = ao
        out.append(trans)
    r.done()
    return out


def encode_std(rules):
    w = Writer()
    for r in rules:
        std = r["std"]
        w.u(len(std))
        prev_t = 0
        prev = r["base_std"]
        for t, b, a in std:
            assert b == prev, (t, b, prev)
            w.s(t - prev_t)
            w.s(a - b)
            prev_t = t
            prev = a
    return w.bytes()


def decode_std(data, metas):
    r = Reader(data)
    out = []
    for rmeta in metas:
        n = r.u()
        prev_t = 0
        prev = rmeta["base_std"]
        lst = []
        for _ in range(n):
            t = prev_t + r.s()
            a = prev + r.s()
            lst.append((t, prev, a))
            prev_t = t
            prev = a
        out.append(lst)
    r.done()
    return out


def encode_last(rules):
    lists = []
    index = {}
    per_rule = []
    for r in rules:
        key = tuple(r["last"])
        if not key:
            per_rule.append(-1)
        else:
            if key not in index:
                index[key] = len(lists)
                lists.append(key)
            per_rule.append(index[key])
    w = Writer()
    w.u(len(lists))
    for lst in lists:
        w.u(len(lst))
        for month, dom, dow, nanos, eod, tdef, std, before, after in lst:
            assert nanos % 1_000_000_000 == 0
            w.u(month)
            w.s(dom)
            w.u(dow)
            w.u(nanos // 1_000_000_000)
            w.u(1 if eod else 0)
            w.u(tdef)
            w.s(std)
            w.s(before - std)
            w.s(after - before)
    for idx in per_rule:
        w.u(idx + 1)
    return w.bytes(), len(lists)


def decode_last(data, nrules):
    r = Reader(data)
    nlists = r.u()
    lists = []
    for _ in range(nlists):
        n = r.u()
        lst = []
        for _ in range(n):
            month = r.u()
            dom = r.s()
            dow = r.u()
            nanos = r.u() * 1_000_000_000
            eod = bool(r.u())
            tdef = r.u()
            std = r.s()
            before = std + r.s()
            after = before + r.s()
            lst.append((month, dom, dow, nanos, eod, tdef, std, before, after))
        lists.append(tuple(lst))
    per_rule = []
    for _ in range(nrules):
        idx = r.u() - 1
        per_rule.append(None if idx < 0 else lists[idx])
    r.done()
    return per_rule, nlists


# -------------------------------------------------------- transition rules

def local_of(t, offset):
    return EPOCH + timedelta(seconds=t + offset)


def rule_date(year, desc):
    """First month/day matching a rule descriptor in the given year."""
    kind, month, a, b = desc
    ml = calendar.monthrange(year, month)[1]
    if kind == 0:  # fixed day
        day = a
        assert 1 <= day <= ml
    else:          # day-of-week + nth (0 = last)
        dow, nth = a, b
        if nth == 0:
            day = ml
            wd = datetime(year, month, day).isoweekday()
            day -= (wd - dow) % 7
        else:
            day = 1 + (dow - datetime(year, month, 1).isoweekday()) % 7 + 7 * (nth - 1)
            assert day <= ml, (year, month, desc, day)
    return day


def extract_b(rules, threshold):
    """Rules with at least `threshold` consecutive years, plus singles."""
    out = []
    for r in rules:
        rules_list, exc_idx = find_runs_with_threshold(r["trans"], r["base_wall"], threshold)
        out.append((rules_list, [r["trans"][i] for i in exc_idx]))
    return out


def find_runs_with_threshold(trans, base_wall, threshold):
    infos = []
    prev_off = base_wall
    for idx, (t, bo, ao, sbo, sao) in enumerate(trans):
        assert bo == prev_off
        prev_off = ao
        dt = local_of(t, bo)
        tod = dt.hour * 3600 + dt.minute * 60 + dt.second
        ml = calendar.monthrange(dt.year, dt.month)[1]
        dow = dt.isoweekday()
        nth = 0 if dt.day + 7 > ml else (dt.day - 1) // 7 + 1
        dfix = (0, dt.month, dt.day, 0)
        ddow = (1, dt.month, dow, nth)
        infos.append((dt.year, tod, bo, ao - bo, dfix, ddow))
    runs = []
    for kind in (0, 1):
        groups = defaultdict(list)
        for idx, (y, tod, bo, delta, dfix, ddow) in enumerate(infos):
            desc = dfix if kind == 0 else ddow
            groups[(desc, tod, bo, delta)].append((y, idx))
        for (desc, tod, bo, delta), items in groups.items():
            items.sort()
            start = 0
            for j in range(1, len(items) + 1):
                if j == len(items) or items[j][0] != items[j - 1][0] + 1:
                    run = items[start:j]
                    if len(run) >= threshold:
                        runs.append((len(run), desc, tod, bo, delta, run))
                    start = j
    runs.sort(key=lambda x: (-x[0], x[1]))
    used = set()
    chosen = []
    for length, desc, tod, bo, delta, items in runs:
        idxs = [idx for _, idx in items]
        if any(idx in used for idx in idxs):
            continue
        used.update(idxs)
        chosen.append({
            "from": items[0][0], "to": items[-1][0],
            "desc": desc, "tod": tod, "before": bo, "delta": delta,
        })
    chosen.sort(key=lambda r: (r["from"], r["desc"], r["tod"], r["before"]))
    exceptions = [i for i in range(len(trans)) if i not in used]
    return chosen, exceptions


def encode_wall_b(extracted):
    w = Writer()
    for rules_list, exceptions in extracted:
        w.u(len(rules_list))
        for r in rules_list:
            kind, month, a, b = r["desc"]
            w.u(r["from"] - 1800)
            w.u(r["to"] - r["from"])
            w.u(kind)
            w.u(month)
            if kind == 0:
                w.u(a)
            else:
                w.u(a)  # day of week
                w.u(b)  # 0 = last, 1..5 = nth
            w.u(r["tod"])
            w.s(r["before"])
            w.s(r["delta"])
        w.u(len(exceptions))
        prev_t = 0
        for t, bo, ao, sbo, sao in exceptions:
            w.s(t - prev_t)
            w.s(bo)
            w.s(ao - bo)
            prev_t = t
    return w.bytes()


def decode_wall_b(data, metas):
    r = Reader(data)
    out = []
    for rmeta in metas:
        nr = r.u()
        rules_list = []
        for _ in range(nr):
            y0 = 1800 + r.u()
            y1 = y0 + r.u()
            kind = r.u()
            month = r.u()
            if kind == 0:
                desc = (0, month, r.u(), 0)
            else:
                dow = r.u()
                nth = r.u()
                desc = (1, month, dow, nth)
            tod = r.u()
            before = r.s()
            delta = r.s()
            for year in range(y0, y1 + 1):
                day = rule_date(year, desc)
                local = datetime(year, month, day) + timedelta(seconds=tod)
                t = int((local - EPOCH).total_seconds()) - before
                rules_list.append((t, before, before + delta))
        ne = r.u()
        prev_t = 0
        exceptions = []
        for _ in range(ne):
            t = prev_t + r.s()
            bo = r.s()
            ao = bo + r.s()
            exceptions.append((t, bo, ao))
            prev_t = t
        trans = sorted(rules_list + exceptions)
        out.append(trans)
    r.done()
    return out


# ------------------------------------------------------------- verification

def std_at(base_std, std_list, t):
    off = base_std
    for st, b, a in std_list:
        if st <= t:
            off = a
        else:
            break
    return off


def verify_form(name, decoded, base_metas, decoded_std, decoded_last,
                rules, zones, zr_decoded, ids_decoded):
    assert ids_decoded == zones, name
    assert zr_decoded == {z: i for i, r in enumerate(rules) for z in r["zones"]}, name
    total_t = total_std = total_last = 0
    for i, (orig, meta, trans, std, last) in enumerate(
            zip(rules, base_metas, decoded, decoded_std, decoded_last)):
        assert meta["base_std"] == orig["base_std"], (name, i, "base_std")
        assert meta["base_wall"] == orig["base_wall"], (name, i, "base_wall")
        assert meta["fixed"] == orig["fixed"], (name, i, "fixed")
        assert std == orig["std"], (name, i, "std list")
        # Standard offset before and at every wall transition must match dump.
        want = [(t, bo, ao) for t, bo, ao, sbo, sao in orig["trans"]]
        assert trans == want, (name, i, "trans", len(trans), len(want))
        for t, bo, ao, sbo, sao in orig["trans"]:
            assert std_at(meta["base_std"], std, t - 1) == sbo, (name, i, t, "sbo")
            assert std_at(meta["base_std"], std, t) == sao, (name, i, t, "sao")
        assert last == (tuple(orig["last"]) if orig["last"] else None), (name, i, "last")
        total_t += len(trans)
        total_std += len(std)
        total_last += len(last or ())
    return total_t, total_std, total_last


# ---------------------------------------------------------------- reporting

def measure_parts(parts):
    """parts: list of (name, bytes) -> raw/deflate per part and total."""
    rows = []
    whole = Writer()
    for name, b in parts:
        whole.blob(b)
        rows.append((name, len(b), len(deflate(b))))
    total = whole.bytes()
    return rows, len(total), len(deflate(total))


def print_table(title, rows, total_raw, total_deflate):
    print(f"\n{title}")
    print(f"{'part':<28} {'raw':>9} {'deflate':>9}")
    for name, raw, d in rows:
        print(f"{name:<28} {raw:>9} {d:>9}")
    print(f"{'TOTAL':<28} {total_raw:>9} {total_deflate:>9}")


def run_zones(zones_path):
    zones, rules, zr = parse_zones(zones_path)
    print(f"zones={len(zones)} rulesets={len(rules)} "
          f"transitions={sum(len(r['trans']) for r in rules)} "
          f"std_transitions={sum(len(r['std']) for r in rules)} "
          f"last_rules={sum(len(r['last']) for r in rules)}")

    names_naive = encode_names_naive(zones)
    names_linked = encode_names_linked(zones)
    assert decode_names_linked(names_linked) == zones
    mapping = encode_mapping(zones, zr, len(rules))
    assert decode_mapping(mapping, zones, len(rules)) == zr

    meta = encode_meta(rules)
    metas = decode_meta(meta, len(rules))

    wall_a = encode_wall_a(rules)
    dec_a = decode_wall_a(wall_a, metas)

    std_bytes = encode_std(rules)
    dec_std = decode_std(std_bytes, metas)

    last_bytes, nlists = encode_last(rules)
    dec_last, _ = decode_last(last_bytes, len(rules))

    verify_form("a", dec_a, metas, dec_std, dec_last,
                rules, zones, zr, decode_names_linked(names_linked))
    print(f"verify form a: OK (all {len(zones)} zones, "
          f"{sum(len(r['trans']) for r in rules)} transitions, "
          f"{sum(len(r['std']) for r in rules)} standard transitions, "
          f"{nlists} distinct last-rule lists)")

    # Form b: choose threshold 2 by default; report rule/exception counts.
    extracted = extract_b(rules, threshold=2)
    nrules_b = sum(len(x[0]) for x in extracted)
    nexc_b = sum(len(x[1]) for x in extracted)
    wall_b = encode_wall_b(extracted)
    dec_b = decode_wall_b(wall_b, metas)
    verify_form("b", dec_b, metas, dec_std, dec_last,
                rules, zones, zr, zones)
    print(f"verify form b: OK (all {len(zones)} zones, {nrules_b} yearly rules, "
          f"{nexc_b} single exceptions, threshold=2)")

    # Sizes
    rows_a, tr_a, td_a = measure_parts([
        ("ruleset base/counts", meta),
        ("wall transitions (a)", wall_a),
        ("standard transitions", std_bytes),
        ("last rules", last_bytes),
    ])
    rows_b, tr_b, td_b = measure_parts([
        ("ruleset base/counts", meta),
        ("wall rules+exceptions (b)", wall_b),
        ("standard transitions", std_bytes),
        ("last rules", last_bytes),
    ])
    rows_c, tr_c, td_c = measure_parts([
        ("region names naive", names_naive),
        ("region names linked (c)", names_linked),
        ("zone->ruleset map", mapping),
    ])

    print_table("Form (a): every transition explicit (variable-length deltas)", rows_a, tr_a, td_a)
    print_table("Form (b): yearly rules + single exceptions", rows_b, tr_b, td_b)
    print_table("Form (c): region names as prefix-shared list with links", rows_c, tr_c, td_c)

    # Recommended combination: (b) rules + (c) linked names + mapping.
    rows_all, tr_all, td_all = measure_parts([
        ("region names linked", names_linked),
        ("zone->ruleset map", mapping),
        ("ruleset base/counts", meta),
        ("wall rules+exceptions (b)", wall_b),
        ("standard transitions", std_bytes),
        ("last rules", last_bytes),
    ])
    print_table("Combined: (b) + (c) + mapping", rows_all, tr_all, td_all)

    rows_a_all, tr_a_all, td_a_all = measure_parts([
        ("region names linked", names_linked),
        ("zone->ruleset map", mapping),
        ("ruleset base/counts", meta),
        ("wall transitions (a)", wall_a),
        ("standard transitions", std_bytes),
        ("last rules", last_bytes),
    ])
    print_table("Combined: (a) + (c) + mapping", rows_a_all, tr_a_all, td_a_all)

    # Threshold comparison for form b wall part alone and whole (b).
    print("\nForm (b) threshold comparison (wall part only; raw / deflate):")
    for th in (2, 3, 4, 5, 10):
        ex = extract_b(rules, threshold=th)
        b = encode_wall_b(ex)
        nr = sum(len(x[0]) for x in ex)
        ne = sum(len(x[1]) for x in ex)
        print(f"  threshold {th:>2}: rules={nr:>4} exceptions={ne:>5} "
              f"raw={len(b):>6} deflate={len(deflate(b)):>6}")


def parse_names(path):
    distinct = []
    per_zone = defaultdict(list)
    for line in open(path, encoding="utf-8"):
        p = line.rstrip("\n").split(SEP)
        if p[0] == "NAME":
            distinct.append(tuple(p[1:]))
        elif p[0] == "ZONENAME":
            per_zone[p[1]].append(tuple(p[2:]))
    return distinct, per_zone


def pack_string_table(strings):
    """Length-prefixed strings, sorted, unique."""
    w = Writer()
    w.u(len(strings))
    for s in strings:
        w.string(s)
    return w.bytes()


def encode_prefix_strings(strings):
    """Prefix-shared string list (front coded, linked to previous)."""
    w = Writer()
    w.u(len(strings))
    prev = b""
    for s in strings:
        cur = s.encode("utf-8")
        p = common_prefix(prev, cur)
        w.u(p)
        w.u(len(cur) - p)
        w.raw(cur[p:])
        prev = cur
    return w.bytes()


def decode_prefix_strings(data):
    r = Reader(data)
    n = r.u()
    out = []
    prev = b""
    for _ in range(n):
        p = r.u()
        suffix = r.raw(r.u())
        cur = prev[:p] + suffix
        out.append(cur.decode("utf-8"))
        prev = cur
    r.done()
    return out


def norm_name_row(api, loc, style, dst, text):
    # v and ZoneId.getDisplayName do not depend on daylight saving state.
    if api in ("v", "ZoneId"):
        dst = "-"
    return (api, loc, style, dst, text)


def run_names(path):
    distinct_raw, per_zone_raw = parse_names(path)
    distinct = sorted(set(norm_name_row(*r) for r in distinct_raw))
    print("Display names sampled over every zone and every offset state:")
    all_names = set()
    for api, loc, style, dst, text in distinct:
        all_names.add(text)
    cats = defaultdict(set)
    counts = defaultdict(int)
    for api, loc, style, dst, text in distinct:
        key = (api, loc, style, dst) if api not in ("v", "ZoneId") else (api, loc, style, "-")
        cats[key].add(text)
        counts[key] += 1
    print("  distinct (api, locale, style, daylight) categories:")
    for key in sorted(cats):
        print(f"    {key}: {len(cats[key])} distinct strings")
    print(f"  all distinct strings: {len(all_names)}")
    print(f"  distinct NAME rows: {len(distinct)}")

    entries = []
    for z in sorted(per_zone_raw):
        seen = set(norm_name_row(*r) for r in per_zone_raw[z])
        for e in sorted(seen):
            entries.append((z,) + e)
    zlist = sorted(per_zone_raw)
    zi = {z: i for i, z in enumerate(zlist)}
    print(f"  per-zone name entries (zone, api, locale, style, dst, text): {len(entries)}")

    # Pool of all distinct strings, plain sorted and front-coded (prefix-shared).
    pool = sorted(all_names)
    pool_plain = pack_string_table(pool)
    pool_prefix = encode_prefix_strings(pool)
    assert decode_prefix_strings(pool_prefix) == pool

    cat_keys = sorted(cats)
    cat_idx = {k: i for i, k in enumerate(cat_keys)}
    pool_idx = {s: i for i, s in enumerate(pool)}
    zone_bytes = encode_prefix_strings(zlist)
    assert decode_prefix_strings(zone_bytes) == zlist

    ent = Writer()
    ent.u(len(entries))
    prev_z = 0
    for z, api, loc, style, dst, text in entries:
        key = (api, loc, style, dst) if api not in ("v", "ZoneId") else (api, loc, style, "-")
        zi_cur = zi[z]
        ent.u(zi_cur - prev_z)
        prev_z = zi_cur
        ent.u(cat_idx[key])
        ent.u(pool_idx[text])

    # Unpack and check every per-zone name entry.
    r = Reader(ent.bytes())
    n = r.u()
    assert n == len(entries)
    z = 0
    for expected in entries:
        z += r.u()
        ci = r.u()
        si = r.u()
        assert zlist[z] == expected[0]
        key = cat_keys[ci]
        assert pool[si] == expected[5]
        assert key == ((expected[1], expected[2], expected[3], expected[4])
                       if expected[1] not in ("v", "ZoneId")
                       else (expected[1], expected[2], expected[3], "-"))
    r.done()

    print("\nPacked sizes:")
    rows, tr, td = measure_parts([
        ("all strings plain pool", pool_plain),
        ("all strings prefix pool", pool_prefix),
        ("zone id list linked", zone_bytes),
        ("per-zone name entries", ent.bytes()),
    ])
    print(f"{'part':<28} {'raw':>9} {'deflate':>9}")
    for name, raw, d in rows:
        print(f"{name:<28} {raw:>9} {d:>9}")

    rows2, tr2, td2 = measure_parts([
        ("zone id list linked", zone_bytes),
        ("all strings prefix pool", pool_prefix),
        ("per-zone name entries", ent.bytes()),
    ])
    print_table("Names packed (prefix-shared pool + index table)", rows2, tr2, td2)
    print(f"String pools only: plain raw={len(pool_plain)} deflate={len(deflate(pool_plain))}; "
          f"prefix raw={len(pool_prefix)} deflate={len(deflate(pool_prefix))}")


def run_calendars(path):
    hijrah = []
    eras = []
    for line in open(path, encoding="utf-8"):
        p = line.rstrip("\n").split(SEP)
        if p[0] == "HIJRAH_MONTHS":
            y = int(p[1])
            months = [int(x) for x in p[3].split(",")]
            hijrah.append((y, int(p[2]), months))
        elif p[0] == "JAPANESE_ERA":
            eras.append(p[1:])
    print(f"Hijrah years={len(hijrah)} from {hijrah[0][0]} to {hijrah[-1][0]}")
    # 12 bits per year: 1 = 30 days, 0 = 29 days.
    bits = Writer()
    for y, ly, months in hijrah:
        assert len(months) == 12 and all(m in (29, 30) for m in months)
        assert sum(months) == ly
        v = 0
        for m in months:
            v = (v << 1) | (1 if m == 30 else 0)
        bits.raw(v.to_bytes(2, "big"))
    raw_bits = bits.bytes()
    # Dense bitstream: 12 bits/year.
    bitbuf = bytearray()
    acc = 0
    nbits = 0
    for y, ly, months in hijrah:
        for m in months:
            acc = (acc << 1) | (1 if m == 30 else 0)
            nbits += 1
            if nbits == 8:
                bitbuf.append(acc)
                acc = 0
                nbits = 0
    if nbits:
        bitbuf.append(acc << (8 - nbits))
    dense = bytes(bitbuf)
    # Decode and verify.
    out = []
    for i in range(len(hijrah)):
        v = 0
        for bit in range(12):
            byte = dense[(i * 12 + bit) // 8]
            b = (byte >> (7 - ((i * 12 + bit) % 8))) & 1
            v = (v << 1) | b
        months = [30 if (v >> (11 - j)) & 1 else 29 for j in range(12)]
        out.append(months)
    assert all(out[i] == hijrah[i][2] for i in range(len(hijrah)))
    # Year lengths as one bit per year.
    ybits = bytearray((len(hijrah) + 7) // 8)
    for i, (y, ly, months) in enumerate(hijrah):
        if ly == 355:
            ybits[i // 8] |= 1 << (7 - i % 8)
    print("Hijrah month lengths, 12 bits per year (1=30, 0=29):")
    print(f"  dense bits: raw={len(dense)} deflate={len(deflate(dense))} "
          f"(verify OK, {len(hijrah)} years, {len(hijrah) * 12} bits)")
    print(f"  year-length bits only: raw={len(ybits)} deflate={len(deflate(ybits))}")
    print("Japanese eras:")
    for e in eras:
        print("  ", " | ".join(e))


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(2)
    mode, path = sys.argv[1], sys.argv[2]
    if mode == "zones":
        run_zones(path)
    elif mode == "names":
        run_names(path)
    elif mode == "calendars":
        run_calendars(path)
    else:
        raise SystemExit("unknown mode " + mode)


if __name__ == "__main__":
    main()
