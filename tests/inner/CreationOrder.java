/** Captured variables and the outer object are there before the superclass constructor runs; own fields are not. */
class CreationOrder {
    static class Base { Base() { show(); } void show() { System.out.println("base"); } }
    int f = 1;
    class In extends Base { int g = 2; In() { show(); } void show() { System.out.println("in " + g + " " + f); } }
    void go(int p) {
        String s = "s" + p;
        class Loc extends Base { int g = p; void show() { System.out.println("loc " + g + p + s + f); } }
        new Loc().show();
        new Base() { int g = 5; void show() { System.out.println("anon " + g + s + f); } }.show();
    }
    static int say(String x) { System.out.println(x); return x.length(); }
    CreationOrder make() { System.out.println("make"); return this; }
    class Args { Args(int a, int b) { System.out.println("args " + a + b); } }
    public static void main(String[] args) {
        CreationOrder c = new CreationOrder();
        c.new In();
        c.go(7);
        c.make().new Args(say("a"), say("bb")) { { System.out.println("block " + args.length); } };
        CreationOrder none = null;
        none.new Args(say("never"), 1);
    }
}
