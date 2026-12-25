/** `Number` and `Comparable` as supertypes of a class of the program. */
class OwnNumber {
    static class Half extends Number implements Comparable<Half> {
        final int twice;
        Half(int twice) { this.twice = twice; }
        public int intValue() { return twice / 2; }
        public long longValue() { return twice / 2; }
        public float floatValue() { return twice / 2f; }
        public double doubleValue() { return twice / 2.0; }
        public int compareTo(Half other) { return Integer.compare(twice, other.twice); }
        public String toString() { return doubleValue() + "h"; }
    }
    static double add(Number a, Number b) { return a.doubleValue() + b.doubleValue(); }
    static int order(Comparable<Half> a, Half b) { return a.compareTo(b); }

    public static void main(String[] args) {
        Half h = new Half(601);
        System.out.println(add(h, 1) + " " + h.byteValue() + " " + h.shortValue() + " " + h);
        System.out.println(order(h, new Half(3)) + " " + order(new Half(3), h) + " " + order(h, h));
        Number n = h;
        System.out.println(n.floatValue() + " " + (n instanceof Comparable) + " " + (n instanceof Half));
    }
}
