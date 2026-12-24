class SwitchBoolExpr {
    static boolean positive(int y) {
        return switch (y) {
            case 0 -> false;
            default -> y > 0;
        };
    }

    public static void main(String[] a) {
        int y = 3;
        boolean b = switch (y) {
            case 0 -> true;
            default -> y > 0;
        };
        System.out.println(b);
        System.out.println(positive(0));
        System.out.println(positive(-2));
        System.out.println(positive(9));
        int x;
        boolean c = switch (a.length) {
            case 1 -> {
                x = 7;
                yield x > 5;
            }
            default -> {
                x = 2;
                yield false;
            }
        };
        System.out.println(c);
        System.out.println(x);
    }
}
