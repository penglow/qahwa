// Result types of switch expressions: poly, numeric promotion, boxing and null.
class SwitchExprTypes {
    static Object polyObject(int k) {
        return switch (k) {
            case 1 -> "text";
            case 2 -> Integer.valueOf(2);
            default -> 3.5;
        };
    }

    static String polyString(int k) {
        return switch (k) {
            case 1 -> "a";
            case 2 -> "b";
            default -> null;
        };
    }

    static double numeric(int k) {
        return switch (k) {
            case 1 -> 1;
            case 2 -> 2.5f;
            case 3 -> 3L;
            default -> 'a';
        };
    }

    static boolean booleanResult(int k) {
        return switch (k) {
            case 1 -> Boolean.TRUE;
            case 2 -> false;
            default -> Boolean.FALSE;
        };
    }

    static Number numberResult(int k) {
        return switch (k) {
            case 1 -> Integer.valueOf(1);
            case 2 -> 2.5;
            default -> 3L;
        };
    }

    static Object standalone(int k) {
        var value = switch (k) {
            case 1 -> "a";
            default -> Integer.valueOf(2);
        };
        return value;
    }

    static int withThrow(int k) {
        return switch (k) {
            case 1 -> 5;
            case 2 -> 6;
            default -> throw new IllegalArgumentException("bad " + k);
        };
    }

    static long longResult(int k) {
        return switch (k) {
            case 1 -> 10;
            default -> 20L;
        };
    }

    public static void main(String[] args) {
        for (int k = 1; k <= 4; k++) {
            Object o = polyObject(k);
            System.out.println(o.getClass().getSimpleName() + " " + o + " | " + polyString(k) + " | " + numeric(k));
            System.out.println("bool=" + booleanResult(k) + " num=" + numberResult(k) + " standalone=" + standalone(k).getClass().getSimpleName());
            System.out.println("long=" + longResult(k) + " throw=" + withThrow(k));
        }
        try {
            withThrow(9);
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println("null result=" + polyString(9));
    }
}
