// An accessor that throws an Error during a record pattern: it is also wrapped in MatchException
// (JLS 14.30.2).
class UncaughtAccessorError {
    record Broken(int count) {
        public int count() {
            throw new AssertionError();
        }

        int raw() {
            return count;
        }
    }

    static boolean hasCount(Object o) {
        return o instanceof Broken(var count);
    }

    static Broken make(int n) {
        return new Broken(n);
    }

    public static void main(String[] args) {
        Broken b = make(3);
        System.out.println(b.count == 3);
        System.out.println(b.raw());
        System.out.println(b.equals(make(3)));
        System.out.println(b.hashCode());
        System.out.println(b);
        Object notBroken = "string";
        System.out.println(notBroken instanceof Broken(_));
        System.out.println(notBroken instanceof Broken(int x));
        Object empty = null;
        System.out.println(hasCount(empty));
        System.out.println(hasCount(notBroken));
        System.out.println("about to hit the throwing accessor");
        System.out.println(hasCount(b));
        System.out.println("not reached");
    }
}
