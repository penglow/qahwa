// Enum.valueOf with an unknown name for a nested enum.
class UncaughtEnumValueOfUnknown {
    enum Shape {
        CIRCLE,
        SQUARE;
    }
    public static void main(String[] args) {
        System.out.println("via Enum.valueOf");
        System.out.println(Enum.valueOf(Shape.class, "TRIANGLE"));
    }
}
