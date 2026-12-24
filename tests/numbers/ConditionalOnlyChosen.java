// JLS: 15.25-500#1, 15.25-540
// Tests: only the chosen branch of ?: is evaluated.
public class ConditionalOnlyChosen {
    static int v(int n) { System.out.println(n); return n; }
    public static void main(String[] args) {
        System.out.println(v(1) > 0 ? v(2) : v(3));
        System.out.println(v(0) > 0 ? v(4) : v(5));
    }
}
