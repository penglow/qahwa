# Time zone, display name, and calendar data

Versions used: Temurin 25.0.5.1 (tzdata 2026f), Python 3.14.10, Node 22.24.0,
24.23.0 and 26.14.0 (ICU 78.3, tzdata 2026e). All experiments use only the
public `java.time` API, `Intl`, and files written by `Dump.java`.

On this shared machine run each command under the scratchpad `turn` wrapper.

```sh
mkdir -p experiments/zones/data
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

`pack.py` uses Python `zlib` raw deflate at level 9 (`wbits=-15`) as a
stand-in for a gzip-like packer. It unpacks every form and checks every
transition, offset, standard offset and last rule against the dump before
printing sizes.

`Dump.java` modes:

- `zones`: zone ids, distinct `ZoneRules`, transitions, standard-offset
  transitions (found by hourly public-API sampling plus binary search over
  1800 to 2200), last rules, and distinct offsets.
- `window`: every transition from 1850 to 2100 per distinct rule set,
  including transitions produced by the last rules, using `nextTransition`.
- `names`: `ZoneId.getDisplayName`, `z`, `zzzz`, and `v` in Locale.US and
  Locale.ROOT over every zone and offset state; plus sample rows for `VV`,
  `O`, `X`, `x`, `Z`.
- `calendars`: Hijrah month lengths 1300 to 1600 AH, Japanese era names and
  start dates, and Minguo/ThaiBuddhist year offsets.
