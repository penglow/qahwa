import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class DiceSimulation {
    enum Call {
        LOW("low", 2, 7.0),
        SEVEN("seven", 5, 9.0),
        HIGH("high", 12, 3.0),
        DOUBLE("double", 6, 11.0);

        final String label;
        final int payout;
        final double chance;

        Call(String label, int payout, double chance) {
            this.label = label;
            this.payout = payout;
            this.chance = chance;
        }

        boolean wins(Roll roll) {
            return switch (this) {
                case LOW -> roll.sum() <= 6;
                case SEVEN -> roll.sum() == 7;
                case HIGH -> roll.sum() >= 11;
                case DOUBLE -> roll.doubleRoll();
            };
        }

        String odds() {
            return String.format("%s pays %dx (theory %.1f%% actual)", label, payout, chance);
        }
    }

    record Roll(int a, int b) {
        Roll {
            if (a < 1 || a > 6 || b < 1 || b > 6) {
                throw new IllegalArgumentException("bad die: " + a + "," + b);
            }
        }

        int sum() {
            return a + b;
        }

        boolean doubleRoll() {
            return a == b;
        }

        String render() {
            return "[" + a + "," + b + "]";
        }
    }

    record Wager(Call call, int stake) {
    }

    static int rollDie(Random random) {
        return random.nextInt(6) + 1;
    }

    static Roll rollPair(Random random) {
        return new Roll(rollDie(random), rollDie(random));
    }

    public static void main(String[] args) {
        Random random = new Random(4242);
        int rounds = 500;
        int bankroll = 1000;
        int peak = bankroll;
        int[] winsByCall = new int[Call.values().length];
        int[] playsByCall = new int[Call.values().length];
        Map<Integer, Integer> sumCounts = new TreeMap<>();
        List<Integer> stakes = new ArrayList<>();
        List<String> notable = new ArrayList<>();
        System.out.println("call types: " + List.of(Call.values()));
        for (int round = 1; round <= rounds; round++) {
            Call call = Call.values()[random.nextInt(Call.values().length)];
            int stake = 10 + 5 * random.nextInt(4);
            Wager wager = new Wager(call, stake);
            Roll roll = rollPair(random);
            boolean won = wager.call().wins(roll);
            playsByCall[call.ordinal()]++;
            if (won) {
                winsByCall[call.ordinal()]++;
            }
            bankroll += won ? wager.stake() * wager.call().payout : -wager.stake();
            peak = Math.max(peak, bankroll);
            sumCounts.merge(roll.sum(), 1, Integer::sum);
            stakes.add(stake);
            if (round % 100 == 0 || (won && wager.stake() * wager.call().payout >= 80)) {
                notable.add(String.format("round %3d %s %-6s %s %s -> %d",
                        round, roll.render(), wager.call().label, won ? "win" : "lose", wager.stake(), bankroll));
            }
        }
        System.out.println("notable rounds:");
        for (String line : notable) {
            System.out.println("  " + line);
        }
        System.out.println();
        for (Call call : Call.values()) {
            System.out.printf("%-7s plays=%3d wins=%3d rate=%.3f %s%n",
                    call, playsByCall[call.ordinal()], winsByCall[call.ordinal()],
                    (double) winsByCall[call.ordinal()] / playsByCall[call.ordinal()], call.odds());
        }
        System.out.println("final bankroll: " + bankroll + ", peak: " + peak);
        int maxSum = sumCounts.entrySet().stream().mapToInt(Map.Entry::getValue).max().orElse(1);
        System.out.println("sum histogram:");
        for (Map.Entry<Integer, Integer> entry : sumCounts.entrySet()) {
            int bars = entry.getValue() * 30 / maxSum;
            System.out.printf("  %2d %3d %s%n", entry.getKey(), entry.getValue(), "#".repeat(bars));
        }
        var rankCounts = sumCounts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(4)
                .collect(Collectors.toList());
        System.out.println("most common sums: " + rankCounts);
        var stakeStats = stakes.stream().mapToInt(Integer::intValue).summaryStatistics();
        System.out.println("stake total=" + stakeStats.getSum() + " average="
                + String.format("%.2f", stakeStats.getAverage()));
        System.out.println("int values: " + IntStream.of(playsByCall).mapToObj(Integer::toString)
                .collect(Collectors.joining(", ")));
        System.out.println("doubles: " + sumCounts.entrySet().stream()
                .filter(e -> e.getKey() % 2 == 0).count());
        try {
            new Roll(0, 7);
        } catch (IllegalArgumentException e) {
            System.out.println("bad roll: " + e.getMessage());
        }
        Map<String, Integer> byLabel = new LinkedHashMap<>();
        for (Call call : Call.values()) {
            byLabel.put(call.label, winsByCall[call.ordinal()]);
        }
        System.out.println("wins by label: " + byLabel);
    }
}
