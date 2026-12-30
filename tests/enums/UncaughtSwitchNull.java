// Switching on a null enum value throws NullPointerException.
class UncaughtSwitchNull {
    enum Color {
        RED,
        GREEN,
        BLUE;

        int code() {
            return ordinal() + 1;
        }
    }

    static int code(Color c) {
        return switch (c) {
            case RED -> 1;
            case GREEN -> 2;
            case BLUE -> 3;
        };
    }

    static int oldCode(Color c) {
        switch (c) {
            case RED:
                return 10;
            case GREEN:
                return 20;
            default:
                return 30;
        }
    }

    public static void main(String[] args) {
        for (Color c : Color.values()) {
            System.out.println(c + " code=" + c.code() + " switch=" + code(c) + " old=" + oldCode(c));
        }
        System.out.println("compare " + Color.RED.compareTo(Color.BLUE));
        System.out.println("valueOf " + Color.valueOf("GREEN"));
        System.out.println("switch on null");
        Color c = null;
        System.out.println(code(c));
    }
}
