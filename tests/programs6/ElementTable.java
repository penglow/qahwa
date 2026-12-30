// needs EnumMap and class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ElementTable {
    enum Phase {
        SOLID("solid", false),
        LIQUID("liquid", false),
        GAS("gas", true);

        final String label;
        final boolean floats;

        Phase(String label, boolean floats) {
            this.label = label;
            this.floats = floats;
        }

        String describe() {
            return label + (floats ? " (rises)" : "");
        }
    }

    record Element(String symbol, String name, int number, double mass, Phase phase) implements Comparable<Element> {
        Element {
            if (symbol == null || symbol.length() != 2) {
                throw new IllegalArgumentException("bad symbol: " + symbol);
            }
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("bad name");
            }
            if (number <= 0) {
                throw new IllegalArgumentException("bad number " + number);
            }
            if (mass <= 0) {
                throw new IllegalArgumentException("bad mass " + mass);
            }
            if (phase == null) {
                throw new IllegalArgumentException("missing phase");
            }
        }

        @Override
        public int compareTo(Element other) {
            return Integer.compare(number, other.number);
        }

        String label() {
            return number + " " + symbol + " " + name;
        }
    }

    record Range(int low, int high) {
        Range {
            if (low > high) {
                throw new IllegalArgumentException("bad range");
            }
        }

        boolean contains(int value) {
            return value >= low && value <= high;
        }
    }

    sealed interface Query permits BySymbol, ByNumber, InPhase, Heavier {
    }

    record BySymbol(String symbol) implements Query {
    }

    record ByNumber(int number) implements Query {
    }

    record InPhase(Phase phase) implements Query {
    }

    record Heavier(double mass) implements Query {
    }

    static String answer(Query query, List<Element> elements) {
        return switch (query) {
            case BySymbol(var symbol) -> elements.stream()
                    .filter(e -> e.symbol().equals(symbol))
                    .findFirst()
                    .map(Element::name)
                    .orElse("unknown");
            case ByNumber(var number) when number > 0 -> elements.stream()
                    .filter(e -> e.number() == number)
                    .findFirst()
                    .map(Element::label)
                    .orElse("unknown");
            case ByNumber(var number) -> "invalid number " + number;
            case InPhase(var phase) -> elements.stream()
                    .filter(e -> e.phase() == phase)
                    .sorted()
                    .map(Element::symbol)
                    .collect(Collectors.joining(","));
            case Heavier(var mass) -> elements.stream()
                    .filter(e -> e.mass() > mass)
                    .sorted(Comparator.comparingDouble(Element::mass).reversed())
                    .map(e -> e.symbol() + "=" + e.mass())
                    .collect(Collectors.joining(", "));
        };
    }

    static long countInRange(List<Element> elements, Range range) {
        long count = 0;
        for (Element element : elements) {
            if (element.number() >= range.low() && element.number() <= range.high()) {
                count++;
            }
        }
        return count;
    }

    public static void main(String[] args) {
        List<Element> elements = new ArrayList<>(List.of(
                new Element("Zq", "zephyrium", 101, 1.8, Phase.SOLID),
                new Element("Qr", "quorium", 102, 3.4, Phase.LIQUID),
                new Element("Vn", "venite", 103, 5.2, Phase.SOLID),
                new Element("Wk", "wakrite", 104, 2.1, Phase.GAS),
                new Element("Xp", "xenite", 105, 7.9, Phase.SOLID),
                new Element("Yl", "ylorine", 106, 4.4, Phase.LIQUID),
                new Element("Jb", "jebium", 107, 6.3, Phase.SOLID),
                new Element("Qw", "qwillite", 108, 0.9, Phase.GAS)));
        try {
            elements.add(new Element("X", "short symbol", 109, 1.0, Phase.SOLID));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        try {
            elements.add(new Element("Ab", "light", 110, -2.0, Phase.GAS));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }

        Map<Class<?>, String> queryNames = new LinkedHashMap<>();
        queryNames.put(BySymbol.class, "symbol search");
        queryNames.put(ByNumber.class, "number search");
        queryNames.put(InPhase.class, "phase filter");
        queryNames.put(Heavier.class, "mass filter");
        System.out.println("element class: " + Element.class.getSimpleName() + " / " + Element.class.getName());
        System.out.println("phase class: " + Phase.class.getSimpleName() + ", query class: " + Query.class.getSimpleName());
        System.out.println("query kinds: " + queryNames);

        elements.sort(Comparator.naturalOrder());
        System.out.printf("%-4s %-6s %-10s %5s %6s %-10s%n", "no", "symbol", "name", "mass", "phase", "note");
        for (Element e : elements) {
            System.out.printf("%-4d %-6s %-10s %5.1f %-10s %s%n",
                    e.number(), e.symbol(), e.name(), e.mass(), e.phase(), e.phase().describe());
        }

        EnumMap<Phase, Long> counts = elements.stream()
                .collect(Collectors.groupingBy(Element::phase, () -> new EnumMap<>(Phase.class), Collectors.counting()));
        EnumMap<Phase, Double> avgMass = elements.stream()
                .collect(Collectors.groupingBy(Element::phase, () -> new EnumMap<>(Phase.class),
                        Collectors.averagingDouble(Element::mass)));
        for (Phase phase : Phase.values()) {
            System.out.printf("%-8s count=%d average mass=%.2f%n",
                    phase.name(), counts.getOrDefault(phase, 0L), avgMass.getOrDefault(phase, 0.0));
        }

        List<Query> queries = List.of(
                new BySymbol("Xp"),
                new BySymbol("Qq"),
                new ByNumber(103),
                new ByNumber(-4),
                new InPhase(Phase.GAS),
                new Heavier(4.0),
                new InPhase(Phase.SOLID));
        System.out.println();
        for (Query query : queries) {
            System.out.println("  " + query.getClass().getSimpleName() + " -> " + answer(query, elements));
        }
        Query first = queries.get(0);
        Query numberQuery = queries.get(2);
        System.out.println("class literal checks: " + (first.getClass() == BySymbol.class)
                + " " + (numberQuery.getClass() == ByNumber.class)
                + " " + ByNumber.class.getSimpleName() + " " + Heavier.class.getName());

        Range middle = new Range(103, 106);
        System.out.println("elements in " + middle.low() + ".." + middle.high() + ": " + countInRange(elements, middle));
        System.out.println("contains 105: " + middle.contains(105) + ", contains 108: " + middle.contains(108));
        double totalMass = elements.stream().mapToDouble(Element::mass).sum();
        System.out.printf("total mass %.2f, average %.2f%n", totalMass, totalMass / elements.size());
        System.out.println("heaviest: " + elements.stream().max(Comparator.comparingDouble(Element::mass))
                .map(Element::label).orElse("none"));
        System.out.println("phase compare: " + Phase.valueOf("GAS").compareTo(Phase.SOLID) + ", gas ordinal "
                + Phase.GAS.ordinal() + ", values " + Phase.values().length);
    }
}
