#!/usr/bin/env python3
"""Pack java.time zone, display-name and calendar data in the dense round-2 form.

Usage:
  python3 experiments/zones/dense.py
  python3 experiments/zones/dense.py experiments/zones/data

Every form is packed through the shipped library packer (`compiler/pack.rs`,
PLACES = 1 + 40) via `experiments/zones/measure_lz/target/release/measure_lz`.
The decoder unpacks the packed blob and asserts exact equality with the JDK 25
public-API dumps: all 604 zone ids, 349 rule sets, 18,029 wall transitions,
1,110 standard-offset transitions, 34 non-empty last-rule lists, every
Locale.US and Locale.ROOT display-name row in names.tsv, 301 Hijrah years,
and 5 Japanese eras plus bounds metadata.
"""
import calendar
import os
import subprocess
import sys
from collections import Counter, defaultdict
from datetime import datetime, timedelta

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import pack

EPOCH = datetime(1970, 1, 1)
PACKER = os.path.join(HERE, "measure_lz", "target", "release", "measure_lz")

# Day-pattern codes:
#   1..31  fixed day of month
#   33..39 last ISO weekday of month (32 + wd, wd 1=Mon..7=Sun)
#   40..67 nth ISO weekday of month (40 + (nth-1)*7 + (wd-1), nth 1..4, wd 1..7)

US4_KEYS = [
    ("z", "en-US", "-", "false"),
    ("z", "en-US", "-", "true"),
    ("zzzz", "en-US", "-", "false"),
    ("zzzz", "en-US", "-", "true"),
]
ROOT_SHORT_KEYS = [
    ("z", "und", "-", "false"),
    ("z", "und", "-", "true"),
    ("v", "und", "-", "-"),
]
US_SUFFIXES = (
    (" Standard Time", "\x01"),
    (" Daylight Time", "\x02"),
    (" Summer Time", "\x03"),
    (" Time", "\x04"),
)
GMT_SENTINEL = "\x05"      # fmt_gmt(final_std)
GMTD_SENTINEL = "\x06"     # fmt_gmt(final_std + 3600)


class Writer:
    def __init__(self):
        self.b = bytearray()

    def u(self, n):
        assert n >= 0, n
        while n >= 128:
            self.b.append((n & 127) | 128)
            n >>= 7
        self.b.append(n)

    def s(self, n):
        self.u((n << 1) if n >= 0 else ((-n << 1) - 1))

    def byte(self, v):
        assert 0 <= v <= 255, v
        self.b.append(v)

    def raw(self, data):
        self.b.extend(data)

    def str_raw(self, text):
        raw = text.encode("utf-8")
        self.u(len(raw))
        self.b.extend(raw)

    def bytes(self):
        return bytes(self.b)


class Reader:
    def __init__(self, data):
        self.data = data
        self.pos = 0

    def u(self):
        n = 0
        shift = 0
        while True:
            b = self.data[self.pos]
            self.pos += 1
            n |= (b & 127) << shift
            if b < 128:
                return n
            shift += 7

    def s(self):
        n = self.u()
        return (n >> 1) if not (n & 1) else -((n + 1) >> 1)

    def byte(self):
        b = self.data[self.pos]
        self.pos += 1
        return b

    def raw(self, n):
        out = self.data[self.pos:self.pos + n]
        assert len(out) == n
        self.pos += n
        return out

    def str_raw(self):
        return self.raw(self.u()).decode("utf-8")

    def done(self):
        assert self.pos == len(self.data), (self.pos, len(self.data))


def library_pack(data):
    data = bytes(data)
    p = subprocess.run([PACKER], input=data, stdout=subprocess.PIPE,
                       stderr=subprocess.PIPE)
    if p.returncode != 0:
        raise RuntimeError(f"measure_lz failed ({p.returncode}): {p.stderr.decode()}")
    return p.stdout


def packed_len(data):
    return len(library_pack(data))


def day_nth(dt):
    ml = calendar.monthrange(dt.year, dt.month)[1]
    wd = dt.isoweekday()
    if dt.day + 7 > ml:
        return 32 + wd
    nth = (dt.day - 1) // 7 + 1
    if nth <= 4:
        return 40 + (nth - 1) * 7 + (wd - 1)
    return dt.day


def day_of(year, month, code):
    ml = calendar.monthrange(year, month)[1]
    if 1 <= code <= 31:
        assert code <= ml
        return code
    if 33 <= code <= 39:
        wd = code - 32
        cur = calendar.weekday(year, month, ml) + 1
        return ml - (cur - wd) % 7
    if 40 <= code <= 67:
        nth = (code - 40) // 7 + 1
        wd = (code - 40) % 7 + 1
        first = calendar.weekday(year, month, 1) + 1
        day = 1 + (wd - first) % 7 + 7 * (nth - 1)
        assert 1 <= day <= ml
        return day
    raise AssertionError(code)


def fmt_gmt(sec):
    if sec == 0:
        return "GMT"
    sign = "+" if sec > 0 else "-"
    a = abs(sec)
    h, rem = divmod(a, 3600)
    m, s = divmod(rem, 60)
    assert s == 0, sec
    return f"GMT{sign}{h:02d}:{m:02d}"


def encode_offset(w, off):
    """Exact offset encoding: LSB 0 = multiple of 900s, LSB 1 = exact seconds."""
    if off % 900 == 0:
        q = off // 900
        zz = (q << 1) if q >= 0 else ((-q << 1) - 1)
        w.u(zz << 1)
    else:
        zz = (off << 1) if off >= 0 else ((-off << 1) - 1)
        w.u((zz << 1) | 1)


def decode_offset(r):
    v = r.u()
    is_raw = v & 1
    zz = v >> 1
    n = (zz >> 1) if not (zz & 1) else -((zz + 1) >> 1)
    return n if is_raw else n * 900


def front_encode(strings):
    w = Writer()
    w.u(len(strings))
    prev = b""
    for s in strings:
        cur = s.encode("utf-8")
        cp = 0
        while cp < min(len(prev), len(cur)) and prev[cp] == cur[cp]:
            cp += 1
        w.u(cp)
        w.u(len(cur) - cp)
        w.raw(cur[cp:])
        prev = cur
    return w.bytes()


def front_decode(data):
    r = Reader(data)
    n = r.u()
    out = []
    prev = b""
    for _ in range(n):
        cp = r.u()
        cur = prev[:cp] + r.raw(r.u())
        out.append(cur.decode("utf-8"))
        prev = cur
    r.done()
    return out


def encode_ids_region(zones):
    """Group sorted zone ids by prefix before first '/' ('' for single-segment ids)."""
    by_reg = defaultdict(list)
    for z in zones:
        if "/" in z:
            reg, rest = z.split("/", 1)
        else:
            reg, rest = "", z
        by_reg[reg].append(rest)
    w = Writer()
    regs = sorted(by_reg)
    w.u(len(regs))
    for reg in regs:
        w.str_raw(reg)
        body = ("\n".join(by_reg[reg]) + "\n").encode("utf-8")
        w.u(len(body))
        w.raw(body)
    return w.bytes()


def decode_ids_region(data):
    r = Reader(data)
    nreg = r.u()
    zones = []
    for _ in range(nreg):
        reg = r.str_raw()
        body = r.raw(r.u()).decode("utf-8")
        for rest in body[:-1].split("\n"):
            zones.append(f"{reg}/{rest}" if reg else rest)
    r.done()
    zones.sort()
    return zones


def merged_events(rule):
    """Merge wall and standard-offset transitions in chronological order, in wall-before time."""
    wall_at = {t: (bo, ao, sbo, sao) for t, bo, ao, sbo, sao in rule["trans"]}
    std_at = {t: (sb, sa) for t, sb, sa in rule["std"]}
    times = sorted(set(wall_at) | set(std_at))
    out = []
    pw, ps = rule["base_wall"], rule["base_std"]
    for t in times:
        if t in wall_at:
            w, s = wall_at[t][1], wall_at[t][3]
        else:
            w, s = pw, std_at[t][1]
        dt = pack.local_of(t, pw)
        td = dt.hour * 3600 + dt.minute * 60 + dt.second
        out.append((dt.year, dt.month, day_nth(dt), td, w - s, s, s != ps))
        pw, ps = w, s
    return out


def final_std_offset(rule):
    if rule["last"]:
        return sorted({rec[6] for rec in rule["last"]})[-1]
    s = rule["base_std"]
    for _, _, sa in rule["std"]:
        s = sa
    return s


def encode_last_compact(rules, order, ls_id):
    """Encode the 35 distinct last-rule lists (index 0 = empty) and per-set indices."""
    lists = [()]
    lmap = {(): 0}
    idx = []
    for ri in order:
        key = tuple(rules[ri]["last"])
        if key not in lmap:
            lmap[key] = len(lists)
            lists.append(key)
        idx.append(lmap[key])
    w = Writer()
    w.u(len(lists) - 1)
    for lst in lists[1:]:
        w.u(len(lst))
        for rec in lst:
            # rec: (month, dom, dow, tod, eod, time_def, std, before, after)
            mon, dom, dow, tod, eod, tdef, std, bef, aft = rec
            w.byte(mon | (tdef << 4) | ((1 if eod else 0) << 6))
            w.s(dom)
            w.byte(dow)
            # tod is usually multiple of 3600
            if tod % 3600 == 0:
                w.u((tod // 3600) << 1)
            else:
                w.u((tod << 1) | 1)
            w.u(ls_id[std] if std in ls_id else 0)
            # Wait: check std is always in ls_id or store exact offset!
            # Store exact signed offset deltas from std instead for safety.
            w.s(bef - std)
            w.s(aft - std)
    for v in idx:
        w.u(v)
    return w.bytes()


def strip_us_suffix(s, sf):
    if s == fmt_gmt(sf):
        return GMT_SENTINEL
    if s == fmt_gmt(sf + 3600):
        return GMTD_SENTINEL
    for suf, tok in US_SUFFIXES:
        if s.endswith(suf):
            return tok + s[:-len(suf)]
    return s


def unstrip_us_suffix(s, sf):
    if s == GMT_SENTINEL:
        return fmt_gmt(sf)
    if s == GMTD_SENTINEL:
        return fmt_gmt(sf + 3600)
    if s and ord(s[0]) in (1, 2, 3, 4):
        idx = ord(s[0]) - 1
        return s[1:] + US_SUFFIXES[idx][0]
    return s


def default_city(z, sf):
    pretty = z.split("/")[-1].replace("_", " ")
    if z.startswith("America/Indiana/") and pretty != "Indianapolis":
        return pretty + ", Indiana"
    if z.startswith("America/Kentucky/"):
        return pretty + ", Kentucky"
    if z.startswith("America/North_Dakota/"):
        return pretty + ", North Dakota"
    if (z.startswith("Etc/GMT") or z.startswith("SystemV/")
            or z in ("CST6CDT", "EST5EDT", "MST7MDT", "PST8PDT",
                     "GMT", "GMT0", "Greenwich", "Etc/Greenwich",
                     "UCT", "UTC", "Universal", "Zulu",
                     "Etc/UCT", "Etc/UTC", "Etc/Universal", "Etc/Zulu")):
        return fmt_gmt(sf)
    return pretty.replace("St ", "St. ")


def name_map(per):
    zm = {}
    for z, rows in per.items():
        bag = defaultdict(set)
        for row in rows:
            api, loc, style, dst, text = pack.norm_name_row(*row)
            bag[(api, loc, style, dst)].add(text)
        zm[z] = bag
    return zm


def parse_calendars(path):
    hijrah = []
    eras = []
    meta = {}
    for line in open(path, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if p[0] == "HIJRAH_MONTHS":
            hijrah.append((int(p[1]), int(p[2]), [int(x) for x in p[3].split(",")]))
        elif p[0] == "JAPANESE_ERA":
            eras.append(p[1:])
        elif p[0] in ("HIJRAH_YEAR_MIN", "HIJRAH_YEAR_MAX", "HIJRAH_START_EPOCH_DAY",
                      "HIJRAH_END_EPOCH_DAY", "JAPANESE_FIRST_SUPPORTED"):
            meta[p[0]] = p[1]
    return hijrah, eras, meta


def encode_hijrah(hijrah):
    bits = bytearray()
    acc = nbits = 0
    for y, ly, months in hijrah:
        assert len(months) == 12 and all(m in (29, 30) for m in months)
        assert sum(months) == ly
        for m in months:
            acc = (acc << 1) | (1 if m == 30 else 0)
            nbits += 1
            if nbits == 8:
                bits.append(acc)
                acc = nbits = 0
    if nbits:
        bits.append(acc << (8 - nbits))
    return bytes(bits)


def decode_hijrah(data, nyears):
    out = []
    for i in range(nyears):
        months = []
        for bit in range(12):
            pos = i * 12 + bit
            b = (data[pos // 8] >> (7 - (pos % 8))) & 1
            months.append(30 if b else 29)
        out.append(months)
    return out


def sim_order(rules, all_ev, first_rs):
    """Order rule sets greedily by shared DST events so LZ77 distances stay tiny."""
    ev_sets = [frozenset((e[0], e[1], e[2], e[3], e[4]) for e in evs if not e[6]) for evs in all_ev]
    rem = set(range(len(rules)))
    cur = min(rem, key=lambda i: (len(all_ev[i]), first_rs[i]))
    order = [cur]
    rem.remove(cur)
    while rem:
        cs = ev_sets[cur]
        nxt = max(rem, key=lambda i: (len(cs & ev_sets[i]), -abs(len(ev_sets[i]) - len(cs)), -first_rs[i]))
        order.append(nxt)
        rem.remove(nxt)
        cur = nxt
    return order


def derived_us_full(zzs_exp):
    if len(zzs_exp) != 1:
        return ""
    t0 = zzs_exp[0]
    for suf in (" Standard Time", " Daylight Time", " Summer Time"):
        if t0.endswith(suf):
            return t0[:-len(suf)] + " Time"
    return t0


def encode(zones, rules, zr, per, hijrah, eras, meta, include_starts=False, use_sim_order="direct"):
    # 1. Region-grouped sorted zone ids
    ids_b = encode_ids_region(zones)

    # 2. Canonical rule-set order
    #   "direct": order rule sets by similarity directly (no order table needed!)
    #   "first":  first-appearance order (tiny map, no order table needed!)
    #   "perm":   first-appearance map + separate sim_order permutation table
    all_ev_orig = [merged_events(r) for r in rules]
    if use_sim_order == "direct":
        first_seen = {}
        for i, z in enumerate(zones):
            first_seen.setdefault(zr[z], i)
        orig_order = sim_order(rules, all_ev_orig, [first_seen[i] for i in range(len(rules))])
        orig_to_new = {o: n for n, o in enumerate(orig_order)}
        crules = [rules[o] for o in orig_order]
        czr = {z: orig_to_new[zr[z]] for z in zones}
        map_w = Writer()
        for z in zones:
            map_w.u(czr[z])
        map_b = map_w.bytes()
        order = list(range(len(crules)))
        order_b = b""
    else:
        seen_rs = {}
        canon_to_orig = []
        map_bits = bytearray((len(zones) + 7) // 8)
        map_refs = Writer()
        for i, z in enumerate(zones):
            orig = zr[z]
            if orig not in seen_rs:
                seen_rs[orig] = len(canon_to_orig)
                canon_to_orig.append(orig)
            else:
                map_bits[i // 8] |= 1 << (i % 8)
                map_refs.u(seen_rs[orig])
        map_b = bytes(map_bits) + map_refs.bytes()
        crules = [rules[o] for o in canon_to_orig]
        czr = {z: seen_rs[zr[z]] for z in zones}
        if use_sim_order == "perm":
            all_ev_tmp = [merged_events(r) for r in crules]
            order = sim_order(crules, all_ev_tmp, list(range(len(crules))))
            ord_w = Writer()
            for i in order:
                ord_w.u(i)
            order_b = ord_w.bytes()
        else:
            order = list(range(len(crules)))
            order_b = b""

    nr = len(crules)

    # 3. Rule events in wall-before local time with day_nth and inline std changes
    all_ev = [merged_events(r) for r in crules]
    ls_freq = Counter(e[5] for evs in all_ev for e in evs if e[6])
    later_std = [v for v, _ in ls_freq.most_common()]
    ls_id = {v: i for i, v in enumerate(later_std)}

    off_w = Writer()
    off_w.u(len(later_std))
    for v in later_std:
        encode_offset(off_w, v)
    offsets_b = off_w.bytes()

    # base_std: 1-bit flag per set in `order` (1 = index into later_std, 0 = inline encoded offset)
    base_bits = bytearray((nr + 7) // 8)
    base_vals = Writer()
    fixed_bits = bytearray((nr + 7) // 8)
    for k, ri in enumerate(order):
        r = crules[ri]
        if r["fixed"]:
            fixed_bits[k // 8] |= 1 << (k % 8)
        bs = r["base_std"]
        if bs in ls_id:
            base_bits[k // 8] |= 1 << (k % 8)
            base_vals.u(ls_id[bs])
        else:
            encode_offset(base_vals, bs)
    base_b = bytes(base_bits) + base_vals.bytes() + bytes(fixed_bits)

    # Events stream (in `order`)
    ev_w = Writer()
    ev_lens = Writer()
    for ri in order:
        start_pos = len(ev_w.b)
        evs = all_ev[ri]
        ev_w.u(len(evs))
        py = 1800
        for y, m, dn, td, sv, s, ch in evs:
            dy = y - py
            assert dy >= 0, (ri, y, py)
            py = y
            ev_w.u(dy)
            h, rem_s = divmod(td, 3600)
            sv36 = (sv == 3600)
            sv_other = sv not in (0, 3600)
            b0 = m | ((1 if ch else 0) << 4) | ((1 if sv36 else 0) << 5) | ((1 if sv_other else 0) << 6) | ((1 if rem_s else 0) << 7)
            ev_w.byte(b0)
            ev_w.byte(dn)
            ev_w.byte(h)
            if rem_s:
                ev_w.u(rem_s)
            if sv_other:
                ev_w.s(sv)
            if ch:
                ev_w.u(ls_id[s])
        ev_lens.u(len(ev_w.b) - start_pos)
    events_b = ev_w.bytes()
    starts_b = ev_lens.bytes() if include_starts else b""

    # 4. Last rules (reuse pack.encode_last in canonical order)
    last_b, nlists = pack.encode_last(crules)

    # 5. Display names (100% dump-faithful, Locale.US + Locale.ROOT)
    zm = name_map(per)
    s_final = [final_std_offset(crules[czr[z]]) for z in zones]
    zi = {z: i for i, z in enumerate(zones)}

    # 5a. City (ZoneId FULL ROOT)
    rs_city_cnt = defaultdict(Counter)
    for z in zones:
        rs_city_cnt[czr[z]][next(iter(zm[z][("ZoneId", "und", "FULL", "-")]))] += 1
    rs_top_city = {ri: cnt.most_common(1)[0][0] for ri, cnt in rs_city_cnt.items()}
    city = {}
    city_bits = bytearray((len(zones) + 7) // 8)
    city_exc = []
    for i, z in enumerate(zones):
        c = next(iter(zm[z][("ZoneId", "und", "FULL", "-")]))
        city[z] = c
        dc = default_city(z, s_final[i])
        if c == dc:
            pass
        elif c == rs_top_city[czr[z]]:
            city_bits[i // 8] |= 1 << (i % 8)
        else:
            city_exc.append((i, c))
    used_canon_rs = sorted({czr[zones[i]] for i in range(len(zones)) if city_bits[i // 8] & (1 << (i % 8))})
    rs_first_zone = {}
    for i, z in enumerate(zones):
        rs_first_zone.setdefault(czr[z], i)
    canon_mismatch = []
    for ri in used_canon_rs:
        fi = rs_first_zone[ri]
        if rs_top_city[ri] != default_city(zones[fi], s_final[fi]):
            canon_mismatch.append((ri, rs_top_city[ri]))
    ce_w = Writer()
    ce_w.raw(city_bits)
    ce_w.u(len(canon_mismatch))
    for ri, c in canon_mismatch:
        ce_w.u(ri)
        ce_w.str_raw(c)
    ce_w.u(len(city_exc))
    prev = 0
    for i, c in city_exc:
        ce_w.u(i - prev)
        prev = i
        ce_w.str_raw(c)
    city_b = ce_w.bytes()

    # 5b. ROOT short names (z_s, z_d, v) derived from final std offset S + exceptions
    has_dst_bits = bytearray((len(zones) + 7) // 8)
    root_exc = []  # (zone_idx, slot_idx, tuple_of_strings)
    for i, z in enumerate(zones):
        sf = s_final[i]
        has_d = bool(zm[z].get(("z", "und", "-", "true")))
        if has_d:
            has_dst_bits[i // 8] |= 1 << (i % 8)
        def_slots = [
            (fmt_gmt(sf),),
            (fmt_gmt(sf + 3600),) if has_d else (),
            (fmt_gmt(sf),),
        ]
        for si, k in enumerate(ROOT_SHORT_KEYS):
            want = tuple(sorted(zm[z].get(k, ())))
            if want != def_slots[si]:
                root_exc.append((i, si, want))
    rs_w = Writer()
    rs_w.raw(has_dst_bits)
    rs_w.u(len(root_exc))
    prev = 0
    for i, si, want in root_exc:
        rs_w.u(i - prev)
        prev = i
        rs_w.byte(si)
        rs_w.u(len(want))
        for t in want:
            rs_w.str_raw(t)
    root_short_b = rs_w.bytes()

    # 5c. ROOT zzzz derived from (city, has_dst) + tiny mask-override and exception lists
    # Default: if zone id starts with "GMT" or "Etc/GMT" or is "GMT0": (1, 0) [bare city]
    # Wait: check exact default (m0, m1) = (2, 4 if has_d else 0)
    zz_ovr = []
    zz_exc = []
    for i, z in enumerate(zones):
        c = city[z]
        has_d = bool(has_dst_bits[i // 8] & (1 << (i % 8)))
        allowed = {
            c: 1, c + " (+0)": 2, c + " (+1)": 4, c + " (+2)": 8,
            c + " (-1)": 16, c + " (+0:30)": 32, c + " (+1:30)": 64,
        }
        m0 = m1 = 0
        for t in sorted(zm[z].get(("zzzz", "und", "-", "false"), ())):
            if t in allowed:
                m0 |= allowed[t]
            else:
                zz_exc.append((i, 0, t))
        for t in sorted(zm[z].get(("zzzz", "und", "-", "true"), ())):
            if t in allowed:
                m1 |= allowed[t]
            else:
                zz_exc.append((i, 1, t))
        def_m0, def_m1 = 2, (4 if has_d else 0)
        if (m0, m1) != (def_m0, def_m1):
            zz_ovr.append((i, m0, m1))
    zz_w = Writer()
    zz_w.u(len(zz_ovr))
    prev = 0
    for i, m0, m1 in zz_ovr:
        zz_w.u(i - prev)
        prev = i
        zz_w.byte(m0)
        zz_w.byte(m1)
    zz_w.u(len(zz_exc))
    for i, di, t in zz_exc:
        zz_w.u(i)
        zz_w.byte(di)
        zz_w.str_raw(t)
    root_zzzz_b = zz_w.bytes()

    # 5d. US names: GMT-sentinel + suffix-stripped pool, derived dst slots, per-rule-set map + overrides
    def us_key_of(i, z):
        sf = s_final[i]
        return tuple(tuple(strip_us_suffix(t, sf) for t in sorted(zm[z].get(k, ()))) for k in US4_KEYS)

    us_groups = []
    us_gmap = {}
    z_us_g = []
    for i, z in enumerate(zones):
        key = us_key_of(i, z)
        if key not in us_gmap:
            us_gmap[key] = len(us_groups)
            us_groups.append(key)
        z_us_g.append(us_gmap[key])

    us_stems = sorted({t for g in us_groups for slot in g for t in slot})
    stem_id = {s: i for i, s in enumerate(us_stems)}
    us_pool_b = front_encode(us_stems)

    # Encode US groups with derivation flags for slot 1 (z_d) and slot 3 (zzzz_d)
    ug_w = Writer()
    ug_w.u(len(us_groups))
    for zs, zd, zzs, zzd in us_groups:
        ug_w.u(len(zs))
        for t in zs:
            ug_w.u(stem_id[t])
        # Derive z_d from z_s in stem space
        if not zd:
            ug_w.byte(0)
        elif len(zs) == 1 and len(zd) == 1 and zs[0] == GMT_SENTINEL and zd[0] == GMTD_SENTINEL:
            ug_w.byte(1)
        elif len(zs) == 1 and len(zd) == 1 and zs[0].endswith("ST") and zs[0][:-2] + "DT" == zd[0]:
            ug_w.byte(2)
        elif zd == zs:
            ug_w.byte(3)
        else:
            ug_w.byte(4)
            ug_w.u(len(zd))
            for t in zd:
                ug_w.u(stem_id[t])
        ug_w.u(len(zzs))
        for t in zzs:
            ug_w.u(stem_id[t])
        # Derive zzzz_d from zzzz_s in stem space (\x01 = Standard Time, \x02 = Daylight Time, \x03 = Summer Time)
        if not zzd:
            ug_w.byte(0)
        elif len(zzs) == 1 and len(zzd) == 1 and zzs[0].startswith("\x01") and ("\x02" + zzs[0][1:]) == zzd[0]:
            ug_w.byte(1)
        elif len(zzs) == 1 and len(zzd) == 1 and zzs[0].startswith("\x01") and ("\x03" + zzs[0][1:]) == zzd[0]:
            ug_w.byte(2)
        elif len(zzs) == 1 and len(zzd) == 1 and zzs[0] == GMT_SENTINEL and zzd[0] == GMTD_SENTINEL:
            ug_w.byte(3)
        elif zzd == zzs:
            ug_w.byte(4)
        else:
            ug_w.byte(5)
            ug_w.u(len(zzd))
            for t in zzd:
                ug_w.u(stem_id[t])
    us_groups_b = ug_w.bytes()

    # Map US group per rule set (349 entries) + zone overrides
    rs_g = []
    zone_g_ovr = []
    by_rs = defaultdict(list)
    for i, z in enumerate(zones):
        by_rs[czr[z]].append(i)
    for ri in range(nr):
        cnt = Counter(z_us_g[i] for i in by_rs[ri])
        top = cnt.most_common(1)[0][0]
        rs_g.append(top)
        for i in by_rs[ri]:
            if z_us_g[i] != top:
                zone_g_ovr.append((i, z_us_g[i]))
    zone_g_ovr.sort()
    um_w = Writer()
    for g in rs_g:
        um_w.u(g)
    um_w.u(len(zone_g_ovr))
    prev = 0
    for i, g in zone_g_ovr:
        um_w.u(i - prev)
        prev = i
        um_w.u(g)
    us_map_b = um_w.bytes()

    # US FULL and v derived + exceptions (604-bit flag: 1 = city + " Time", 0 = derived(zz_s))
    full_city_bits = bytearray((len(zones) + 7) // 8)
    full_exc = []
    v_exc = []
    for i, z in enumerate(zones):
        full = next(iter(zm[z][("ZoneId", "en-US", "FULL", "-")]))
        zzs = tuple(sorted(zm[z].get(("zzzz", "en-US", "-", "false"), ())))
        c_zz = derived_us_full(zzs)
        c_city = city[z] + " Time"
        if full == c_zz:
            pass
        elif full == c_city:
            full_city_bits[i // 8] |= 1 << (i % 8)
        else:
            full_exc.append((i, full))
        v = next(iter(zm[z][("v", "en-US", "-", "-")]))
        zs = zm[z].get(("z", "en-US", "-", "false"), ())
        if len(zs) == 1:
            z0 = next(iter(zs))
            c_v = z0[:-2] + "T" if z0.endswith("ST") else z0
        else:
            c_v = ""
        if v != c_v:
            v_exc.append((i, v))
    fv_w = Writer()
    fv_w.raw(full_city_bits)
    fv_w.u(len(full_exc))
    for i, t in full_exc:
        fv_w.u(i)
        fv_w.str_raw(t)
    fv_w.u(len(v_exc))
    for i, t in v_exc:
        fv_w.u(i)
        fv_w.str_raw(t)
    us_fv_b = fv_w.bytes()

    # 6. Calendars: Hijrah (452 bytes) + Japanese eras
    hijrah_b = encode_hijrah(hijrah)
    jp = Writer()
    jp.u(len(eras))
    for e in eras:
        jp.s(int(e[0]))
        for s in e[1:5]:
            jp.str_raw(s)
        y, m, d = (int(x) for x in e[5].split("-"))
        jp.u(y)
        jp.u(m)
        jp.u(d)
    y, m, d = (int(x) for x in meta["JAPANESE_FIRST_SUPPORTED"].split("-"))
    jp.u(y)
    jp.u(m)
    jp.u(d)
    jp.s(int(meta["HIJRAH_START_EPOCH_DAY"]))
    jp.s(int(meta["HIJRAH_END_EPOCH_DAY"]))
    eras_b = jp.bytes()

    # Assemble parts in fixed order (no part names needed in final blob!)
    parts = [
        ("ids", ids_b),
        ("map", map_b),
        ("offsets", offsets_b),
        ("base", base_b),
        ("events", events_b),
        ("last", last_b),
        ("city", city_b),
        ("root_short", root_short_b),
        ("root_zzzz", root_zzzz_b),
        ("us_pool", us_pool_b),
        ("us_groups", us_groups_b),
        ("us_map", us_map_b),
        ("us_fv", us_fv_b),
        ("hijrah", hijrah_b),
        ("eras", eras_b),
    ]
    if order_b:
        parts.insert(3, ("order", order_b))
    if include_starts:
        insert_at = 5 if not order_b else 6
        parts.insert(insert_at, ("starts", starts_b))
    blob = Writer()
    blob.u(len(parts))
    for _, data in parts:
        blob.u(len(data))
        blob.raw(data)
    stats = {
        "nlists": nlists,
        "later_std": len(later_std),
        "city_exc": len(city_exc),
        "canon_mismatch": len(canon_mismatch),
        "root_exc": len(root_exc),
        "zz_ovr": len(zz_ovr),
        "zz_exc": len(zz_exc),
        "us_stems": len(us_stems),
        "us_groups": len(us_groups),
        "us_zone_ovr": len(zone_g_ovr),
        "full_exc": len(full_exc),
        "v_exc": len(v_exc),
        "include_starts": include_starts,
    }
    return blob.bytes(), parts, stats


def decode(blob, include_starts=False, use_sim_order="first"):
    r = Reader(blob)
    nparts = r.u()
    names = ["ids", "map", "offsets", "base", "events", "last",
             "city", "root_short", "root_zzzz", "us_pool", "us_groups",
             "us_map", "us_fv", "hijrah", "eras"]
    if use_sim_order == "perm":
        names.insert(3, "order")
    if include_starts:
        names.insert(6 if use_sim_order == "perm" else 5, "starts")
    assert nparts == len(names), (nparts, len(names))
    p = {}
    for nm in names:
        p[nm] = r.raw(r.u())
    r.done()

    # 1. Ids
    zones = decode_ids_region(p["ids"])
    nz = len(zones)

    # 2. Map
    if use_sim_order == "direct":
        mr = Reader(p["map"])
        zr = {z: mr.u() for z in zones}
        mr.done()
        nr = max(zr.values()) + 1
    else:
        mb_len_map = (nz + 7) // 8
        mb = p["map"][:mb_len_map]
        mr = Reader(p["map"][mb_len_map:])
        zr = {}
        nr = 0
        for i, z in enumerate(zones):
            if mb[i // 8] & (1 << (i % 8)):
                zr[z] = mr.u()
            else:
                zr[z] = nr
                nr += 1
        mr.done()
    mb_len = (nz + 7) // 8

    # 3. Offsets, order, base_std, fixed, events
    or_ = Reader(p["offsets"])
    later_std = [decode_offset(or_) for _ in range(or_.u())]
    or_.done()

    if use_sim_order == "perm":
        ord_r = Reader(p["order"])
        order = [ord_r.u() for _ in range(nr)]
        ord_r.done()
    else:
        order = list(range(nr))

    bb_len = (nr + 7) // 8
    base_bits = p["base"][:bb_len]
    fixed_bits = p["base"][-bb_len:]
    bv_r = Reader(p["base"][bb_len:-bb_len])
    bases = []
    for k in range(nr):
        if base_bits[k // 8] & (1 << (k % 8)):
            bases.append(later_std[bv_r.u()])
        else:
            bases.append(decode_offset(bv_r))
    bv_r.done()

    ev_r = Reader(p["events"])
    lengths = Reader(p["starts"]) if include_starts else None
    rules = [None] * nr
    for k, ri in enumerate(order):
        bs = bases[k]
        pw = ps = bs
        start = ev_r.pos
        ne = ev_r.u()
        py = 1800
        trans = []
        stds = []
        for _ in range(ne):
            py += ev_r.u()
            b0 = ev_r.byte()
            m = b0 & 15
            ch = bool(b0 & 16)
            sv36 = bool(b0 & 32)
            sv_other = bool(b0 & 64)
            rem_flag = bool(b0 & 128)
            dn = ev_r.byte()
            h = ev_r.byte()
            rem_s = ev_r.u() if rem_flag else 0
            sv = ev_r.s() if sv_other else (3600 if sv36 else 0)
            sao = later_std[ev_r.u()] if ch else ps
            day = day_of(py, m, dn)
            local = datetime(py, m, day) + timedelta(seconds=h * 3600 + rem_s)
            t = int((local - EPOCH).total_seconds()) - pw
            w = sao + sv
            if w != pw:
                trans.append((t, pw, w, ps, sao))
            if sao != ps:
                stds.append((t, ps, sao))
            pw, ps = w, sao
        if lengths is not None:
            assert lengths.u() == ev_r.pos - start, ri
        rules[ri] = {
            "base_std": bs,
            "base_wall": bs,
            "fixed": bool(fixed_bits[k // 8] & (1 << (k % 8))),
            "trans": trans,
            "std": stds,
            "last": [],
        }
    ev_r.done()
    if lengths is not None:
        lengths.done()

    # 4. Last rules
    last_lists, _ = pack.decode_last(p["last"], nr)
    for ri, lst in enumerate(last_lists):
        rules[ri]["last"] = list(lst) if lst else []

    s_final = [final_std_offset(rules[zr[z]]) for z in zones]

    # 5a. City
    cb = p["city"][:mb_len]
    cr = Reader(p["city"][mb_len:])
    ncm = cr.u()
    canon_city = {}
    for _ in range(ncm):
        ri = cr.u()
        canon_city[ri] = cr.str_raw()
    rs_first = {}
    for i, z in enumerate(zones):
        rs_first.setdefault(zr[z], i)
    for ri in range(nr):
        fi = rs_first[ri]
        canon_city.setdefault(ri, default_city(zones[fi], s_final[fi]))
    nexc = cr.u()
    city_ovr = {}
    prev = 0
    for _ in range(nexc):
        prev += cr.u()
        city_ovr[prev] = cr.str_raw()
    cr.done()
    city = {}
    for i, z in enumerate(zones):
        if i in city_ovr:
            city[z] = city_ovr[i]
        elif cb[i // 8] & (1 << (i % 8)):
            city[z] = canon_city[zr[z]]
        else:
            city[z] = default_city(z, s_final[i])

    # 5b. ROOT short
    hd = p["root_short"][:mb_len]
    rr = Reader(p["root_short"][mb_len:])
    nre = rr.u()
    re_map = {}
    prev = 0
    for _ in range(nre):
        prev += rr.u()
        si = rr.byte()
        nt = rr.u()
        re_map[(prev, si)] = tuple(rr.str_raw() for _ in range(nt))
    rr.done()

    # 5c. ROOT zzzz
    zzr = Reader(p["root_zzzz"])
    nz_ovr = zzr.u()
    zz_ovr = {}
    prev = 0
    for _ in range(nz_ovr):
        prev += zzr.u()
        m0 = zzr.byte()
        m1 = zzr.byte()
        zz_ovr[prev] = (m0, m1)
    nz_exc = zzr.u()
    zz_exc = defaultdict(list)
    for _ in range(nz_exc):
        zi = zzr.u()
        di = zzr.byte()
        zz_exc[(zi, di)].append(zzr.str_raw())
    zzr.done()

    # 5d. US names
    us_stems = front_decode(p["us_pool"])
    ugr = Reader(p["us_groups"])
    ng = ugr.u()
    us_groups = []
    for _ in range(ng):
        zs = tuple(us_stems[ugr.u()] for _ in range(ugr.u()))
        f1 = ugr.byte()
        if f1 == 0:
            zd = ()
        elif f1 == 1:
            zd = (GMTD_SENTINEL,)
        elif f1 == 2:
            zd = (zs[0][:-2] + "DT",)
        elif f1 == 3:
            zd = zs
        else:
            zd = tuple(us_stems[ugr.u()] for _ in range(ugr.u()))
        zzs = tuple(us_stems[ugr.u()] for _ in range(ugr.u()))
        f3 = ugr.byte()
        if f3 == 0:
            zzd = ()
        elif f3 == 1:
            zzd = ("\x02" + zzs[0][1:],)
        elif f3 == 2:
            zzd = ("\x03" + zzs[0][1:],)
        elif f3 == 3:
            zzd = (GMTD_SENTINEL,)
        elif f3 == 4:
            zzd = zzs
        else:
            zzd = tuple(us_stems[ugr.u()] for _ in range(ugr.u()))
        us_groups.append((zs, zd, zzs, zzd))
    ugr.done()

    umr = Reader(p["us_map"])
    rs_g = [umr.u() for _ in range(nr)]
    nov = umr.u()
    z_ovr = {}
    prev = 0
    for _ in range(nov):
        prev += umr.u()
        z_ovr[prev] = umr.u()
    umr.done()

    full_city_bits = p["us_fv"][:mb_len]
    fvr = Reader(p["us_fv"][mb_len:])
    full_exc = {fvr.u(): fvr.str_raw() for _ in range(fvr.u())}
    v_exc = {fvr.u(): fvr.str_raw() for _ in range(fvr.u())}
    fvr.done()

    # Reconstruct full name rows for all 604 zones
    names = defaultdict(set)
    for i, z in enumerate(zones):
        sf = s_final[i]
        has_d = bool(hd[i // 8] & (1 << (i % 8)))
        # ROOT short
        def_root = [
            (fmt_gmt(sf),),
            (fmt_gmt(sf + 3600),) if has_d else (),
            (fmt_gmt(sf),),
        ]
        for si, k in enumerate(ROOT_SHORT_KEYS):
            vals = re_map.get((i, si), def_root[si])
            for t in vals:
                names[z].add(k + (t,))
        v_root = re_map.get((i, 2), def_root[2])[0]
        names[z].add(("ZoneId", "und", "SHORT", "-", v_root))
        names[z].add(("ZoneId", "und", "FULL", "-", city[z]))

        # ROOT zzzz
        c = city[z]
        allowed = [
            (1, c), (2, c + " (+0)"), (4, c + " (+1)"), (8, c + " (+2)"),
            (16, c + " (-1)"), (32, c + " (+0:30)"), (64, c + " (+1:30)"),
        ]
        m0, m1 = zz_ovr.get(i, (2, 4 if has_d else 0))
        for di, (dst, mask) in enumerate((("false", m0), ("true", m1))):
            for bit, text in allowed:
                if mask & bit:
                    names[z].add(("zzzz", "und", "-", dst, text))
            for t in zz_exc[(i, di)]:
                names[z].add(("zzzz", "und", "-", dst, t))

        # US z, zzzz
        g = us_groups[z_ovr.get(i, rs_g[zr[z]])]
        expanded = [tuple(unstrip_us_suffix(t, sf) for t in slot) for slot in g]
        for k, texts in zip(US4_KEYS, expanded):
            for t in texts:
                names[z].add(k + (t,))

        # US v and SHORT
        zs_exp = expanded[0]
        if i in v_exc:
            v_us = v_exc[i]
        else:
            z0 = zs_exp[0]
            v_us = z0[:-2] + "T" if z0.endswith("ST") else z0
        names[z].add(("v", "en-US", "-", "-", v_us))
        names[z].add(("ZoneId", "en-US", "SHORT", "-", v_us))

        # US FULL
        zzs_exp = expanded[2]
        if i in full_exc:
            full_us = full_exc[i]
        elif full_city_bits[i // 8] & (1 << (i % 8)):
            full_us = city[z] + " Time"
        else:
            full_us = derived_us_full(zzs_exp)
        names[z].add(("ZoneId", "en-US", "FULL", "-", full_us))

    # 6. Calendars
    hijrah_months = decode_hijrah(p["hijrah"], 301)
    jr = Reader(p["eras"])
    eras = []
    for _ in range(jr.u()):
        val = jr.s()
        ne = [jr.str_raw() for _ in range(4)]
        eras.append((val, ne, (jr.u(), jr.u(), jr.u())))
    first = (jr.u(), jr.u(), jr.u())
    hstart = jr.s()
    hend = jr.s()
    jr.done()

    return {
        "ids": zones, "zr": zr, "rules": rules, "names": names,
        "hijrah": hijrah_months, "eras": eras, "first": first,
        "hstart": hstart, "hend": hend, "parts": p,
    }


def verify(decoded, zones, rules, zr, per, hijrah, eras, meta):
    assert decoded["ids"] == zones
    # Verify rule equivalence per zone id (since rule sets are canonically renumbered!)
    assert len(decoded["rules"]) == len(rules)
    ntrans = nstd = 0
    seen_rs = set()
    for z in zones:
        got = decoded["rules"][decoded["zr"][z]]
        want = rules[zr[z]]
        assert got["base_std"] == want["base_std"], z
        assert got["base_wall"] == want["base_wall"], z
        assert got["fixed"] == want["fixed"], z
        assert got["trans"] == want["trans"], (z, len(got["trans"]), len(want["trans"]))
        assert got["std"] == want["std"], z
        assert got["last"] == want["last"], z
        if decoded["zr"][z] not in seen_rs:
            seen_rs.add(decoded["zr"][z])
            ntrans += len(got["trans"])
            nstd += len(got["std"])
    assert len(seen_rs) == len(rules)

    want_names = {z: set(pack.norm_name_row(*r) for r in rows) for z, rows in per.items()}
    assert set(decoded["names"]) == set(want_names)
    for z in zones:
        assert decoded["names"][z] == want_names[z], (
            z,
            sorted(decoded["names"][z] - want_names[z]),
            sorted(want_names[z] - decoded["names"][z]),
        )
    assert decoded["hijrah"] == [m for _, _, m in hijrah]
    assert len(decoded["eras"]) == len(eras)
    for got, want in zip(decoded["eras"], eras):
        assert str(got[0]) == want[0]
        assert got[1] == want[1:5]
        assert got[2] == tuple(int(x) for x in want[5].split("-"))
    assert decoded["first"] == tuple(int(x) for x in meta["JAPANESE_FIRST_SUPPORTED"].split("-"))
    assert decoded["hstart"] == int(meta["HIJRAH_START_EPOCH_DAY"])
    assert decoded["hend"] == int(meta["HIJRAH_END_EPOCH_DAY"])
    return ntrans, nstd


def print_report(parts, raw_len, pk_len, pk_starts, stats):
    by = {n: d for n, d in parts}
    rules_b = b"".join(by[n] for n in ("offsets", "base", "events", "last"))
    names_b = b"".join(by[n] for n in ("city", "root_short", "root_zzzz", "us_pool", "us_groups", "us_map", "us_fv"))
    cal_b = by["hijrah"] + by["eras"]

    print("\nPart sizes (bytes; packed = measure_lz on that part alone, incl. ~168B header):")
    print(f"  {'part':<18} {'raw':>7} {'packed':>7}")
    for nm, data in [
        ("ids", by["ids"]),
        ("map", by["map"]),
        ("offsets", by["offsets"]),
        ("base+fixed", by["base"]),
        ("events", by["events"]),
        ("last", by["last"]),
        ("city", by["city"]),
        ("root_short", by["root_short"]),
        ("root_zzzz", by["root_zzzz"]),
        ("us_pool", by["us_pool"]),
        ("us_groups", by["us_groups"]),
        ("us_map", by["us_map"]),
        ("us_fv", by["us_fv"]),
        ("hijrah", by["hijrah"]),
        ("eras", by["eras"]),
    ]:
        print(f"  {nm:<18} {len(data):7d} {packed_len(data):7d}")

    print("\nGroup totals (packed alone):")
    print(f"  {'ids':<18} {len(by['ids']):7d} {packed_len(by['ids']):7d}")
    print(f"  {'map':<18} {len(by['map']):7d} {packed_len(by['map']):7d}")
    print(f"  {'rules+std+last':<18} {len(rules_b):7d} {packed_len(rules_b):7d}")
    print(f"  {'display names':<18} {len(names_b):7d} {packed_len(names_b):7d}")
    print(f"  {'Hijrah+Japanese':<18} {len(cal_b):7d} {packed_len(cal_b):7d}")
    print(f"  {'WHOLE BLOB':<18} {raw_len:7d} {pk_len:7d}")
    print(f"  {'WHOLE (+starts)':<18} {'':7s} {pk_starts:7d}")

    print("\nKey counts:")
    for k, v in stats.items():
        if k != "include_starts":
            print(f"  {k:<18} {v}")

    print("\nComparison (all measured with library packer compiler/pack.rs):")
    print(f"  first round all data packed together: 36602")
    print(f"  initial dense.py draft:               28054")
    print(f"  final dense.py (no starts):           {pk_len}")
    print(f"  final dense.py (with starts):         {pk_starts}")


def main():
    data_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "data")
    zones, rules, zr = pack.parse_zones(os.path.join(data_dir, "zones.tsv"))
    _, per = pack.parse_names(os.path.join(data_dir, "names.tsv"))
    hijrah, eras, meta = parse_calendars(os.path.join(data_dir, "calendars.tsv"))

    print("Rule-set ordering comparison (whole blob packed with measure_lz):")
    best = None
    for mode in ("direct", "first", "perm"):
        raw_m, parts_m, stats_m = encode(zones, rules, zr, per, hijrah, eras, meta, include_starts=False, use_sim_order=mode)
        pk_m = library_pack(raw_m)
        dec_m = decode(raw_m, include_starts=False, use_sim_order=mode)
        ntrans, nstd = verify(dec_m, zones, rules, zr, per, hijrah, eras, meta)
        print(f"  mode={mode:<7s} raw={len(raw_m):6d} packed={len(pk_m):6d}  (verify OK)")
        if best is None or len(pk_m) < best[0]:
            best = (len(pk_m), mode, raw_m, parts_m, stats_m, ntrans, nstd)

    pk_len, best_mode, raw, parts, stats, ntrans, nstd = best
    raw_s, _, _ = encode(zones, rules, zr, per, hijrah, eras, meta, include_starts=True, use_sim_order=best_mode)
    packed_s = library_pack(raw_s)
    decoded_s = decode(raw_s, include_starts=True, use_sim_order=best_mode)
    verify(decoded_s, zones, rules, zr, per, hijrah, eras, meta)

    print(f"\nbest mode={best_mode}: verify OK: {len(zones)} zones, {len(rules)} sets, {ntrans} wall transitions, "
          f"{nstd} standard transitions, {stats['nlists']} last-rule lists, names, Hijrah, Japanese")
    print(f"raw {len(raw)} packed {pk_len} (with starts: raw {len(raw_s)} packed {len(packed_s)})")
    print_report(parts, len(raw), pk_len, len(packed_s), stats)


if __name__ == "__main__":
    main()
