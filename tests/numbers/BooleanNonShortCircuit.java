// JLS: 15.22.2-200, 15.22.2-210, 15.22.2-220, 15.23-100, 15.23-430#2, 15.24-100, 15.24-430#2
// Tests: & and | evaluate both sides, && and || may not
public class BooleanNonShortCircuit {
    static boolean t() { System.out.println("t"); return true; }
    static boolean f() { System.out.println("f"); return false; }
    public static void main(String[] args) {
        System.out.println(f() & t());
        System.out.println(t() | f());
        System.out.println(f() && t());
        System.out.println(t() || f());
        System.out.println(t() ^ t());
    }
}
