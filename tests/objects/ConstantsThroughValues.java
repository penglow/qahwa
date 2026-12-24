// A constant is read through a value without starting its class, but the value is still computed.
class ConstantsThroughValues {
    static Late late() {
        System.out.println("late");
        return null;
    }

    public static void main(String[] args) {
        System.out.println(((Late) null).NUMBER);
        System.out.println(late().TEXT);
        Late none = null;
        System.out.println(none.TEXT + none.NUMBER);
        System.out.println(none.other);
    }
}

class Late {
    static {
        System.out.println("started");
    }

    static final int NUMBER = 7;
    static final String TEXT = "ok";
    static final Object other = "other";
}
