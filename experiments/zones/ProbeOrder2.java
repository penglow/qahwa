import java.time.ZoneId;
import java.util.*;

public class ProbeOrder2 {
    public static void main(String[] args) {
        List<String> actual = new ArrayList<>(ZoneId.getAvailableZoneIds());
        List<String> sorted = new ArrayList<>(actual);
        Collections.sort(sorted);

        HashSet<String> fromSorted = new HashSet<>();
        for (String s : sorted) fromSorted.add(s);
        System.out.println("HashSet add sorted equals available order="
                + new ArrayList<>(fromSorted).equals(actual));

        HashSet<String> fromSortedCap = new HashSet<>(1024);
        for (String s : sorted) fromSortedCap.add(s);
        System.out.println("HashSet(1024) add sorted equals="
                + new ArrayList<>(fromSortedCap).equals(actual));

        LinkedHashSet<String> linked = new LinkedHashSet<>(sorted);
        HashSet<String> fromLinked = new HashSet<>(linked);
        System.out.println("HashSet from LinkedHashSet(sorted) equals="
                + new ArrayList<>(fromLinked).equals(actual));

        // SHORT_IDS order vs hash buckets
        List<String> keys = new ArrayList<>(ZoneId.SHORT_IDS.keySet());
        System.out.println("SHORT_IDS key order=" + keys);
        List<String> sortedKeys = new ArrayList<>(keys);
        sortedKeys.sort(Comparator.comparingInt(s -> {
            int h = s.hashCode();
            return h ^ (h >>> 16);
        }));
        System.out.println("SHORT_IDS keys sorted by spread hash=" + sortedKeys);

        // default locale already measured; confirm Locale.ROOT names stay ROOT
        Locale old = Locale.getDefault();
        Locale.setDefault(Locale.FRANCE);
        var zdt = java.time.Instant.parse("2024-01-15T12:00:00Z")
                .atZone(ZoneId.of("America/New_York"));
        System.out.println("FR default zzzz="
                + java.time.format.DateTimeFormatter.ofPattern("zzzz").format(zdt));
        System.out.println("FR with ROOT zzzz="
                + java.time.format.DateTimeFormatter.ofPattern("zzzz")
                .withLocale(Locale.ROOT).format(zdt));
        System.out.println("FR getDisplayName ROOT="
                + ZoneId.of("America/New_York").getDisplayName(
                java.time.format.TextStyle.FULL, Locale.ROOT));
        Locale.setDefault(Locale.US);
        System.out.println("US default zzzz="
                + java.time.format.DateTimeFormatter.ofPattern("zzzz").format(zdt));
        Locale.setDefault(old);
    }
}
