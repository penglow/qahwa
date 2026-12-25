class NullInSum {
    static int say(int x) { System.out.println("say " + x); return x; }
    public static void main(String[] args) {
        Long total = null;
        long x = say(1) + total * say(2);
        System.out.println(x);
    }
}
