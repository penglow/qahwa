// Exhaustive enum switches without default, and the flow rules around them.
class SwitchExhaustive {
    enum Color { RED, GREEN, BLUE }

    static int oldExpression(Color c) {
        return switch (c) {
            case RED: yield 1;
            case GREEN: yield 2;
            case BLUE: yield 3;
        };
    }

    static int newExpression(Color c) {
        return switch (c) {
            case RED -> 10;
            case GREEN -> 20;
            case BLUE -> 30;
        };
    }

    static int expressionWithNull(Color c) {
        return switch (c) {
            case null -> -1;
            case RED -> 1;
            case GREEN -> 2;
            case BLUE -> 3;
        };
    }

    static int assignedWithNull(Color c) {
        int result;
        switch (c) {
            case null -> result = -1;
            case RED -> result = 1;
            case GREEN -> result = 2;
            case BLUE -> result = 3;
        }
        return result;
    }

    static int assignedColonWithNull(Color c) {
        int result;
        switch (c) {
            case null: result = -10; break;
            case RED: result = 10; break;
            case GREEN: result = 20; break;
            case BLUE: result = 30; break;
        }
        return result;
    }

    static int returnsWithPattern(Color c) {
        switch (c) {
            case Color x when x == Color.RED -> { return 100; }
            case Color x -> { return x.ordinal(); }
        }
    }

    static int returnsWithPatternAndNull(Color c) {
        switch (c) {
            case null -> { return -5; }
            case Color x when x == Color.GREEN -> { return 200; }
            case Color x -> { return x.ordinal(); }
        }
    }

    static String yieldBlocks(Color c) {
        return switch (c) {
            case RED -> { String s = "r"; yield s + "ed"; }
            case GREEN -> { yield "green"; }
            case BLUE -> { yield "blue"; }
        };
    }

    static int defaultNotNeeded(Color c) {
        switch (c) {
            case RED -> { return 5; }
            case GREEN -> { return 6; }
            case BLUE -> { return 7; }
            default -> { return 8; }
        }
    }

    public static void main(String[] args) {
        for (Color c : Color.values()) {
            System.out.println(c + " old=" + oldExpression(c) + " new=" + newExpression(c)
                    + " withNull=" + expressionWithNull(c) + " assigned=" + assignedWithNull(c)
                    + " colon=" + assignedColonWithNull(c) + " pattern=" + returnsWithPattern(c)
                    + " patternNull=" + returnsWithPatternAndNull(c) + " yield=" + yieldBlocks(c)
                    + " default=" + defaultNotNeeded(c));
        }
        System.out.println("null withNull=" + expressionWithNull(null) + " assigned=" + assignedWithNull(null)
                + " colon=" + assignedColonWithNull(null) + " pattern=" + returnsWithPatternAndNull(null));
    }
}
