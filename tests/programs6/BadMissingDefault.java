import java.util.ArrayList;
import java.util.List;

public class BadMissingDefault {
    enum Tier {
        BASIC(0),
        PLUS(1),
        PRO(2);

        final int level;

        Tier(int level) {
            this.level = level;
        }

        static Tier fromLevel(int level) {
            for (Tier tier : values()) {
                if (tier.level == level) {
                    return tier;
                }
            }
            return BASIC;
        }
    }

    record Plan(String name, Tier tier, int seats, int monthlyCents) {
        Plan {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("plan name required");
            }
            if (seats <= 0 || monthlyCents < 0) {
                throw new IllegalArgumentException("bad seat or price");
            }
        }

        int yearlyCents() {
            return monthlyCents * 12 * seats;
        }

        String render() {
            return String.format("%-8s %-5s seats=%2d monthly=%5d yearly=%6d",
                    name, tier, seats, monthlyCents, yearlyCents());
        }
    }

    static String planLabel(int code) {
        return switch (code) {
            case 1 -> "starter";
            case 2 -> "team";
            case 3 -> "studio";
            case 4 -> "enterprise";
        };
    }

    static int discountPercent(int code) {
        return switch (code) {
            case 1 -> 0;
            case 2 -> 5;
            case 3 -> 10;
            default -> 15;
        };
    }

    public static void main(String[] args) {
        List<Plan> plans = new ArrayList<>(List.of(
                new Plan("harbor", Tier.BASIC, 3, 1200),
                new Plan("canal", Tier.PLUS, 8, 2400),
                new Plan("beacon", Tier.PRO, 15, 4800)));
        if (plans.isEmpty()) {
            System.out.println("no plans");
            return;
        }
        System.out.println("tiers: " + List.of(Tier.values()));
        int total = 0;
        for (Plan plan : plans) {
            total += plan.yearlyCents();
            System.out.println("  " + plan.render() + " discount=" + discountPercent(plan.tier().level + 1) + "%");
        }
        System.out.println("total yearly: " + total);
        System.out.println("labels: " + planLabel(1) + ", " + planLabel(2) + ", " + planLabel(3) + ", " + planLabel(4));
        System.out.println("code 5 label would be " + planLabel(5));
        System.out.println("valueOf compare: " + Tier.valueOf("PRO").compareTo(Tier.BASIC));
        System.out.println("seats total: " + plans.stream().mapToInt(Plan::seats).sum());
        System.out.println("first plan: " + plans.get(0).render());
    }
}
