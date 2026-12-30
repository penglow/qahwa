public class AssertChecks {
    interface F { void run(); }
    static class Box {
        static int n;
        static { System.out.println("Box init"); n = 7; }
    }
    public static void main(String[] args) {
        Object o = "hi";
        assert o instanceof String s : "not a string";
        assert o instanceof String t && t.length() == 2;
        assert true : (F) () -> { System.out.println("never"); };
        assert true : new Object() { public String toString() { return "x"; } };
        int a = 0;
        assert (a = 4) == 4;
        System.out.println(a);
        assert false : new Box();
        System.out.println(Box.n);
        try {
            assert false;
        } finally {
            System.out.println("finally");
        }
    }
}
