// An overriding method may give a more special type, and is also called through the wider one (JLS 8.4.5).
class CovariantResult {
    interface Source { Object get(); }
    interface Numbers { Number get(); }
    static class Number { public String toString() { return "number"; } }
    static class Special extends Number { public String toString() { return "special"; } int extra() { return 7; } }
    static class Both implements Source, Numbers { public Special get() { return new Special(); } }
    static class More extends Both { public Special get() { return null; } }

    public static void main(String[] args) {
        Both b = new Both();
        Source s = b;
        Numbers n = b;
        System.out.println(s.get());
        System.out.println(n.get());
        System.out.println(b.get().extra());
        s = new More();
        System.out.println(s.get());
    }
}
