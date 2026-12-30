import java.time.*;
import java.time.chrono.*;
import java.time.format.*;
import java.time.temporal.ChronoField;
import java.time.temporal.ValueRange;
import java.time.zone.*;
import java.util.*;

/**
 * Dumps what JDK 25's public java.time API says about zones, display names
 * and non-ISO calendars. Output is plain tab-separated text.
 *
 * Usage: java Dump.java zones|names|calendars
 */
public class Dump {
    static final char SEP = '\t';

    public static void main(String[] args) {
        String mode = args.length == 0 ? "zones" : args[0];
        switch (mode) {
            case "zones" -> zones();
            case "window" -> window();
            case "names" -> names();
            case "calendars" -> calendars();
            default -> throw new IllegalArgumentException(mode);
        }
    }

    static String off(ZoneOffset o) {
        return Integer.toString(o.getTotalSeconds());
    }

    static long stdAt(ZoneRules r, long epochSecond) {
        return r.getStandardOffset(Instant.ofEpochSecond(epochSecond)).getTotalSeconds();
    }

    static long wallAt(ZoneRules r, long epochSecond) {
        return r.getOffset(Instant.ofEpochSecond(epochSecond)).getTotalSeconds();
    }

    /** Adds every second at which the standard offset changes in [lo, hi]. */
    static void findStdChanges(ZoneRules r, long lo, long hi,
                               List<long[]> out) {
        long a = stdAt(r, lo);
        long b = stdAt(r, hi);
        if (a == b) return;
        // Find first second in (lo, hi] whose standard offset differs from a.
        long l = lo, h = hi;
        while (l + 1 < h) {
            long m = l + (h - l) / 2;
            if (stdAt(r, m) == a) l = m; else h = m;
        }
        out.add(new long[] { h, a, stdAt(r, h) });
        findStdChanges(r, h, hi, out);
    }

    static void zones() {
        System.out.println("JAVA_VERSION" + SEP + System.getProperty("java.version"));
        System.out.println("JAVA_VENDOR" + SEP + System.getProperty("java.vendor"));
        System.out.println("TZDATA_VERSION" + SEP
                + ZoneRulesProvider.getVersions("America/New_York"));

        List<String> ids = new ArrayList<>(ZoneId.getAvailableZoneIds());
        Collections.sort(ids);
        System.out.println("ZONE_COUNT" + SEP + ids.size());
        for (String id : ids) System.out.println("ZONE" + SEP + id);

        // Group zones by equal ZoneRules.
        LinkedHashMap<ZoneRules, List<String>> groups = new LinkedHashMap<>();
        for (String id : ids) {
            ZoneRules r = ZoneId.of(id).getRules();
            List<String> g = null;
            for (Map.Entry<ZoneRules, List<String>> e : groups.entrySet()) {
                if (e.getKey().equals(r)) { g = e.getValue(); break; }
            }
            if (g == null) {
                g = new ArrayList<>();
                groups.put(r, g);
            }
            g.add(id);
        }
        System.out.println("RULESET_COUNT" + SEP + groups.size());

        long startEpoch = Instant.parse("0001-01-01T00:00:00Z").getEpochSecond();
        long scanStart = Instant.parse("1800-01-01T00:00:00Z").getEpochSecond();
        long scanEnd = Instant.parse("2200-01-01T00:00:00Z").getEpochSecond();
        Set<Integer> offsets = new TreeSet<>();
        Set<String> lastRuleLists = new LinkedHashSet<>();
        int ruleIndex = 0;
        int transitionCount = 0;
        int stdTransitionCount = 0;
        for (Map.Entry<ZoneRules, List<String>> e : groups.entrySet()) {
            ZoneRules r = e.getKey();
            System.out.println("RULESET" + SEP + ruleIndex + SEP + e.getValue().size()
                    + SEP + String.join(",", e.getValue()));
            long baseStd = stdAt(r, startEpoch);
            long baseWall = wallAt(r, startEpoch);
            offsets.add((int) baseStd); offsets.add((int) baseWall);
            System.out.println("RULESET_BASE" + SEP + ruleIndex
                    + SEP + baseStd + SEP + baseWall + SEP + r.isFixedOffset());
            List<ZoneOffsetTransition> ts = r.getTransitions();
            System.out.println("RULESET_TRANSITIONS" + SEP + ruleIndex + SEP + ts.size());
            for (ZoneOffsetTransition t : ts) {
                Instant in = t.getInstant();
                Instant before = in.minusSeconds(1);
                Instant after = in;
                ZoneOffset bo = r.getOffset(before);
                ZoneOffset ao = r.getOffset(after);
                ZoneOffset sbo = r.getStandardOffset(before);
                ZoneOffset sao = r.getStandardOffset(after);
                offsets.add(bo.getTotalSeconds()); offsets.add(ao.getTotalSeconds());
                offsets.add(sbo.getTotalSeconds()); offsets.add(sao.getTotalSeconds());
                System.out.println("TRANS" + SEP + ruleIndex + SEP + in.getEpochSecond()
                        + SEP + off(bo) + SEP + off(ao)
                        + SEP + off(sbo) + SEP + off(sao));
                transitionCount++;
            }
            // Standard offsets can change without a wall-offset transition, and
            // can even return to an old value inside one wall-transition gap.
            // Sample every hour through 1800..2200, then binary-search each
            // interval where the value differs to the exact second.
            List<long[]> changes = new ArrayList<>();
            final long scanStep = 3600;
            long prevT = scanStart;
            long prevVal = stdAt(r, scanStart);
            for (long t = scanStart + scanStep; t <= scanEnd; t += scanStep) {
                long curVal = stdAt(r, t);
                if (curVal != prevVal) {
                    findStdChanges(r, prevT, t, changes);
                    prevVal = curVal;
                }
                prevT = t;
            }
            // De-duplicate and sort, in case a change was found twice at an edge.
            changes.sort(Comparator.comparingLong(x -> x[0]));
            long lastAt = Long.MIN_VALUE;
            for (long[] c : changes) {
                if (c[0] == lastAt) continue;
                lastAt = c[0];
                offsets.add((int) c[1]); offsets.add((int) c[2]);
                System.out.println("STDTRANS" + SEP + ruleIndex + SEP + c[0]
                        + SEP + c[1] + SEP + c[2]);
                stdTransitionCount++;
            }
            List<ZoneOffsetTransitionRule> trs = r.getTransitionRules();
            System.out.println("RULESET_LASTRULES" + SEP + ruleIndex + SEP + trs.size());
            for (ZoneOffsetTransitionRule tr : trs) {
                offsets.add(tr.getStandardOffset().getTotalSeconds());
                offsets.add(tr.getOffsetBefore().getTotalSeconds());
                offsets.add(tr.getOffsetAfter().getTotalSeconds());
                System.out.println("LASTRULE" + SEP + ruleIndex
                        + SEP + tr.getMonth().getValue()
                        + SEP + tr.getDayOfMonthIndicator()
                        + SEP + tr.getDayOfWeek().getValue()
                        + SEP + tr.getLocalTime().toNanoOfDay()
                        + SEP + tr.isMidnightEndOfDay()
                        + SEP + tr.getTimeDefinition()
                        + SEP + off(tr.getStandardOffset())
                        + SEP + off(tr.getOffsetBefore())
                        + SEP + off(tr.getOffsetAfter()));
            }
            StringBuilder key = new StringBuilder();
            for (ZoneOffsetTransitionRule tr : trs) {
                key.append(tr.getMonth().getValue()).append(',')
                   .append(tr.getDayOfMonthIndicator()).append(',')
                   .append(tr.getDayOfWeek().getValue()).append(',')
                   .append(tr.getLocalTime().toNanoOfDay()).append(',')
                   .append(tr.isMidnightEndOfDay()).append(',')
                   .append(tr.getTimeDefinition()).append(',')
                   .append(off(tr.getStandardOffset())).append(',')
                   .append(off(tr.getOffsetBefore())).append(',')
                   .append(off(tr.getOffsetAfter())).append(';');
            }
            lastRuleLists.add(key.toString());
            ruleIndex++;
        }
        System.out.println("TRANSITION_COUNT" + SEP + transitionCount);
        System.out.println("STDTRANSITION_COUNT" + SEP + stdTransitionCount);
        System.out.println("DISTINCT_OFFSET_COUNT" + SEP + offsets.size());
        for (int o : offsets) System.out.println("OFFSET" + SEP + o);
        System.out.println("DISTINCT_LASTRULE_LIST_COUNT" + SEP + lastRuleLists.size());
        for (String s : lastRuleLists) System.out.println("LASTRULE_LIST" + SEP + s);
    }

    static void window() {
        long startEpoch = Instant.parse("1850-01-01T00:00:00Z").getEpochSecond();
        long endEpoch = Instant.parse("2100-01-01T00:00:00Z").getEpochSecond();
        Instant start = Instant.ofEpochSecond(startEpoch);
        Instant end = Instant.ofEpochSecond(endEpoch);
        System.out.println("WINDOW_START" + SEP + startEpoch);
        System.out.println("WINDOW_END" + SEP + endEpoch);
        List<String> ids = new ArrayList<>(ZoneId.getAvailableZoneIds());
        Collections.sort(ids);
        LinkedHashMap<ZoneRules, List<String>> groups = new LinkedHashMap<>();
        for (String id : ids) {
            ZoneRules r = ZoneId.of(id).getRules();
            List<String> g = null;
            for (Map.Entry<ZoneRules, List<String>> e : groups.entrySet()) {
                if (e.getKey().equals(r)) { g = e.getValue(); break; }
            }
            if (g == null) {
                g = new ArrayList<>();
                groups.put(r, g);
            }
            g.add(id);
        }
        int ri = 0;
        for (Map.Entry<ZoneRules, List<String>> e : groups.entrySet()) {
            ZoneRules r = e.getKey();
            System.out.println("WINDOW_RULESET" + SEP + ri + SEP + String.join(",", e.getValue()));
            System.out.println("WINDOW_BASE" + SEP + ri
                    + SEP + r.getOffset(start).getTotalSeconds()
                    + SEP + r.getStandardOffset(start).getTotalSeconds());
            Instant cur = start;
            while (true) {
                ZoneOffsetTransition tr = r.nextTransition(cur);
                if (tr == null) break;
                Instant in = tr.getInstant();
                if (!in.isBefore(end)) break;
                if (in.isAfter(start)) {
                    ZoneOffset sbo = r.getStandardOffset(in.minusSeconds(1));
                    ZoneOffset sao = r.getStandardOffset(in);
                    System.out.println("WINDOW_TRANS" + SEP + ri
                            + SEP + in.getEpochSecond()
                            + SEP + tr.getOffsetBefore().getTotalSeconds()
                            + SEP + tr.getOffsetAfter().getTotalSeconds()
                            + SEP + sbo.getTotalSeconds()
                            + SEP + sao.getTotalSeconds());
                }
                cur = in;
            }
            ri++;
        }
    }

    static void names() {
        Locale[] locales = { Locale.US, Locale.ROOT };
        TextStyle[] styles = { TextStyle.SHORT, TextStyle.FULL };
        String[] patterns = { "z", "zzzz", "VV", "v", "O", "X", "x", "Z" };
        List<String> ids = new ArrayList<>(ZoneId.getAvailableZoneIds());
        Collections.sort(ids);
        Locale.setDefault(Locale.ROOT);

        // Display names of every zone, sampled in every offset state the rules
        // can produce. NAME rows are distinct (api, locale, style, dst, text);
        // ZONENAME rows keep the zone id.
        Set<String> names = new LinkedHashSet<>();
        for (String id : ids) {
            ZoneId zone = ZoneId.of(id);
            ZoneRules r = zone.getRules();
            Set<String> perZone = new LinkedHashSet<>();
            List<Instant> instants = new ArrayList<>();
            instants.add(Instant.ofEpochSecond(-3786825600L)); // 1850-01-01T00:00:00Z
            instants.add(Instant.ofEpochSecond(4102444800L));  // 2100-01-01T00:00:00Z
            List<ZoneOffsetTransition> ts = r.getTransitions();
            if (ts.isEmpty()) {
                instants.add(Instant.EPOCH);
            } else {
                for (ZoneOffsetTransition t : ts) {
                    instants.add(t.getInstant().minusSeconds(1));
                    instants.add(t.getInstant());
                }
            }
            for (Instant in : instants) {
                ZonedDateTime zdt = in.atZone(zone);
                boolean dst = r.isDaylightSavings(in);
                for (Locale loc : locales) {
                    for (TextStyle style : styles) {
                        String s = zone.getDisplayName(style, loc);
                        names.add("ZoneId\t" + loc.toLanguageTag() + "\t" + style
                                + "\t-\t" + s);
                        perZone.add("ZoneId\t" + loc.toLanguageTag() + "\t" + style
                                + "\t-\t" + s);
                    }
                    for (String p : new String[] { "z", "zzzz", "v" }) {
                        String s = DateTimeFormatter.ofPattern(p, loc).format(zdt);
                        names.add(p + "\t" + loc.toLanguageTag() + "\t-\t" + dst + "\t" + s);
                        perZone.add(p + "\t" + loc.toLanguageTag() + "\t-\t" + dst + "\t" + s);
                    }
                }
            }
            for (String n : perZone) {
                System.out.println("ZONENAME" + SEP + id + SEP + n);
            }
        }
        System.out.println("DISPLAY_NAME_ROWS" + SEP + names.size());
        for (String n : names) System.out.println("NAME" + SEP + n);

        // Pattern outputs over sample zones and instants, per locale.
        String[] sampleZones = { "America/New_York", "Europe/Paris", "Asia/Kolkata",
                "Asia/Kathmandu", "Australia/Lord_Howe", "America/St_Johns", "Etc/UTC",
                "Pacific/Chatham", "Africa/Monrovia", "Europe/Dublin", "Asia/Tehran" };
        long[] sampleInstants = { -3786825600L, 0L, 1704067200L, 1719792000L, 1735689600L };
        for (Locale loc : locales) {
            for (String id : sampleZones) {
                ZoneId zone = ZoneId.of(id);
                for (long sec : sampleInstants) {
                    ZonedDateTime zdt = Instant.ofEpochSecond(sec).atZone(zone);
                    for (String p : patterns) {
                        String s;
                        try {
                            s = DateTimeFormatter.ofPattern(p, loc).format(zdt);
                        } catch (RuntimeException ex) {
                            s = "ERR:" + ex.getClass().getSimpleName();
                        }
                        System.out.println("PATTERN" + SEP + loc.toLanguageTag() + SEP + id
                                + SEP + sec + SEP + p + SEP + s);
                    }
                }
            }
        }
    }

    static void calendars() {
        Locale.setDefault(Locale.ROOT);
        // Hijrah (default chronology, umalqura).
        System.out.println("CHRONOLOGIES" + SEP + Chronology.getAvailableChronologies().stream()
                .map(Chronology::getId).sorted().toList());
        HijrahChronology hijrah = HijrahChronology.INSTANCE;
        ValueRange yr = hijrah.range(ChronoField.YEAR);
        System.out.println("HIJRAH_ID" + SEP + hijrah.getId());
        System.out.println("HIJRAH_YEAR_MIN" + SEP + yr.getMinimum());
        System.out.println("HIJRAH_YEAR_MAX" + SEP + yr.getMaximum());
        System.out.println("HIJRAH_START_EPOCH_DAY" + SEP
                + hijrah.date((int) yr.getMinimum(), 1, 1).toEpochDay());
        System.out.println("HIJRAH_END_EPOCH_DAY" + SEP
                + hijrah.date((int) yr.getMaximum(), 12, 1).toEpochDay());
        for (long y = yr.getMinimum(); y <= yr.getMaximum(); y++) {
            HijrahDate d = hijrah.date((int) y, 1, 1);
            StringBuilder sb = new StringBuilder();
            for (int m = 1; m <= 12; m++) {
                sb.append(d.with(ChronoField.MONTH_OF_YEAR, m).lengthOfMonth());
                if (m < 12) sb.append(',');
            }
            System.out.println("HIJRAH_MONTHS" + SEP + y + SEP + d.lengthOfYear() + SEP + sb);
        }

        // Japanese eras: names and the ISO date each supported era starts on.
        LocalDate firstSupported = null;
        for (LocalDate p = LocalDate.of(1870, 1, 1); p.isBefore(LocalDate.of(1880, 1, 1)); p = p.plusDays(1)) {
            try { JapaneseDate.from(p); firstSupported = p; break; }
            catch (DateTimeException ex) { }
        }
        System.out.println("JAPANESE_FIRST_SUPPORTED" + SEP + firstSupported);
        System.out.println("JAPANESE_ERAS" + SEP + JapaneseEra.values().length);
        for (JapaneseEra era : JapaneseEra.values()) {
            LocalDate start = null;
            // Find first ISO date whose Japanese era equals this era.
            LocalDate probe = LocalDate.of(1873, 1, 1);
            LocalDate end = LocalDate.of(2030, 1, 1);
            while (probe.isBefore(end)) {
                try {
                    if (JapaneseDate.from(probe).getEra().equals(era)) { start = probe; break; }
                } catch (DateTimeException ex) {
                    // Before the supported start.
                }
                probe = probe.plusDays(1);
            }
            System.out.println("JAPANESE_ERA" + SEP + era.getValue() + SEP
                    + era.getDisplayName(TextStyle.FULL, Locale.US) + SEP
                    + era.getDisplayName(TextStyle.SHORT, Locale.US) + SEP
                    + era.getDisplayName(TextStyle.FULL, Locale.ROOT) + SEP
                    + era.getDisplayName(TextStyle.SHORT, Locale.ROOT) + SEP
                    + (start == null ? "?" : start.toString()));
        }

        // Minguo and Thai Buddhist: year offsets shown through public API.
        LocalDate iso = LocalDate.of(1, 1, 1);
        System.out.println("MINGUO_EPOCH_ISO" + SEP
                + MinguoChronology.INSTANCE.date(1, 1, 1).toString());
        System.out.println("MINGUO_PROLEPTIC_YEAR_1" + SEP
                + MinguoChronology.INSTANCE.date(1, 1, 1).get(ChronoField.YEAR));
        System.out.println("MINGUO_ISO_1_YEAR" + SEP
                + MinguoDate.from(iso).get(ChronoField.YEAR));
        System.out.println("THAI_BUDDHIST_ISO_1_YEAR" + SEP
                + ThaiBuddhistDate.from(iso).get(ChronoField.YEAR));
        System.out.println("THAI_BUDDHIST_DATE_1" + SEP
                + ThaiBuddhistChronology.INSTANCE.date(1, 1, 1).toString());
        System.out.println("THAI_BUDDHIST_ISO_2024" + SEP
                + ThaiBuddhistDate.from(LocalDate.of(2024, 1, 1)).toString());
    }
}
