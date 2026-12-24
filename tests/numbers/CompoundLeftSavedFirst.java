// JLS: 15.7.1-110, 15.26.2-300-B#1, 15.26.2-300-C#1
// Tests: left value is read before the right side runs
public class CompoundLeftSavedFirst {
    static int x;
    static int bump() { x = 10; return 5; }
    public static void main(String[] args) {
        x = 1;
        x += bump();
        System.out.println(x);
        x = 1;
        x = x + bump();
        System.out.println(x);
        x = 1;
        x = bump() + x;
        System.out.println(x);
    }
}
