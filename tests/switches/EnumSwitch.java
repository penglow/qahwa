// Old and new switch forms over an enum, with qualified and simple constants.
enum Color { RED, GREEN, BLUE }

class EnumSwitch {
    static String simple(Color color) {
        return switch (color) {
            case RED -> "r";
            case GREEN -> "g";
            case BLUE -> "b";
        };
    }

    static String qualified(Color color) {
        return switch (color) {
            case Color.RED -> "red";
            case Color.GREEN -> "green";
            case Color.BLUE -> "blue";
        };
    }

    static String statement(Color color) {
        switch (color) {
            case RED:
                return "stop";
            case GREEN:
                return "go";
            case BLUE:
                return "rest";
            default:
                return "none";
        }
    }

    static String legacyMissing(Color color) {
        String out = "unset";
        switch (color) {
            case RED:
                out = "only red";
                break;
            case GREEN:
                out = "only green";
                break;
        }
        return out;
    }

    static String grouped(Color color) {
        return switch (color) {
            case RED, GREEN -> "warm";
            case BLUE -> "cool";
        };
    }

    public static void main(String[] args) {
        for (Color color : Color.values()) {
            System.out.println(color + " simple=" + simple(color) + " qualified=" + qualified(color));
            System.out.println("  statement=" + statement(color) + " legacy=" + legacyMissing(color) + " grouped=" + grouped(color));
        }
        Color picked = Color.BLUE;
        System.out.println("picked " + picked + " " + qualified(picked));
        System.out.println("is enum=" + (picked instanceof Enum<?>));
        System.out.println("is Color=" + (picked instanceof Color));
        Object object = Color.RED;
        if (object instanceof Color c) {
            System.out.println("cast " + simple(c));
        }
    }
}
