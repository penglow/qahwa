# Time zone and calendar data for `java.time`

Date: 2026-12-30.

Versions measured: Temurin JDK 25.0.5.1 (tzdata 2026f), Python 3.14.10,
Node 22.24.0, 24.23.0 and 26.14.0 (all ICU 78.3, Unicode 17.0, tzdata 2026e).
Sizes are bytes. "Deflate" is Python `zlib` raw deflate at level 9
(`wbits=-15`), used only as a gzip-like packer stand-in. [measured]

## Question

How much data do the time zone rules for `java.time` (`ZoneId`, `ZoneRules`,
`ZonedDateTime`) take, and which source is best? What extra data do display
names and the other calendars need? Can JavaScript `Intl` supply the data at
run time?

## Short answer

- **Measured:** JDK 25 has 604 zone ids, 349 distinct rule sets, 18,029
  explicit transitions across those sets, 1,110 standard-offset transitions,
  35 distinct last-rule lists (34 non-empty), and 406 distinct offsets.
- **Measured:** The whole zone data is small enough to ship. With every
  transition written as variable-length differences, rules + zone names +
  mapping take **120,191 bytes raw, 20,696 bytes after deflate** (rules only);
  adding names and the zone map gives **127,095 raw / 26,066 deflated**.
  With yearly rules + exceptions, the same data is **78,799 raw / 32,478
  deflated**. Yearly rules save 48 KB raw and cost 6.4 KB after deflate.
- **Measured:** Display names add real data: 1,727 distinct strings across
  Locale.US and Locale.ROOT (z/zzzz/v and `ZoneId.getDisplayName`), 13,521
  bytes raw as a prefix-shared string pool (4,387 deflated), and 49,231 raw /
  15,293 deflated including the per-zone mapping table.
- **Measured:** `Intl` cannot be exact. All 604 JDK ids are accepted by
  `Intl.DateTimeFormat` (186 are absent from `Intl.supportedValuesOf`), and
  old local-mean-time seconds are kept in all 495 zones that have them, but
  29 of 604 zones differ from JDK over 1850-2100 (112 transition differences),
  and `Intl` exposes only wall offsets and names, never standard offset,
  DST state, or last rules.
- **Measured:** Hijrah needs a 3,612-bit month-length table: 452 bytes raw,
  378 deflated. Japanese needs 5 era names and start dates. Minguo and Thai
  Buddhist need only year offsets (`-1911` and `+543`) and era labels.
- **Measured (round 2):** Using the shipped library packer (`compiler/pack.rs`,
  `PLACES = 1 + 40`), all zone rules, standard changes, last rules, 604 ids,
  map, Locale.US + Locale.ROOT display names, Hijrah, and Japanese eras pack
  to **19,279 bytes** (**19,782** with a per-set byte-length index for fast
  single-zone skips), down from **36,602** for the round-1 layout packed with
  the same packer. Adding an estimated **~1,431 bytes** for a ~265-line Java
  decoder (at 5.4 packed bytes/line) gives **~20,710 bytes** (**~21,213** with
  the skip index), below the 22,000-byte target. See **Round 2** below for the
  full comparison and byte-level specification.

### Recommendation (five lines)

1. Ship the zone data in Qahwa; do not use the host's `Intl` for `java.time`.
2. Store the 349 rule sets, 604 linked zone names, mapping, 1,110 standard
   transitions and last rules.
3. Use yearly rules + exceptions (form b) if wasm data is uncompressed; use
   explicit differences (form a) if stored compressed (6.4 KB smaller deflated).
4. Add the prefix-shared display-name pool and its per-zone table when patterns
   `z`, `zzzz`, `v` or `ZoneId.getDisplayName` are supported.
5. Add the 452-byte Hijrah table, 5 Japanese era dates, and two year offsets.

## Evidence

API documentation used: JDK 25 `java.time.zone`
([ZoneRules](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/zone/ZoneRules.html),
[ZoneOffsetTransitionRule](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/zone/ZoneOffsetTransitionRule.html)),
`java.time.chrono` ([HijrahDate](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/chrono/HijrahDate.html),
[JapaneseEra](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/chrono/JapaneseEra.html)),
and the ECMAScript `Intl.DateTimeFormat` /
`Intl.supportedValuesOf` documentation. [read]

### 1. What JDK 25 has [measured]

Measured through the public API by `Dump.java zones` and `check_window.py`:

| Item | Count |
|---|---:|
| Region ids in `ZoneId.getAvailableZoneIds()` | 604 |
| Distinct `ZoneRules` sets (groups by `ZoneRules.equals`) | 349 |
| Fixed-offset rule sets | 27 |
| Rule sets with transitions | 322 |
| `getTransitions()` entries over distinct rule sets | 18,029 |
| `getTransitions()` entries if summed over all 604 ids | 29,326 |
| Standard-offset transitions found (JDK has no public list for these) | 1,110 |
| — of which at the same instant as a wall transition | 921 |
| — of which standalone (wall offset unchanged) | 189 |
| Distinct `getTransitionRules()` lists (including empty) | 35 (34 non-empty) |
| Last-rule records (2 in each of 111 sets) | 222 |
| Distinct `ZoneOffset` values (seconds) seen anywhere in the dump | 406 |

The standard-offset count needs a note. `ZoneRules.getTransitions()` omits
standard-offset-only changes. `Dump.java` samples `getStandardOffset` every
hour from 1800 to 2200 and binary-searches each interval where it differs.
`check_window.py` then compares the reconstructed standard-offset timeline
against 77,325 JDK values at 1850 and at every transition from 1850 to 2100:
**0 mismatches**. [measured] A same-hour change away and back would be missed;
none was seen. [guessed: unlikely in tzdb]

### 2. Packed sizes of zone data [measured]

`pack.py zones` packs the dump with unsigned/signed LEB128 varints and checks
by unpacking that every rule set, zone, transition, offset, standard offset
and last rule matches the dump for all 604 zones. Both forms report **OK for
all 604 zones, 18,029 transitions, 1,110 standard transitions**.

| Part | Form (a) raw | (a) deflate | Form (b) raw | (b) deflate |
|---|---:|---:|---:|---:|
| Rule-set base offsets and counts | 1,347 | 996 | 1,347 | 996 |
| Wall transitions | 109,722 | 14,456 | 61,426 | 20,998 |
| Standard transitions | 7,841 | 5,261 | 7,841 | 5,261 |
| Last rules | 1,272 | 454 | 1,272 | 454 |
| **Rules total** | **120,191** | **20,696** | **71,895** | **27,140** |

- **Form (a):** every wall transition as `(time delta, offset-after minus
  offset-before)`, variable-length. [measured]
- **Form (b):** recurring transitions found from the dump and written as
  yearly rules (month, weekday + nth/last or fixed day, local time, offsets,
  from/to year), with single transitions as exceptions. With threshold 2:
  2,081 rules cover 14,302 transitions and 3,727 are single exceptions.
  Thresholds 3, 4, 5 and 10 gave larger wall parts (64,412 / 68,504 / 73,931 /
  93,125 bytes raw; 21,374 / 21,495 / 21,451 / 21,720 deflated), so
  threshold 2 was used. [measured]
- Rules are smaller raw; explicit differences are smaller after deflate,
  because repeated delta bytes compress very well. [measured]

Form (c), region names as a prefix-shared list linked to the previous sorted
name, and the zone-to-rule-set map:

| Part | Raw | Deflate |
|---|---:|---:|
| Region names, naive length-prefixed | 9,256 | 3,851 |
| Region names, prefix-shared with links | 5,620 | 3,486 |
| Zone-to-rule-set map | 1,280 | 946 |
| **Form (c) total (prefix-shared + map)** | **6,900** | **4,432** |

*(Correction in round 2: round 1 listed 16,162 raw / 7,737 deflated as the form
(c) total, which counted both the naive and prefix-shared region-name lists.
The combined rows below already used the single prefix-shared list.)*

Combined zone data (names + map + rules) [measured]:

| Combination | Raw | Deflate |
|---|---:|---:|
| Form (a) + form (c) + map | 127,095 | 26,066 |
| Form (b) + form (c) + map | 78,799 | 32,478 |

### 3. JavaScript `Intl` compared with JDK 25 [measured]

`intl_compare.mjs` compares all 604 JDK ids from 1850-01-01 to 2100-01-01
against the `nextTransition` dump in `window.tsv`, sampling every 2 days and
binary-searching each changed interval. Results were identical on Node
22.24.0, 24.23.0 and 26.14.0 (all ICU 78.3, tzdata 2026e; JDK has tzdata
2026f).

| Measurement | Result |
|---|---:|
| `Intl.supportedValuesOf("timeZone")` | 418 |
| JDK ids not in that list | 186 (aliases such as `Asia/Kolkata`, `UTC`, `US/Eastern`, `Etc/GMT+5`, many `Brazil/*`, `SystemV/*`) |
| JDK ids rejected by `Intl.DateTimeFormat` | 0 of 604 |
| Zones with equal 1850 offset and transition list | 575 of 604 |
| Zones differing | 29 |
| JDK transitions vs Intl transitions (all 604 ids, per zone) | 65,782 vs 65,762 |
| JDK transitions missing at that instant in Intl | 66 |
| Extra Intl transitions | 46 |
| Same instant with different offset | 0 |
| Total transition differences (missing + extra + changed) | 112 |
| 1850 base-offset mismatches | 0 |
| Zones with non-minute offset in 1850; exact matches | 495; **495** |

Old local mean time seconds are kept: for example `America/New_York` in 1850
is `-17,762 s` (`GMT-04:56:02`), `Africa/Monrovia` is `-2,588 s`, and
`Asia/Kolkata` is `+21,208 s`, all equal to the JDK. [measured]

The 29 differing zones are 21 Brazilian/America/Brazil ids, `America/Havana`
and `Cuba`, and six `SystemV/*` ids. Examples: `America/Sao_Paulo` has two
historical transitions moved (1965-03-31 vs 1965-04-01, 1966-03-01 02:00 vs
03:00); `America/Havana` has two extra future transitions (2026-11-01 and
2027-03-14); `SystemV/EST5EDT` lacks four 1900-1901 transitions. The exact
cause is not separated from the tzdata 2026e/2026f difference. [measured
differences; guessed: mostly version difference]

Timing to find all transitions of one zone over 250 years with 2-day sampling
and binary search [measured]:

| Node | Median per zone | Min | Max | `America/New_York` |
|---|---:|---:|---:|---:|
| 22.24.0 | 36.36 ms | 28.93 ms | 59.63 ms | 41.69 ms |
| 24.23.0 | 36.49 ms | 28.98 ms | 56.93 ms | 51.96 ms |
| 26.14.0 | 31.21 ms | 27.93 ms | 52.56 ms | 38.30 ms |

Standard offset and daylight saving cannot be told apart through `Intl`.
There is no API for either; `Intl` gives only the wall offset and an optional
localized name. In 2024 January/July, 208 zones have different wall offsets;
the en-US long name contains "Daylight" or "Summer" in 190 of them, and not
in 18 (for example Antarctica/Troll, Asia/Almaty, EST5EDT, Europe/Dublin).
`Africa/Casablanca` in 2024 has JDK standard offset 0 and `isDaylightSavings`
true while its wall offset is +3600 and Intl says "Western European Summer
Time" in both January and July. [measured]

**Could `Intl` ever be exact?** No. Even with matching tzdb versions, it
exposes only point-in-time wall offsets and CLDR names, not standard offsets,
DST flags, transition rules, last rules, or JDK's locale data; its data and
names depend on the host's ICU/tzdata version. [measured + reasoning]

### 4. Display names and pattern letters [measured]

`pack.py names` samples every zone in every offset state for Locale.US and
Locale.ROOT (`und` in rows below). Distinct strings per category:

| API | Style/state | Locale.US | Locale.ROOT |
|---|---|---:|---:|
| `z` | short standard | 70 | 42 |
| `z` | short daylight | 51 | 36 |
| `zzzz` | long standard | 185 | 449 |
| `zzzz` | long daylight | 125 | 315 |
| `v` | generic short | 69 | 42 |
| `ZoneId.getDisplayName` | SHORT | 69 | 42 |
| `ZoneId.getDisplayName` | FULL | 244 | 445 |

There are **1,727 distinct strings** in total and 7,796 per-zone entries after
collapsing DST duplicates for `v` and `ZoneId.getDisplayName`.

| Packed display-name data | Raw | Deflate |
|---|---:|---:|
| Plain string pool (length + UTF-8) | 23,668 | 7,689 |
| Prefix-shared string pool | 13,521 | 4,387 |
| Zone id list (prefix-shared) | 5,016 | 3,309 |
| Per-zone name entries (index table) | 30,687 | 7,394 |
| **Full table** | **49,231** | **15,293** |

What each item needs beyond the rules [measured]:

- **`VV`:** only the zone id. All 110 sampled rows equal the id.
- **`X`, `x`, `Z`:** only the offset from the rules plus formatting rules.
  They drop old seconds (New York 1850: `-0456` while `O` gives
  `GMT-4:56:02`); zero prints `Z`/`+00`/`+0000` as measured on `Etc/UTC`.
- **`O`:** offset plus locale GMT formatting (`GMT`, `GMT-5`, `GMT+5:45`,
  `GMT-4:56:02`). No zone-name table.
- **`z`, `zzzz`:** need the per-zone names table above, split by locale and
  DST state (plus offset fallback when no name exists). Locale.ROOT long names
  are mostly city plus `(+0)/(+1)` (e.g. `New York (+0)`), but aliases and
  accented city names still need a table; short ROOT names are mostly GMT
  offsets, with some exceptions such as `EST` and `UTC`.
- **`v`:** generic per-zone names, 69 strings in en-US and 42 in ROOT;
  Locale.ROOT values are mostly GMT offsets.
- **`ZoneId.getDisplayName`:** generic names, not DST-specific; SHORT matches
  `v` in both locales, FULL has 244 en-US and 445 ROOT strings.

### 5. Other calendars [measured]

`Dump.java calendars` lists the available chronologies: `Hijrah-umalqura`,
`ISO`, `Japanese`, `Minguo`, `ThaiBuddhist`.

- **Hijrah:** `HijrahDate` covers years 1300 to 1600 AH (301 years), start
  epoch day -31826, end epoch day 74809 for 1600-12-01. Every month has 29 or
  30 days. Encoding each month length takes 12 bits per year = 3,612 bits =
  **452 bytes raw, 378 deflated**. A bit per year for 354/355-day years alone
  is 38 bytes, but does not say which months have 30 days.
- **Japanese:** 5 eras: Meiji (supported from 1873-01-01), Taishō
  (1912-07-30), Shōwa (1926-12-25), Heisei (1989-01-08), Reiwa (2019-05-01).
  Needs era names (localized names for other locales are extra) and those
  start dates; month/day arithmetic is Gregorian.
- **Minguo:** year offset only: Minguo year 1 is ISO 1912 (ISO year 1 is
  Minguo -1910), so `year - 1911`; plus era/name text and ISO months/days.
- **ThaiBuddhist:** year offset only: ISO 1 is Buddhist 544, so `year + 543`;
  plus era/name text and ISO months/days.

## What it means for Qahwa

- **Budget:** zone rules + linked names + map + display names + Hijrah are
  about **123 KB raw / 45 KB deflated** with form (b), or **172 KB raw /
  38 KB deflated** with form (a), when the display-name table shares the zone
  id list (128 / 48 KB and 177 / 42 KB if the list is stored twice). Without
  the display-name table, zone data is 79 KB raw / 32 KB deflated (b) or
  127 KB raw / 26 KB deflated (a). [measured parts, arithmetic]
- **Choose form (b) if the module stores uncompressed data.** The 500 KB
  compiler limit counts wasm bytes uncompressed; yearly rules save 48 KB raw.
  If Qahwa stores the library compressed or can deflate at build time, form
  (a) is 6.4 KB smaller after deflate and simpler to decode. [measured sizes;
  guessed: uncompressed module bytes are what matters]
- **Keep exact semantics.** Store standard-offset transitions separately:
  189 of 1,110 changes do not coincide with a wall transition, and
  `getTransitions()` does not return them. [measured]
- **Do not use `Intl` as the source of truth.** It is fast (about 30-50 ms
  per zone for 250 years [measured]) and keeps seconds, but differs in 29
  zones, lacks standard offset/DST/rules, and varies with host ICU versions.
- **Calendars are cheap.** Hijrah is 452 bytes; Japanese is 5 dates and names;
  Minguo and ThaiBuddhist are two constants. [measured]
- **Display names add about half the rules' deflated size.** If Qahwa only
  needs some locales or patterns, measure/store only those; the table above is
  for Locale.US + Locale.ROOT and all measured patterns. [measured; guessed:
  other locales would add more]

## Still unknown

- Two standard-offset changes away and back within one hour would be missed by
  the hourly scan; none appeared in the 77,325-value cross-check. [guessed]
- Re-run the Node comparison when Node's ICU carries tzdata 2026f; some of the
  29 differing zones may then match. [guessed]
- Other hosts (browsers, small-ICU builds, other engines) and other Node
  versions were not measured. [unknown]
- Only Locale.US and Locale.ROOT names were measured; other locales, and
  pattern letters beyond `z`, `zzzz`, `VV`, `v`, `O`, `X`, `x`, `Z`, were not.
  [unknown]
- Localized Japanese era names for locales other than US/ROOT were not
  measured. [unknown]
- The size and speed of the decoder code itself, and wasm alignment or
  container overhead around these byte tables, were not measured. [unknown]

## Repeat the experiments

One-line commands and version notes are in `experiments/zones/README.md`.

```sh
mise x java@temurin-25 -- java experiments/zones/Dump.java zones > experiments/zones/data/zones.tsv
mise x java@temurin-25 -- java experiments/zones/Dump.java window > experiments/zones/data/window.tsv
mise x java@temurin-25 -- java experiments/zones/Dump.java names > experiments/zones/data/names.tsv
mise x java@temurin-25 -- java experiments/zones/Dump.java calendars > experiments/zones/data/calendars.tsv
python3 experiments/zones/pack.py zones experiments/zones/data/zones.tsv
python3 experiments/zones/check_window.py experiments/zones/data/zones.tsv experiments/zones/data/window.tsv
python3 experiments/zones/pack.py names experiments/zones/data/names.tsv
python3 experiments/zones/pack.py calendars experiments/zones/data/calendars.tsv
mise x node@22.24.0 -- node experiments/zones/intl_compare.mjs experiments/zones/data/zones.tsv experiments/zones/data/window.tsv
mise x node@24 -- node experiments/zones/intl_compare.mjs experiments/zones/data/zones.tsv experiments/zones/data/window.tsv
mise x node@26 -- node experiments/zones/intl_compare.mjs experiments/zones/data/zones.tsv experiments/zones/data/window.tsv
```

(Commands assume `experiments/zones/data` exists; `mkdir -p` it first. On the
shared machine run them behind the scratchpad `turn` wrapper. All runs are in
`experiments/zones/README.md`.)

## Round 2: dense form under 22 KB

Goal: fit everything (349 rule sets, standard-offset changes, last rules, 604
ids, zone map, Locale.US and Locale.ROOT display names, Hijrah, and Japanese
eras) in at most **22,000 bytes after packing** with Qahwa's shipped library
packer (`compiler/pack.rs`, `PLACES = 1 + 40`, `LONGEST = 11`, LZ77 with
two canonical codes and repeat-distance code). Measured by compiling
`compiler/pack.rs` and `compiler/src/packed.rs` into the helper binary
`experiments/zones/measure_lz` (no compiler code changed). Note: `compiler/pack.rs`
adds a 168-byte header to incompressible data (24-bit size + 315 × 4-bit code
lengths + 63-bit pad). [measured]

### Measured data size and estimated decoder size

The figures below use the original packer. A repeat on 2026-12-31 with
the [step 8 packer](f19-packing.md) verified the same data at 18,946 bytes
without the index and 19,437 bytes with it.

- **Whole blob (no skip index):** 91,590 bytes raw, **19,279 bytes packed**
  (vs **36,602** for the round-1 layout packed with the same packer, and
  **28,054** for the initial round-2 columnar draft).
- **Whole blob (with per-set byte-length skip index):** 92,154 bytes raw,
  **19,782 bytes packed** (+503 bytes).
- **Decoder estimate:** ~265 lines of Java × 5.4 packed bytes/line = **~1,431
  bytes**.
- **Total (data + decoder):** **~20,710 bytes** without skip index, or
  **~21,213 bytes** with skip index. Both are below 22,000 bytes.
- **Exactness:** `dense.py` unpacks the blob and verifies exact equality with
  `zones.tsv`, `names.tsv`, and `calendars.tsv`: all 604 zone ids, 349 rule
  sets, 18,029 wall transitions, 1,110 standard-offset transitions, 34
  non-empty last-rule lists, every display-name row, 301 Hijrah years, and
  5 Japanese eras plus bounds metadata.

### What each idea gave [measured]

All packed sizes below are from `measure_lz` (`compiler/pack.rs`). Standalone
part sizes each include the ~168-byte packer header; the whole blob pays that
header once.

| Idea | Before | After | Notes |
|---|---:|---:|---|
| Baseline (round 1 layout, `measure_lz`) | — | 36,602 | rules+ids+map 23,280; names 14,492; combined 36,602 |
| Initial round-2 columnar draft (`dense.py` v0) | 36,602 | 28,054 | merged wall+std columns, US groups, ROOT masks |
| 1. Merge std changes inline (`ch` bit + `later_std` index) | 15,719 (rules+std+last cols) | 11,220 (rules+std+last) | 921 coinciding + 189 std-only; only 106 distinct later std offsets (234 B raw) |
| 2. Wall-before local time + `day_nth`, no `tod_table`, no `frame` | 10,929 (UTC-first) / 13,364 (fixed day) | 9,104 (sim) / 9,397 (first) | pure wall-before beats UTC-first by 1,600+ B and beats `zlib -9` (11,749) |
| 2b. Row-oriented `(dy, b0, dn, h)` vs separate byte columns | 12,727 (cols sum) | 9,397 (events) | one LZ77 copy replaces 7 column copies; `dy >= 0` always |
| 3. Shared yearly rules + `REP(k=1,2)` opcodes | 10,929 (`plain_d`, UTC) | 11,159 (min=2) / 10,896 (min=10) | short repeats break LZ77 matches across zones; global rule-pattern table (1,808 pats) lost badly (16,150) |
| 3b. Shared rule table + Re-Pair phrases + Huffman | 10,929 | ~16,366 est. | 5,500 refs still 6,720 B after Re-Pair; did not beat LZ77 on rows |
| 4. History prefix/suffix sharing | — | subsumed by LZ77 | pure-DST prefixes share 3,034/17,108 events and suffixes 3,862/17,108; row-oriented LZ77 finds 1,140 copies (avg len 13.0) |
| 5. Per-column canonical Huffman (without LZ77) | 10,929 | 22,514 est. | loses to LZ77 because repeated multi-year rules are not collapsed |
| 6. Display names derivation (US + ROOT + city) | 7,237 (v0) / 14,492 (r1) | 3,806 (alone) | city: 202 → 6 exc; ROOT short: 1,216 → 363; ROOT zzzz: 470 → 241; US: 4,966 → 3,284 |
| 7a. Region-grouped zone ids (sorted) | 3,223 (newline) / 3,364 (front) | 3,072 (alone) | prefix before first `/` factored out once per region |
| 7b. Canonical first-appearance map (no `order` table) | 873 (varint map) | 484 (alone) | 604-bit bitmap + 255 varints; beat `direct` (19,394) and `perm` (19,481) |
| 8. Hijrah 12-bit table | 452 raw / 378 deflate | 474 (alone) | XOR `0xAAA` gave 473; dictionary+u8 lost (710) |
| **Whole blob (all 15 parts packed together)** | **36,602** | **19,279** | **-17,323 bytes (-47.3%) vs round 1** |

Final part breakdown (`dense.py`, mode `first`, no skip index):

| Part | Raw | Packed alone |
|---|---:|---:|
| `ids` (region-grouped) | 5,427 | 3,072 |
| `map` (first-appearance bit + refs) | 471 | 484 |
| `offsets` (106 later std offsets) | 234 | 352 |
| `base+fixed` (349 base offsets + bitmaps) | 985 | 935 |
| `events` (18,218 merged wall-before rows) | 75,383 | 9,397 |
| `last` (34 non-empty lists + 349 indices) | 1,272 | 533 |
| `city` (604-bit canon + 42 mismatches + 6 exc) | 628 | 627 |
| `root_short` (604-bit dst + 50 exc) | 668 | 363 |
| `root_zzzz` (70 mask overrides + 10 exc) | 343 | 241 |
| `us_pool` (338 stem strings, front-coded) | 3,004 | 1,567 |
| `us_groups` (190 derived US groups) | 1,565 | 834 |
| `us_map` (349 rs indices + 31 zone overrides) | 515 | 512 |
| `us_fv` (604-bit city flag + 12 FULL + 28 v exc) | 439 | 371 |
| `hijrah` (301 × 12 bits) | 452 | 474 |
| `eras` (5 Japanese eras + bounds metadata) | 172 | 217 |
| **Whole blob (packed once)** | **91,590** | **19,279** |
| **Whole blob + `starts` (16 parts)** | **92,154** | **19,782** |

*(Notes on ideas that lost: `day_nth` (9,104) beat `day_last_wd` (11,840) and
fixed day (13,364); pure wall-before (9,101) beat pure std (9,213), pure UTC
(12,055), and frequency-chosen per-event frame (9,608); `direct` similarity
ordering (19,394) and explicit `perm` table (19,481) both lost to
first-appearance order (19,279) once `map` and `events` were packed together.)*

### Exact specification of the best form (`dense.py`, mode `first`)

Primitives:
- `uvar`: unsigned LEB128 (7 bits/byte, LSB first, MSB = continuation).
- `svar`: zigzag then `uvar`: `n >= 0 ? 2n : -2n - 1`.
- `offset`: `v = uvar`; `raw = v & 1`; `n = unzigzag(v >> 1)`; value is
  `raw ? n : n * 900` seconds.
- `str`: `uvar(byte_len)` followed by UTF-8 bytes.
- `front_pool`: `uvar(count)`, then for each string `uvar(common_prefix_len)`
  and `str(suffix)` relative to the previous string (starts empty).
- `bitmap(n)`: `ceil(n / 8)` bytes, LSB-first (`bit i = byte[i/8] & (1 << (i%8))`).
- `day_of(year, month, code)`:
  - `1..31`: fixed day of month.
  - `33..39`: last ISO weekday `wd = code - 32` (`1=Mon..7=Sun`) of `(year, month)`.
  - `40..67`: `nth = (code - 40) / 7 + 1` (`1..4`), `wd = (code - 40) % 7 + 1`
    of `(year, month)`.
- `fmt_gmt(sec)`: `"GMT"` if `sec == 0`, else `"GMT" + ('+'|'-') + HH + ':' + MM`
  (two-digit zero-padded hours and minutes; all sampled values have `sec % 60 == 0`).

Outer container (no part names stored; outer blob is packed with `compiler/pack.rs`):
- `uvar(nparts)`: `15` without `starts`, `16` with `starts`.
- For each part in fixed order below: `uvar(byte_len)` followed by `byte_len` raw bytes.

Parts in order:

1. **`ids`** (604 zone ids, grouped by prefix before first `/`, sorted):
   - `uvar(nreg)`
   - Repeat `nreg` times (ascending region key; `""` for single-segment ids):
     - `str(region)`
     - `uvar(body_len)`, then UTF-8 `rest + "\n"` entries.
   - Reconstruct `region.isEmpty() ? rest : region + "/" + rest`, then sort
     lexicographically (`zones[0..603]`).

2. **`map`** (zone index → canonical rule-set id `0..348`):
   - `bitmap(604)` (`is_link`).
   - Walk `i = 0..603` with `next_rs = 0`:
     - If `is_link[i] == 0`: `zr[i] = next_rs++`.
     - If `is_link[i] == 1`: `zr[i] = uvar()` (refers to an already-assigned id).
   - Yields `nr = 349` rule sets in first-appearance order.

3. **`offsets`** (`later_std`, 106 offsets that appear after a std change):
   - `uvar(count)` (106), then `count` × `offset`.

4. **`base`** (349 sets, canonical order):
   - `bitmap(nr)` (`in_table`).
   - For `k = 0..nr-1`: `base_std[k] = in_table[k] ? later_std[uvar()] : offset()`.
     Every set starts with `base_wall[k] = base_std[k]` (saving = 0; measured
     on all 349 sets).
   - Trailing `bitmap(nr)` (`is_fixed`).

5. **`events`** (merged wall + std transitions in chronological order, wall-before time):
   - For `k = 0..nr-1`:
     - `pw = ps = base_std[k]`, `y = 1800`.
     - `uvar(nev)`.
     - Repeat `nev` times:
       - `y += uvar()` (always non-negative in wall-before time).
       - `b0 = byte`: `m = b0 & 15` (`1..12`), `ch = b0 & 16` (std changed),
         `sv36 = b0 & 32` (saving is 3600), `sv_other = b0 & 64`,
         `rem_flag = b0 & 128`.
       - `dn = byte` (`day_of` code).
       - `h = byte` (hour `0..23`).
       - `rem_s = rem_flag ? uvar() : 0`.
       - `sv = sv_other ? svar() : (sv36 ? 3600 : 0)`.
       - `sao = ch ? later_std[uvar()] : ps`.
       - `local_sec = epochDay(y, m, day_of(y, m, dn)) * 86400 + h * 3600 + rem_s`.
       - `t = local_sec - pw`; `w = sao + sv`.
       - Emit wall transition `(t, pw, w, ps, sao)` if `w != pw`.
       - Emit std transition `(t, ps, sao)` if `sao != ps`.
       - `pw = w; ps = sao`.

6. *(optional)* **`starts`** (only in the 16-part variant):
   - `nr` × `uvar(byte_length_of_set_k_in_events)`. Allows skipping straight to
     rule set `k` by summing `k` varints.

7. **`last`** (last-rule lists, canonical order, same as round-1 `encode_last`):
   - `uvar(nlists)` (34).
   - Each list: `uvar(len)` then `len` records: `uvar(month)`, `svar(dom)`,
     `uvar(dow)`, `uvar(seconds_of_day)`, `uvar(eod 0|1)`, `uvar(tdef 0|1|2)`,
     `svar(std)`, `svar(before - std)`, `svar(after - before)`.
   - Then `nr` × `uvar(list_idx + 1)` (`0` = empty list).

   Helper for parts 8–14: `s_final[i]` is the max `std` offset appearing in
   `zones[i]`'s last rules, or its last historical `std` offset if `last` is empty.

8. **`city`** (`ZoneId.getDisplayName(FULL, ROOT)`):
   - Default city `default_city(z, sf)`:
     - `pretty = last_segment.replace('_', ' ')`.
     - `America/Indiana/*` (except `Indianapolis`): `pretty + ", Indiana"`.
     - `America/Kentucky/*`: `pretty + ", Kentucky"`.
     - `America/North_Dakota/*`: `pretty + ", North Dakota"`.
     - `Etc/GMT*`, `SystemV/*`, `CST6CDT`, `EST5EDT`, `MST7MDT`, `PST8PDT`,
       `GMT`, `GMT0`, `Greenwich`, `Etc/Greenwich`, `UCT`, `UTC`, `Universal`,
       `Zulu`, `Etc/UCT`, `Etc/UTC`, `Etc/Universal`, `Etc/Zulu`: `fmt_gmt(sf)`.
     - Otherwise: `pretty.replace("St ", "St. ")`.
   - `bitmap(604)` (`use_canon`).
   - `uvar(ncm)`, then `ncm` (42) pairs `(uvar(rs_id), str(city))`. For any rule
     set not listed, `canon_city[rs]` is `default_city` of its first zone id.
   - `uvar(nexc)`, then `nexc` (6) delta-coded entries `(uvar(i - prev_i), str(city))`
     (`Curaçao`, `Lower Prince’s Quarter`, `St. Barthélemy`, `Dumont-d’Urville`,
     `Reykjavik`, `Réunion`).
   - Lookup: override if in `nexc`, else `canon_city[zr[i]]` if `use_canon[i]`,
     else `default_city(z, s_final[i])`.

9. **`root_short`** (ROOT `z` std/dst, `v`, and `ZoneId` SHORT):
   - `bitmap(604)` (`has_dst`).
   - Defaults for zone `i`: slot 0 (`z` std) = `[fmt_gmt(sf)]`, slot 1 (`z` dst)
     = `has_dst[i] ? [fmt_gmt(sf + 3600)] : []`, slot 2 (`v`) = `[fmt_gmt(sf)]`.
   - `uvar(nexc)` (50), then delta-coded `(uvar(i - prev_i), byte(slot),
     uvar(ntxt), ntxt × str)` entries overriding that slot.
   - `ZoneId.getDisplayName(SHORT, ROOT)` equals slot 2's single value.

10. **`root_zzzz`** (ROOT `zzzz` std/dst):
    - Bitmask over `[city, city+" (+0)", city+" (+1)", city+" (+2)", city+" (-1)",
      city+" (+0:30)", city+" (+1:30)"]` (bits `1, 2, 4, 8, 16, 32, 64`).
    - Default masks: `(m0, m1) = (2, has_dst[i] ? 4 : 0)`.
    - `uvar(novr)` (70), then delta-coded `(uvar(i - prev_i), byte(m0), byte(m1))`.
    - `uvar(nexc)` (10), then `(uvar(i), byte(dst 0|1), str(text))`.

11. **`us_pool`** (338 stem strings, `front_pool`):
    - Sentinels: `\x05` = `fmt_gmt(sf)`, `\x06` = `fmt_gmt(sf + 3600)`.
    - Leading prefix byte `\x01`..`\x04` stands for trailing suffix
      `" Standard Time"`, `" Daylight Time"`, `" Summer Time"`, `" Time"`.

12. **`us_groups`** (190 unique tuples of `(z_s, z_d, zzzz_s, zzzz_d)` in stem space):
    - `uvar(190)`. Per group:
      - `z_s`: `uvar(n)` + `n × uvar(stem_id)`.
      - `z_d`: `byte(flag)`: `0` = empty, `1` = `[\x06]`, `2` = `[z_s[0][:-2]+"DT"]`,
        `3` = `z_s`, `4` = `uvar(n)` + `n × uvar(stem_id)`.
      - `zzzz_s`: `uvar(n)` + `n × uvar(stem_id)`.
      - `zzzz_d`: `byte(flag)`: `0` = empty, `1` = `["\x02"+zzzz_s[0][1:]]`,
        `2` = `["\x03"+zzzz_s[0][1:]]`, `3` = `[\x06]`, `4` = `zzzz_s`,
        `5` = `uvar(n)` + `n × uvar(stem_id)`.

13. **`us_map`** (zone → US group index):
    - `349 × uvar(group_id)` (one per rule set).
    - `uvar(31)` + delta-coded `(uvar(i - prev_i), uvar(group_id))` zone overrides.

14. **`us_fv`** (Locale.US `v`, `ZoneId` SHORT, and `ZoneId` FULL):
    - `bitmap(604)` (`full_is_city`): `0` = replace `" Standard/Daylight/Summer Time"`
      with `" Time"` in expanded `zzzz_s[0]` (else `zzzz_s[0]`), `1` = `city[i] + " Time"`.
    - `uvar(12)` + `(uvar(i), str(full))` FULL overrides.
    - `uvar(28)` + `(uvar(i), str(v))` `v` overrides. Default `v` is `z_s[0]`
      with trailing `"ST"` → `"T"`.
    - `ZoneId.getDisplayName(SHORT, US)` equals `v`.

15. **`hijrah`** (452 bytes): 301 years × 12 bits (`0` = 29 days, `1` = 30 days), MSB first.

16. **`eras`** (172 bytes): `uvar(5)` Japanese eras (`svar(value)`, 4 × `str(names)`,
    `uvar(y), uvar(m), uvar(d)`), then `JAPANESE_FIRST_SUPPORTED` `(y, m, d)`,
    then `svar(HIJRAH_START_EPOCH_DAY)` and `svar(HIJRAH_END_EPOCH_DAY)`.

### Decoder size and work per zone

- **Decoder size estimate:** ~265 lines of Java (`Bits`/varint/offset/front
  ~38, `ids`+`map` ~22, `offsets`+`base`+`events`+`dayOf` ~65, `last` ~22,
  `city`+`root_short`+`root_zzzz` ~45, US names ~55, calendars ~18). At 5.4
  packed bytes/line = **~1,431 packed bytes**.
- **Unpacking one zone:** `compiler/pack.rs` unpacks the single outer blob
  (91.6 KB) once when opened. After that:
  - Lookup in `ids` (604 sorted entries, binary search ~10 comparisons) and
    `map` (walk ≤ 604 bits + ≤ 255 varints).
  - *Without `starts`:* scan event counts/records for rule sets `0..rs-1`
    (median ~9,000, max 18,218 records; `America/New_York` is `rs = 110`,
    177 events), then decode that set's events (min 0, median 50, max 311).
  - *With `starts` (+503 bytes):* sum `rs` varints and decode only that set's
    0..311 events (median 50; 207 bytes median, 1,248 bytes max).
- **Unpacking all zones:** one linear pass over 91.6 KB (18,218 events, 34
  last-rule lists, 604 zones' names, 301 Hijrah years, 5 Japanese eras).

### Two JDK 25 questions for implementation [measured]

Experiments: `experiments/zones/ProbeOrder.java` and `ProbeOrder2.java`.

- **(a) Order of `getAvailableZoneIds()` and `ZoneId.SHORT_IDS`:**
  - `ZoneId.getAvailableZoneIds()` returns a `java.util.HashSet` of 604 entries.
    Inserting the sorted ids into a new `HashSet` matches the JDK's iteration
    order exactly for initial capacities 16, 32, 64, 128, 256, 512, and 1024
    (reverse-sorted does not). The order follows directly from
    `String.hashCode()` spread with `h ^ (h >>> 16)` in a `HashSet` loaded in
    sorted order.
  - `ZoneId.SHORT_IDS` is a `java.util.ImmutableCollections$MapN` of 28 entries
    whose iteration order varied between fresh JDK processes. Compare the
    mappings without relying on any particular order.
- **(b) Default locale dependency:**
  - With `Locale.setDefault(Locale.FRANCE)`, unlocalized
    `DateTimeFormatter.ofPattern("zzzz")` prints `"heure normale de l’Est
    nord-américain"`, while `.withLocale(Locale.ROOT)` still prints
    `"New York (+0)"` and `getDisplayName(FULL, Locale.ROOT)` still prints
    `"New York"`. With `Locale.setDefault(Locale.US)`, it prints
    `"Eastern Standard Time"`. Qahwa's US/ROOT-only tables match both explicit
    `Locale.US`/`Locale.ROOT` and a default locale of US/ROOT.

### Note on `compiler/pack.rs`

Packing the standalone 735-byte `starts` stream in the initial draft panicked
at `compiler/pack.rs:139` (`the packed library differs`). The cause is unknown. The
full blob (and every other standalone part) packs and round-trips cleanly.

### Repeat round 2

Generate the zone, name and calendar dumps as in [the experiment instructions](../../experiments/zones/README.md).
The Rust packer checks the compressed bytes by unpacking them. The Python
decoder checks the original data and every optional index entry.

```sh
tools/cargo build --release --manifest-path experiments/zones/measure_lz/Cargo.toml
python3 experiments/zones/dense.py experiments/zones/data
mise x java@temurin-25 -- java experiments/zones/ProbeOrder.java
mise x java@temurin-25 -- java experiments/zones/ProbeOrder2.java
```
