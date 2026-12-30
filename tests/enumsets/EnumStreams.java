import java.util.*;
import java.util.function.*;
import java.util.stream.*;

class EnumStreams {
    enum Kind { SMALL, MEDIUM, LARGE }
    enum Stage { OPEN, CLOSED }
    record Item(String name, Kind kind, int amount) { }
    record Summary(Kind kind, long count, int total, EnumSet<Stage> stages) { }

    public static void main(String[] args) {
        List<Item> items = List.of(
                new Item("a", Kind.SMALL, 3),
                new Item("b", Kind.LARGE, 10),
                new Item("c", Kind.SMALL, 4),
                new Item("d", Kind.MEDIUM, 7),
                new Item("e", Kind.LARGE, 1));
        EnumMap<Kind, Long> counts = items.stream()
                .collect(Collectors.groupingBy(Item::kind, () -> new EnumMap<>(Kind.class), Collectors.counting()));
        System.out.println("counts " + counts);
        EnumMap<Kind, Integer> totals = items.stream()
                .collect(Collectors.groupingBy(Item::kind, () -> new EnumMap<>(Kind.class), Collectors.summingInt(Item::amount)));
        System.out.println("totals " + totals);
        EnumMap<Kind, List<String>> names = items.stream()
                .collect(Collectors.groupingBy(Item::kind, () -> new EnumMap<>(Kind.class),
                        Collectors.mapping(Item::name, Collectors.toList())));
        System.out.println("names " + names);
        EnumMap<Kind, Double> avg = items.stream()
                .collect(Collectors.groupingBy(Item::kind, () -> new EnumMap<>(Kind.class), Collectors.averagingInt(Item::amount)));
        System.out.println("average " + avg);
        EnumSet<Kind> kinds = items.stream().map(Item::kind).collect(Collectors.toCollection(() -> EnumSet.noneOf(Kind.class)));
        System.out.println("kinds " + kinds + " size " + kinds.size());
        EnumSet<Stage> stages = Stream.of("open", "closed", "open")
                .map(s -> Stage.valueOf(s.toUpperCase(Locale.ROOT)))
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Stage.class)));
        System.out.println("stages " + stages);
        EnumMap<Kind, EnumSet<Stage>> byKind = new EnumMap<>(Kind.class);
        for (Kind k : Kind.values()) byKind.put(k, EnumSet.noneOf(Stage.class));
        byKind.get(Kind.SMALL).add(Stage.OPEN);
        byKind.get(Kind.LARGE).addAll(EnumSet.allOf(Stage.class));
        System.out.println("byKind " + byKind);
        EnumMap<Kind, Integer> square = new EnumMap<>(Kind.class);
        for (Kind k : Kind.values()) square.put(k, k.ordinal() * k.ordinal());
        System.out.println("map stream " + square.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(",", "{", "}")));
        System.out.println("keys " + square.keySet().stream().map(Enum::name).collect(Collectors.toList()));
        System.out.println("vals sum " + square.values().stream().mapToInt(Integer::intValue).sum());
        System.out.println("filter " + square.entrySet().stream().filter(e -> e.getValue() >= 4).count());
        System.out.println("set stream " + EnumSet.allOf(Kind.class).stream().filter(k -> k != Kind.MEDIUM).map(Enum::ordinal).collect(Collectors.toList()));
        System.out.println("set sorted " + EnumSet.of(Kind.LARGE, Kind.SMALL).stream().sorted().collect(Collectors.toList()));
        System.out.println("set map " + EnumSet.allOf(Kind.class).stream().collect(Collectors.toMap(Enum::name, Enum::ordinal)));
        List<Summary> summaries = new ArrayList<>();
        for (Kind k : Kind.values()) {
            long c = names.containsKey(k) ? names.get(k).size() : 0;
            int sum = totals.getOrDefault(k, 0);
            EnumSet<Stage> st = byKind.get(k);
            summaries.add(new Summary(k, c, sum, st));
        }
        summaries.forEach(s -> System.out.println("summary " + s));
        Summary total = summaries.stream().reduce(new Summary(Kind.SMALL, 0, 0, EnumSet.noneOf(Stage.class)),
                (a, b) -> new Summary(a.kind(), a.count() + b.count(), a.total() + b.total(), union(a.stages(), b.stages())));
        System.out.println("total " + total.count() + " " + total.total() + " " + total.stages());
        Map<Stage, EnumSet<Kind>> stageKinds = new EnumMap<>(Stage.class);
        stageKinds.put(Stage.OPEN, EnumSet.of(Kind.SMALL, Kind.MEDIUM));
        stageKinds.put(Stage.CLOSED, EnumSet.of(Kind.LARGE));
        System.out.println("stageKinds " + stageKinds);
        EnumMap<Kind, EnumMap<Stage, Integer>> nested = new EnumMap<>(Kind.class);
        for (Kind k : Kind.values()) nested.put(k, new EnumMap<>(Stage.class));
        nested.get(Kind.SMALL).put(Stage.OPEN, 3);
        nested.get(Kind.LARGE).put(Stage.CLOSED, 10);
        nested.get(Kind.MEDIUM).computeIfAbsent(Stage.OPEN, s -> 7);
        System.out.println("nested " + nested);
        System.out.println("nested stream " + nested.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue())
                .collect(Collectors.joining("; ")));
        System.out.println("collect partitioned " + items.stream().collect(
                Collectors.partitioningBy(i -> i.kind() == Kind.SMALL, Collectors.counting())));
    }

    static EnumSet<Stage> union(EnumSet<Stage> a, EnumSet<Stage> b) {
        EnumSet<Stage> r = EnumSet.copyOf(a);
        r.addAll(b);
        return r;
    }
}
