public class RecordToStringEdge {
    record Special(String a, String b, char c) {}
    record Empty() {}
    record Self(String name, Self next) {
        public String toString() {
            return next == null ? name : name + "->" + next;
        }
    }
    record Unicode(String π, int α) {}

    public static void main(String[] args) {
        System.out.println(new Special("", "x", '\n'));
        System.out.println(new Special(null, "a=b, c=d", ']'));
        System.out.println(new Special("hello", null, ' '));
        System.out.println(new Empty());
        System.out.println(new Self("a", new Self("b", new Self("c", null))));
        System.out.println(new Unicode("pi", 42));
        Special s = new Special("a", "b", 'c');
        System.out.println("eq=" + s.equals(new Special("a", "b", 'c')) + " h=" + s.hashCode());
    }
}
