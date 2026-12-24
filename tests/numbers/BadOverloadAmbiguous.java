// JLS: 15.12.2.5-530-C
// Tests: neither primitive overload is more specific
public class BadOverloadAmbiguous {
    static void f(int a, long b) { }
    static void f(long a, int b) { }
    public static void main(String[] args) {
        f(1, 1);
    }
}
