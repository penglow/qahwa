// Integer selector with constants, null, guards and exhaustive patterns.
class IntegerBoxMix {
    static String constants(Integer value) {
        return switch (value) {
            case null -> "null";
            case 1 -> "one";
            case 2, 3 -> "two-or-three";
            default -> "big:" + value;
        };
    }

    static String patterns(Integer value) {
        return switch (value) {
            case Integer x when x % 2 == 0 -> "even:" + x;
            case Integer x when x < 0 -> "negative";
            case Integer x -> "odd:" + x;
        };
    }

    static String mixed(Integer value) {
        switch (value) {
            case null:
                return "none";
            case 1:
                return "one";
            default:
                if (value > 10) return "large";
                return "other";
        }
    }

    static int sum(Integer... values) {
        int total = 0;
        for (Integer value : values) {
            total += switch (value) {
                case null -> 0;
                case 1 -> 1;
                case 2 -> 2;
                default -> value * 2;
            };
        }
        return total;
    }

    public static void main(String[] args) {
        Integer[] values = { null, 1, 2, 3, 4, -5, 11 };
        for (Integer value : values) {
            System.out.println(constants(value) + " | " + patterns(value) + " | " + mixed(value));
        }
        System.out.println("sum=" + sum(values));
        System.out.println("sum empty=" + sum());
        System.out.println("patterns null=" + patterns(null));
        Integer box = 9;
        if (box instanceof Integer x && x > 5) {
            System.out.println("boxed " + x);
        }
    }
}
