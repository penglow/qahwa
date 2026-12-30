// Switching on a null enum value throws NullPointerException.
class UncaughtSwitchNull {
    enum Color {
        RED,
        GREEN;
    }
    static int code(Color c) {
        return switch (c) {
            case RED -> 1;
            case GREEN -> 2;
        };
    }
    public static void main(String[] args) {
        System.out.println("switch on null");
        Color c = null;
        System.out.println(code(c));
    }
}
