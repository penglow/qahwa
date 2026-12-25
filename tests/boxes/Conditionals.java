/** JLS 15.25 and 14.11 with boxes: which conditionals are about numbers, and what stays null. */
class Conditionals {
    static boolean yes = true;
    static Integer one = 1, none = null;
    static String which(Object o) { return o == null ? "null" : o.getClass().getSimpleName() + " " + o; }
    static String take(long x) { return "long " + x; }
    static String take(Integer x) { return "Integer " + x; }
    static String take(Object x) { return "Object " + x; }

    public static void main(String[] args) {
        System.out.println(which(yes ? 1 : 2.0));
        System.out.println(which(yes ? one : 2.0));
        System.out.println(which(yes ? 1 : "x"));
        System.out.println(which(yes ? 'a' : 0));
        System.out.println(which(yes ? 'a' : one));
        System.out.println(which(yes ? (Object) 1 : 2.0));
        System.out.println(which(yes ? null : 0));
        System.out.println(which(yes ? one : 0L));
        System.out.println(which(yes ? Character.valueOf('b') : 7));
        System.out.println(which(yes ? true : one));
        System.out.println(which(!yes ? true : null));
        Integer kept = yes ? null : 0;
        System.out.println(kept);
        Integer same = yes ? none : one;
        System.out.println(same);
        System.out.println(take(yes ? 1 : one));
        System.out.println(take(yes ? one : one));
        System.out.println(take(yes ? 1 : 2));
        System.out.println(take(yes ? 1 : "s"));
        int k = yes ? one : 5;
        Object s = switch (k) { case 1 -> one; default -> 2.5; };
        System.out.println(which(s));
        Object r = switch (k) { case 1 -> 7; default -> "text"; };
        System.out.println(which(r));
        switch (one) {
            case 1: System.out.println("one");
            case 2: System.out.println("two"); break;
            default: System.out.println("other");
        }
        Character c = 'z';
        switch (c) { case 'z' -> System.out.println("zed"); default -> System.out.println("no"); }
        double d = yes ? one : 2.0;
        System.out.println(d);
        long l = yes ? one : Long.valueOf(4);
        System.out.println(l);
        if (Boolean.valueOf(true)) System.out.println("if");
        Boolean go = true;
        while (go) go = false;
        do { System.out.println("do"); } while (go);
        for (; go; ) { }
        System.out.println(yes ? go : null);
    }
}
