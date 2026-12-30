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
| **Form (c) total** | **16,162** | **7,737** |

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
