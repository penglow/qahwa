// Enums are Comparable by ordinal and work in sorted collections.
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

class ComparableAndSorting {
    enum Rank { LOW, MEDIUM, HIGH, TOP }
    enum Label { ZETA, ALPHA, MID, BETA }

    public static void main(String[] args) {
        System.out.println("compare LOW/MEDIUM " + Rank.LOW.compareTo(Rank.MEDIUM));
        System.out.println("compare HIGH/LOW " + Rank.HIGH.compareTo(Rank.LOW));
        System.out.println("compare TOP/TOP " + Rank.TOP.compareTo(Rank.TOP));
        List<Rank> ranks = new ArrayList<>(List.of(Rank.HIGH, Rank.LOW, Rank.TOP, Rank.MEDIUM));
        Collections.sort(ranks);
        System.out.println("natural " + ranks);
        Collections.sort(ranks, Comparator.reverseOrder());
        System.out.println("reversed " + ranks);
        Collections.sort(ranks, Comparator.naturalOrder());
        System.out.println("natural again " + ranks);
        System.out.println("min " + Collections.min(ranks) + " max " + Collections.max(ranks));
        Rank[] array = { Rank.MEDIUM, Rank.TOP, Rank.LOW, Rank.HIGH };
        Arrays.sort(array);
        System.out.println("array sorted " + Arrays.toString(array));
        System.out.println("binary search " + Arrays.binarySearch(array, Rank.HIGH));
        System.out.println("list binary search " + Collections.binarySearch(ranks, Rank.MEDIUM));
        TreeMap<Rank, Integer> byRank = new TreeMap<>();
        byRank.put(Rank.HIGH, 3);
        byRank.put(Rank.LOW, 1);
        byRank.put(Rank.TOP, 4);
        byRank.put(Rank.MEDIUM, 2);
        System.out.println("map keys " + byRank.keySet());
        System.out.println("first " + byRank.firstKey() + " last " + byRank.lastKey());
        System.out.println("higher LOW " + byRank.higherKey(Rank.LOW) + " lower TOP " + byRank.lowerKey(Rank.TOP));
        System.out.println("floor MEDIUM " + byRank.floorKey(Rank.MEDIUM) + " ceiling HIGH " + byRank.ceilingKey(Rank.HIGH));
        List<Label> labels = new ArrayList<>(List.of(Label.ZETA, Label.ALPHA, Label.MID, Label.BETA));
        Comparator<Label> byName = Comparator.comparing(Label::name);
        Collections.sort(labels, byName);
        System.out.println("by name " + labels);
        Collections.sort(labels, byName.reversed());
        System.out.println("by name reversed " + labels);
        Comparator<Label> byOrdinalThenName = Comparator.comparingInt(Label::ordinal).thenComparing(Label::name);
        Collections.sort(labels, byOrdinalThenName);
        System.out.println("by ordinal " + labels);
        Collections.sort(labels, Comparator.comparing(Label::name, Comparator.reverseOrder()));
        System.out.println("comparator argument " + labels);
        TreeMap<Label, String> byLabelName = new TreeMap<>(byName);
        byLabelName.put(Label.ZETA, "z");
        byLabelName.put(Label.ALPHA, "a");
        byLabelName.put(Label.MID, "m");
        System.out.println("name map " + byLabelName.keySet() + " first=" + byLabelName.firstKey());
        List<Rank> copy = new ArrayList<>(ranks);
        copy.sort(null);
        System.out.println("list sort " + copy);
        System.out.println("equals " + ranks.equals(copy));
        System.out.println("counts " + Rank.values().length + " " + Label.values().length);
    }
}
