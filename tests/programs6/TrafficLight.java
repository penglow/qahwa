import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TrafficLight {
    enum Light {
        RED(1) {
            @Override
            int seconds() {
                return 35;
            }

            @Override
            Light next() {
                return GREEN;
            }

            @Override
            String action() {
                return "stop";
            }
        },
        GREEN(2) {
            @Override
            int seconds() {
                return 30;
            }

            @Override
            Light next() {
                return YELLOW;
            }

            @Override
            String action() {
                return "go";
            }
        },
        YELLOW(3) {
            @Override
            int seconds() {
                return 5;
            }

            @Override
            Light next() {
                return RED;
            }

            @Override
            String action() {
                return "slow";
            }
        };

        final int code;

        Light(int code) {
            this.code = code;
        }

        abstract int seconds();

        abstract Light next();

        abstract String action();

        String label() {
            return name().toLowerCase() + "(" + code + ")";
        }
    }

    record Phase(int index, Light light, int start, int end) {
        int length() {
            return end - start;
        }

        String render() {
            return String.format("%2d. %-8s [%3d, %3d) %2ds %s", index, light.label(), start, end, length(), light.action());
        }
    }

    record Cycle(int number, List<Phase> phases) {
        int totalSeconds() {
            return phases.stream().mapToInt(Phase::length).sum();
        }
    }

    static Cycle buildCycle(int number, Light start, int begin) {
        List<Phase> phases = new ArrayList<>();
        Light current = start;
        int at = begin;
        for (int i = 0; i < Light.values().length; i++) {
            int end = at + current.seconds();
            phases.add(new Phase(number * 10 + i + 1, current, at, end));
            at = end;
            current = current.next();
        }
        return new Cycle(number, phases);
    }

    static String urgency(Light light) {
        return switch (light) {
            case RED -> "high";
            case YELLOW -> "medium";
            case GREEN -> "low";
        };
    }

    public static void main(String[] args) {
        String legend = """
                Traffic light plan
                ------------------
                RED: stop
                GREEN: go
                YELLOW: slow down""";
        System.out.println(legend);
        System.out.println();
        List<Cycle> cycles = new ArrayList<>();
        Light start = Light.RED;
        int clock = 0;
        for (int n = 1; n <= 4; n++) {
            Cycle cycle = buildCycle(n, start, clock);
            cycles.add(cycle);
            clock = cycle.phases().get(cycle.phases().size() - 1).end();
            start = start.next();
        }
        for (Cycle cycle : cycles) {
            System.out.println("cycle " + cycle.number() + " total " + cycle.totalSeconds() + "s");
            for (Phase phase : cycle.phases()) {
                System.out.println("  " + phase.render() + " urgency=" + urgency(phase.light()));
            }
        }
        int total = cycles.stream().mapToInt(Cycle::totalSeconds).sum();
        System.out.println("all cycles total: " + total + " seconds");
        Map<Light, Integer> secondsByLight = new LinkedHashMap<>();
        Map<Light, Integer> countByLight = new LinkedHashMap<>();
        for (Light light : Light.values()) {
            secondsByLight.put(light, 0);
            countByLight.put(light, 0);
        }
        for (Cycle cycle : cycles) {
            for (Phase phase : cycle.phases()) {
                secondsByLight.merge(phase.light(), phase.length(), Integer::sum);
                countByLight.merge(phase.light(), 1, Integer::sum);
            }
        }
        System.out.println();
        for (Light light : Light.values()) {
            System.out.printf("%-7s code=%d seconds=%3d phases=%d action=%-4s urgency=%s%n",
                    light, light.code, secondsByLight.get(light), countByLight.get(light),
                    light.action(), urgency(light));
        }
        System.out.println("values: " + List.of(Light.values()));
        System.out.println("valueOf compare: " + Light.valueOf("GREEN").compareTo(Light.RED));
        System.out.println("next of yellow: " + Light.YELLOW.next() + ", ordinal of red " + Light.RED.ordinal());
        long redSeconds = cycles.stream().flatMap(c -> c.phases().stream())
                .filter(p -> p.light() == Light.RED)
                .mapToLong(Phase::length)
                .sum();
        System.out.println("red seconds: " + redSeconds);
        Phase biggest = cycles.stream().flatMap(c -> c.phases().stream())
                .max((a, b) -> Integer.compare(a.length(), b.length()))
                .orElseThrow();
        System.out.println("longest phase: " + biggest.render());
        System.out.printf("share of red: %.1f%%%n", 100.0 * redSeconds / total);
    }
}
