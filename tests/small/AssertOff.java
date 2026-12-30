public class AssertOff {
    static int calls;
    static boolean side() { calls++; return true; }
    static int side2() { calls++; return 5; }
    static class Box {
        static int n;
        static { System.out.println("Box init"); n = 1; }
    }
    public static void main(String[] args) {
        boolean b = false;
        assert b;
        assert b : side2();
        assert side();
        System.out.println("calls=" + calls);
        int x = 0;
        assert (x = side2()) > 0;
        System.out.println("x=" + x);
        assert true : "message";
        assert false : null;
        System.out.println(Box.class.getName());
        assert false : new Box();
        System.out.println(Box.n);
        System.out.println("done");
    }
}
