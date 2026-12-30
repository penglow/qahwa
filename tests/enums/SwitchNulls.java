// Null labels and default labels in switches over enums (JLS 14.11.1 and 15.28.2).
class SwitchNulls {
    enum Color { RED, GREEN, BLUE }

    static String nullOnly(Color c) {
        return switch (c) {
            case null -> "none";
            case RED -> "red";
            case GREEN -> "green";
            case BLUE -> "blue";
        };
    }

    static String nullDefault(Color c) {
        return switch (c) {
            case RED -> "red";
            case null, default -> "rest";
        };
    }

    static String nullWithDefault(Color c) {
        return switch (c) {
            case null -> "none";
            default -> "other";
        };
    }

    static String oldExpressionNull(Color c) {
        return switch (c) {
            case null:
                yield "null!";
            case RED:
                yield "red";
            case GREEN, BLUE:
                yield "cool";
        };
    }

    static String oldStatementNull(Color c) {
        switch (c) {
            case null:
                return "null statement";
            case RED:
                return "red statement";
            default:
                return "default statement";
        }
    }

    static int defaultMissesNullNew(Color c) {
        return switch (c) {
            case RED -> 1;
            default -> 0;
        };
    }

    static int defaultMissesNullOld(Color c) {
        switch (c) {
            case RED:
                return 1;
            default:
                return 0;
        }
    }

    static String statementNull(Object o) {
        return switch (o) {
            case Color.RED -> "object red";
            default -> "object other";
        };
    }

    public static void main(String[] args) {
        for (Color c : Color.values()) {
            System.out.println(c + " nullOnly=" + nullOnly(c) + " nullDefault=" + nullDefault(c)
                    + " nullWithDefault=" + nullWithDefault(c) + " oldExpr=" + oldExpressionNull(c)
                    + " oldStmt=" + oldStatementNull(c) + " misses=" + defaultMissesNullNew(c)
                    + " oldMisses=" + defaultMissesNullOld(c));
        }
        System.out.println("null values " + nullOnly(null) + " " + nullDefault(null) + " "
                + nullWithDefault(null) + " " + oldExpressionNull(null) + " " + oldStatementNull(null));
        try {
            System.out.println(defaultMissesNullNew(null));
        } catch (NullPointerException e) {
            System.out.println("new default null: " + e.getClass().getName() + " / " + e.getMessage());
        }
        try {
            System.out.println(defaultMissesNullOld(null));
        } catch (NullPointerException e) {
            System.out.println("old default null: " + e.getClass().getName() + " / " + e.getMessage());
        }
        try {
            System.out.println(statementNull(null));
        } catch (NullPointerException e) {
            System.out.println("object case null: '" + e.getMessage() + "'");
        }
        System.out.println("object values " + statementNull(Color.RED) + " " + statementNull("x"));
    }
}
