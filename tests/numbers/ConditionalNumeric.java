// JLS: 15.25-510-A, 15.25-510-B, 15.25-520
// Tests: numeric conditional promotes both branches
public class ConditionalNumeric {
    public static void main(String[] args) {
        boolean t = true;
        int i = 1;
        char c = 'a';
        byte b = 2;
        short s = 3;
        System.out.println(t ? i : 2.0);
        System.out.println(t ? c : 0);
        System.out.println(t ? c : i);
        System.out.println(!t ? 0 : c);
        System.out.println(t ? b : s);
    }
}
