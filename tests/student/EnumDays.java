// Uses: enums, fields, values, ordinal, switch expression
public class EnumDays {
    enum Day {
        MON(8), TUE(8), WED(6), THU(8), FRI(4), SAT(0), SUN(0);
        final int hours;
        Day(int h) { hours = h; }
        boolean weekend() { return this == SAT || this == SUN; }
    }
    static String mood(Day d) {
        return switch (d) {
            case MON -> "ugh";
            case FRI -> "yay";
            case SAT, SUN -> "rest";
            default -> {
                String s = "work";
                yield s + d.ordinal();
            }
        };
    }
    public static void main(String[] args) {
        int total = 0;
        for (Day d : Day.values()) {
            System.out.println(d + " " + mood(d) + " " + d.weekend());
            total += d.hours;
        }
        System.out.println(total);
        System.out.println(Day.valueOf("WED").compareTo(Day.MON));
    }
}
