#!/usr/bin/env node
// Compare Node's Intl time zone data with the JDK 25 dump.
// Usage: node intl_compare.mjs data/zones.tsv data/window.tsv [stepDays=2]
// Uses only public JavaScript Intl APIs and the files dumped by Dump.java.

import fs from "node:fs";

const zonesPath = process.argv[2] || "data/zones.tsv";
const windowPath = process.argv[3] || "data/window.tsv";
const STEP_DAYS = Number(process.argv[4] || 2);
const STEP = STEP_DAYS * 86400;

const START = Date.UTC(1850, 0, 1) / 1000; // -3786825600
const END = Date.UTC(2100, 0, 1) / 1000;   //  4102444800

// ---------------------------------------------------------------- JDK dump
const zones = [];
const zoneToRule = new Map();
const rules = new Map();
for (const line of fs.readFileSync(zonesPath, "utf8").split("\n")) {
  if (!line) continue;
  const p = line.split("\t");
  if (p[0] === "ZONE") zones.push(p[1]);
  else if (p[0] === "RULESET") {
    const ri = Number(p[1]);
    rules.set(ri, { zones: p[3].split(","), base: [0, 0], trans: [] });
    for (const z of p[3].split(",")) zoneToRule.set(z, ri);
  }
}
for (const line of fs.readFileSync(windowPath, "utf8").split("\n")) {
  if (!line) continue;
  const p = line.split("\t");
  if (p[0] === "WINDOW_BASE") {
    const r = rules.get(Number(p[1]));
    r.base = [Number(p[2]), Number(p[3])];
  } else if (p[0] === "WINDOW_TRANS") {
    const r = rules.get(Number(p[1]));
    r.trans.push([Number(p[2]), Number(p[3]), Number(p[4]), Number(p[5]), Number(p[6])]);
  }
}

// --------------------------------------------------------- Intl utilities
function makeFormatter(timeZone) {
  return new Intl.DateTimeFormat("en-US", {
    timeZone,
    timeZoneName: "longOffset",
    year: "numeric", month: "2-digit", day: "2-digit",
    hour: "2-digit", minute: "2-digit", second: "2-digit",
    hourCycle: "h23",
  });
}

function makeOffsetFn(fmt) {
  return function offsetAt(sec) {
    const s = fmt.format(new Date(sec * 1000));
    const i = s.lastIndexOf("GMT");
    if (i < 0) throw new Error("no GMT in " + s);
    const tail = s.slice(i + 3);
    if (tail.length === 0) return 0;
    const sign = tail.charCodeAt(0) === 45 ? -1 : 1;
    const hh = (tail.charCodeAt(1) - 48) * 10 + (tail.charCodeAt(2) - 48);
    const mm = (tail.charCodeAt(4) - 48) * 10 + (tail.charCodeAt(5) - 48);
    let ss = 0;
    if (tail.length >= 9) {
      ss = (tail.charCodeAt(7) - 48) * 10 + (tail.charCodeAt(8) - 48);
    }
    return sign * (hh * 3600 + mm * 60 + ss);
  };
}

function findBetween(offsetAt, lo, hi, loOff, hiOff, out) {
  if (loOff === hiOff) return;
  let l = lo, h = hi;
  while (l + 1 < h) {
    const mid = Math.floor((l + h) / 2);
    if (offsetAt(mid) === loOff) l = mid;
    else h = mid;
  }
  const after = offsetAt(h);
  out.push([h, loOff, after]);
  if (after !== hiOff) findBetween(offsetAt, h, hi, after, hiOff, out);
}

function findTransitions(offsetAt) {
  const out = [];
  let prevT = START;
  let prevOff = offsetAt(START);
  const baseOff = prevOff;
  for (let t = START + STEP; ; t += STEP) {
    if (t > END) t = END;
    const curOff = offsetAt(t);
    if (curOff !== prevOff) {
      findBetween(offsetAt, prevT, t, prevOff, curOff, out);
    }
    prevT = t;
    prevOff = curOff;
    if (t === END) break;
  }
  return { baseOff, trans: out };
}

function timeZoneName(timeZone, dateMs, style) {
  const f = new Intl.DateTimeFormat("en-US", {
    timeZone, timeZoneName: style, year: "numeric", month: "2-digit", day: "2-digit",
  });
  const part = f.formatToParts(new Date(dateMs)).find((p) => p.type === "timeZoneName");
  return part ? part.value : "";
}

// --------------------------------------------------------------- inventory
const supported = Intl.supportedValuesOf("timeZone");
const supportedSet = new Set(supported);
const notInSupported = zones.filter((z) => !supportedSet.has(z));
const extraInSupported = supported.filter((z) => !zoneToRule.has(z));

console.log(`node=${process.version} icu=${process.versions.icu ?? "?"} ` +
            `unicode=${process.versions.unicode ?? "?"} tz=${process.versions.tz ?? "?"}`);
console.log(`jdk_zones=${zones.length} intl_supported=${supported.length}`);
console.log(`jdk_not_in_supported=${notInSupported.length}`);
console.log(`  ids=${notInSupported.join(",")}`);
console.log(`supported_not_in_jdk=${extraInSupported.length} ` +
            `ids=${extraInSupported.join(",")}`);

// ----------------------------------------------------------- compare all
const missing = [];
const mismatches = [];
let compared = 0;
let equalZones = 0;
let baseMismatch = 0;
let jdkTransTotal = 0, intlTransTotal = 0;
let missingTrans = 0, extraTrans = 0, changedOffTrans = 0;
let bothSecondZones = 0, jdkSecondZones = 0, secondMismatch = 0;
let jdkSecondTrans = 0, intlSecondTrans = 0;
let baseSecondCount = 0, baseSecondMismatch = 0;
const diffZoneLines = [];
const times = [];
const oneZoneTimes = new Map();

// Keep a small set of examples.
const examples = ["America/New_York", "Africa/Monrovia", "Asia/Kolkata", "Europe/Paris"];
const exampleRows = new Map();

function summarizeTransitions(list) {
  // list of [t, before, after]
  const m = new Map();
  for (const x of list) m.set(x[0], x);
  return m;
}

for (const id of zones) {
  let fmt;
  try {
    fmt = makeFormatter(id);
    fmt.format(new Date(START * 1000));
  } catch (e) {
    missing.push([id, e.name]);
    continue;
  }
  compared++;
  const offsetAt = makeOffsetFn(fmt);
  const t0 = performance.now();
  const got = findTransitions(offsetAt);
  const ms = performance.now() - t0;
  times.push(ms);
  if (examples.includes(id)) oneZoneTimes.set(id, ms);

  const ri = zoneToRule.get(id);
  const r = rules.get(ri);
  const wantBase = r.base[0];
  const wantTrans = r.trans
    .filter((x) => x[0] > START && x[0] < END)
    .map((x) => [x[0], x[1], x[2]]);

  jdkTransTotal += wantTrans.length;
  intlTransTotal += got.trans.length;

  if (got.baseOff !== wantBase) {
    baseMismatch++;
    if (mismatches.length < 12) mismatches.push([id, "base", wantBase, got.baseOff]);
  }

  const wantMap = summarizeTransitions(wantTrans);
  const gotMap = summarizeTransitions(got.trans);
  let zoneDiff = got.baseOff !== wantBase || wantTrans.length !== got.trans.length;
  let zMissing = 0, zExtra = 0, zChanged = 0;
  for (const [t, w] of wantMap) {
    const g = gotMap.get(t);
    if (!g) { zMissing++; }
    else if (g[1] !== w[1] || g[2] !== w[2]) { zChanged++; }
  }
  for (const [t] of gotMap) {
    if (!wantMap.has(t)) zExtra++;
  }
  missingTrans += zMissing;
  extraTrans += zExtra;
  changedOffTrans += zChanged;
  if (["America/Sao_Paulo", "America/Havana", "SystemV/EST5EDT"].includes(id)) {
    const m = [...wantMap.keys()].filter((t) => !gotMap.has(t))
      .map((t) => new Date(t * 1000).toISOString());
    const e = [...gotMap.keys()].filter((t) => !wantMap.has(t))
      .map((t) => new Date(t * 1000).toISOString());
    console.log(`detail ${id} missing=${JSON.stringify(m)} extra=${JSON.stringify(e)}`);
  }
  if (zMissing || zExtra || zChanged) zoneDiff = true;
  if (!zoneDiff) equalZones++;
  else {
    diffZoneLines.push(`${id} jdk=${wantTrans.length} intl=${got.trans.length} ` +
      `missing=${zMissing} extra=${zExtra} changed=${zChanged}`);
    if (mismatches.length < 12) {
      mismatches.push([id, "trans", wantTrans.length, got.trans.length, zMissing, zExtra, zChanged]);
    }
  }

  // Non-minute (old local mean time) offsets.
  const wantHasSeconds = (wantBase % 60 !== 0) ||
    wantTrans.some((x) => x[1] % 60 !== 0 || x[2] % 60 !== 0);
  const gotHasSeconds = (got.baseOff % 60 !== 0) ||
    got.trans.some((x) => x[1] % 60 !== 0 || x[2] % 60 !== 0);
  if (wantHasSeconds) {
    jdkSecondZones++;
    if (got.baseOff === wantBase && zMissing === 0 && zExtra === 0 && zChanged === 0) {
      bothSecondZones++;
    } else {
      secondMismatch++;
    }
  }
  if (wantBase % 60 !== 0) {
    jdkSecondTrans++;
    baseSecondCount++;
    if (got.baseOff !== wantBase) baseSecondMismatch++;
  }
  if (got.baseOff % 60 !== 0) intlSecondTrans++;

  if (examples.includes(id)) {
    exampleRows.set(id, {
      jdkBase: wantBase, intlBase: got.baseOff,
      jdkTrans: wantTrans.length, intlTrans: got.trans.length,
      zMissing, zExtra, zChanged,
    });
  }
}

missing.sort((a, b) => a[0].localeCompare(b[0]));
times.sort((a, b) => a - b);
const median = times[Math.floor(times.length / 2)];
const totalDiff = missingTrans + extraTrans + changedOffTrans;

console.log(`\naccepted=${compared} rejected=${missing.length}`);
if (missing.length) console.log("rejected_ids=" + missing.map((x) => `${x[0]}(${x[1]})`).join(","));
console.log(`zones_equal=${equalZones} zones_differ=${compared - equalZones}`);
console.log(`base_offset_mismatches=${baseMismatch}`);
console.log(`jdk_transitions=${jdkTransTotal} intl_transitions=${intlTransTotal}`);
console.log(`transitions_missing_in_intl=${missingTrans} extra_in_intl=${extraTrans} ` +
            `offset_diff_at_same_instant=${changedOffTrans} total_diff=${totalDiff}`);
console.log("first_mismatch_examples=" + JSON.stringify(mismatches.slice(0, 12)));
console.log(`zones_with_non_minute_offset=${jdkSecondZones} ` +
            `zones_where_seconds_fully_match=${bothSecondZones} ` +
            `zones_with_second_difference=${secondMismatch}`);
console.log(`base_1850_with_seconds: jdk=${jdkSecondTrans} intl=${intlSecondTrans} ` +
            `exact_matches=${baseSecondCount - baseSecondMismatch} mismatches=${baseSecondMismatch}`);
console.log("diff_zones=" + diffZoneLines.length);
for (const line of diffZoneLines) console.log("  " + line);
for (const [id, row] of exampleRows) {
  console.log(`example ${id}: ${JSON.stringify(row)}`);
}
console.log(`find_transitions_ms_${STEP_DAYS}d_step: median=${median.toFixed(2)} ` +
            `min=${times[0].toFixed(2)} max=${times[times.length - 1].toFixed(2)}`);
for (const [id, ms] of oneZoneTimes) {
  console.log(`  ${id}: ${ms.toFixed(2)} ms`);
}

// ---------------------------------------------- names / standard vs daylight
const jan = Date.UTC(2024, 0, 15, 12);
const jul = Date.UTC(2024, 6, 15, 12);
let seasonal = 0, seasonalWithDaylightWord = 0, seasonalWithoutDaylightWord = 0;
let seasonalIndistinguishableByWord = [];
const nameFormatterCache = new Map();
function longName(zone, ms) {
  let f = nameFormatterCache.get(zone);
  if (!f) {
    f = new Intl.DateTimeFormat("en-US", {
      timeZone: zone, timeZoneName: "long", year: "numeric", month: "2-digit", day: "2-digit",
    });
    nameFormatterCache.set(zone, f);
  }
  const p = f.formatToParts(new Date(ms)).find((x) => x.type === "timeZoneName");
  return p ? p.value : "";
}
for (const id of zones) {
  let fmt;
  try { fmt = makeFormatter(id); } catch { continue; }
  const off = makeOffsetFn(fmt);
  const a = off(jan / 1000), b = off(jul / 1000);
  if (a !== b) {
    seasonal++;
    const na = longName(id, jan), nb = longName(id, jul);
    const words = na + " " + nb;
    if (/Daylight|Summer/.test(words)) seasonalWithDaylightWord++;
    else {
      seasonalWithoutDaylightWord++;
      if (seasonalIndistinguishableByWord.length < 8) {
        seasonalIndistinguishableByWord.push(`${id} [${a}/${b}: ${na} | ${nb}]`);
      }
    }
  }
}
console.log(`\n2024 jan/jul wall offset differs in ${seasonal} zones; ` +
            `long name says Daylight/Summer in ${seasonalWithDaylightWord}, ` +
            `not in ${seasonalWithoutDaylightWord}`);
console.log("seasonal_zones_without_daylight_word_examples=" +
            JSON.stringify(seasonalIndistinguishableByWord));
console.log("standard_offset_or_dst_api=none (Intl exposes wall offset and names only)");
