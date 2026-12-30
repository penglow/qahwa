/** JLS 14.30.2: pattern matching, type patterns and record patterns. */
class Patterns {
    record Boom(int x) {
        @Override public int x() { throw new IllegalStateException("accessor"); }
    }

    record Point(int x, int y) {}

    record Box(Object v) {}

    // jls: 14.30.2-110#2
    static void patternMatchingAbrupt() {
        Object o = new Boom(1);
        try {
            System.out.println(o instanceof Boom(int x));
        } catch (MatchException e) {
            System.out.println("abrupt " + e.getClass().getSimpleName() + " cause=" + e.getCause().getClass().getSimpleName());
        }
    }

    // jls: 14.30.2-110#4
    static void patternMatchingNormal() {
        Object text = "text";
        Object number = Integer.valueOf(1);
        Object point = new Point(3, 4);
        System.out.println("normal " + (text instanceof String s) + " " + (number instanceof Integer i) + " " + (point instanceof Point(int x, int y)));
    }

    // jls: 14.30.2-200-B
    static void typePatternMatches() {
        Object text = "text";
        Object number = Integer.valueOf(1);
        System.out.println((text instanceof String) + " " + (text instanceof CharSequence) + " " + (number instanceof String) + " " + (number instanceof Number));
        Object value = "bound";
        if (value instanceof String s) {
            System.out.println("bound " + s);
        }
    }

    // jls: 14.30.2-200-D
    static void recordPatternMatches() {
        Object point = new Point(1, 2);
        Object boxedText = new Box("hi");
        Object boxedNumber = new Box(Integer.valueOf(1));
        Object plain = "not a point";
        System.out.println((point instanceof Point(int x, int y)) + " " + (boxedText instanceof Box(String s)) + " "
                + (boxedNumber instanceof Box(String s)) + " " + (plain instanceof Point(int x, int y)));
    }

    // jls: 14.30.2-200-D.1#2
    static void accessorAbruptWrapsInMatchException() {
        Object o = new Boom(1);
        try {
            System.out.println(o instanceof Boom(int x));
        } catch (MatchException e) {
            Throwable cause = e.getCause();
            System.out.println("wrapped " + cause.getClass().getSimpleName() + " " + cause.getMessage());
        }
    }

    public static void main(String[] args) {
        patternMatchingAbrupt();
        patternMatchingNormal();
        typePatternMatches();
        recordPatternMatches();
        accessorAbruptWrapsInMatchException();
    }
}
