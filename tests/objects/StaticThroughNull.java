// A static member can be reached through a null value, which is worked out and ignored (JLS 15.11.1).
class StaticThroughNull {
    static int n = 5;
    static String hello() { return "hello"; }
    static StaticThroughNull nothing() { System.out.println("called"); return null; }

    public static void main(String[] args) {
        System.out.println(nothing().n);
        System.out.println(nothing().hello());
        nothing().n++;
        System.out.println(n);
    }
}
