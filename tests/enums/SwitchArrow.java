// The new arrow switch form over enums, with rule expressions, blocks and yield.
class SwitchArrow {
    enum Color { RED, GREEN, BLUE }
    enum Level { LOW, MEDIUM, HIGH }

    static String describe(Color c) {
        return switch (c) {
            case RED -> "warm";
            case GREEN, BLUE -> "cool";
        };
    }

    static int block(Color c) {
        return switch (c) {
            case RED -> {
                int x = 1;
                yield x + 10;
            }
            case GREEN -> {
                yield 20;
            }
            case BLUE -> {
                throw new IllegalStateException("no blue");
            }
        };
    }

    static String defaultLast(Color c) {
        return switch (c) {
            case RED -> "r";
            default -> "other";
        };
    }

    static String defaultFirst(Color c) {
        return switch (c) {
            default -> "other";
            case GREEN -> "g";
            case BLUE -> "b";
            case RED -> "r";
        };
    }

    static void statement(Color c, StringBuilder out) {
        switch (c) {
            case RED -> out.append("R");
            case GREEN -> {
                out.append("G");
                out.append("!");
            }
            case BLUE -> out.append("B");
        }
    }

    enum InCtor {
        ONE(1), TWO(2);
        final int value;
        InCtor(int n) {
            value = switch (this) {
                case ONE -> n;
                case TWO -> n * 10;
            };
        }
        String text() {
            return switch (this) {
                case ONE -> "one";
                case TWO -> "two";
            };
        }
    }

    static int nested(Color c, Level l) {
        return switch (c) {
            case RED -> switch (l) {
                case LOW -> 1;
                case MEDIUM -> 2;
                case HIGH -> 3;
            };
            case GREEN -> 4;
            case BLUE -> 5;
        };
    }

    public static void main(String[] args) {
        for (Color c : Color.values()) {
            System.out.println(c + " " + describe(c) + " " + defaultLast(c) + " " + defaultFirst(c)
                    + " nested=" + nested(c, Level.MEDIUM));
            StringBuilder out = new StringBuilder();
            statement(c, out);
            System.out.println("  statement " + out);
        }
        System.out.println("red block " + block(Color.RED));
        System.out.println("green block " + block(Color.GREEN));
        try {
            System.out.println(block(Color.BLUE));
        } catch (IllegalStateException e) {
            System.out.println("blue block threw " + e.getMessage());
        }
        for (InCtor i : InCtor.values()) {
            System.out.println("ctor " + i.name() + " value=" + i.value + " " + i.text());
        }
        for (Level l : Level.values()) {
            System.out.println("level " + l + " -> " + nested(Color.RED, l));
        }
    }
}
