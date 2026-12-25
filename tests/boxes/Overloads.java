/** JLS 15.12.2.2 to 15.12.2.4: the three rounds of a call. */
class Overloads {
    static String a(long x) { return "long"; }
    static String a(Integer x) { return "Integer"; }
    static String a(Object x) { return "Object"; }
    static String a(int... x) { return "int..."; }
    static String b(Object x) { return "Object"; }
    static String b(int... x) { return "int..."; }
    static String c(double x) { return "double"; }
    static String c(Object x) { return "Object"; }
    static String d(Integer x) { return "Integer"; }
    static String d(Number x) { return "Number"; }
    static String d(Object... x) { return "Object... " + x.length; }
    static String e(Object x, int y) { return "Object int"; }
    static String e(int x, Object... y) { return "int Object..."; }
    static String f(long... x) { return "long..."; }
    static String f(Integer... x) { return "Integer..."; }
    static String g(char x) { return "char"; }
    static String g(int x) { return "int"; }
    static String h(Comparable<?> x) { return "Comparable"; }
    static String h(Object x) { return "Object"; }
    static String i(byte x) { return "byte"; }
    static String i(Object x) { return "Object"; }

    Overloads(long x) { System.out.println("new long"); }
    Overloads(Object x) { System.out.println("new Object"); }

    public static void main(String[] args) {
        Integer box = 1;
        Character ch = 'c';
        Byte small = 1;
        System.out.println(a(1) + " " + a(box) + " " + a(1.0) + " " + a('c') + " " + a(1, 2) + " " + a() + " " + a((Object) 1));
        System.out.println(b(1) + " " + b(1, 2) + " " + b(box));
        System.out.println(c(1) + " " + c(box) + " " + c('c') + " " + c(ch));
        System.out.println(d(1) + " " + d(1.0) + " " + d("s") + " " + d(1, "s") + " " + d(1L));
        System.out.println(e(1, 2) + " " + e(1, "s") + " " + e("s", 1));
        System.out.println(f(1L) + " " + f(1L, 2));
        System.out.println(g('a') + " " + g(97) + " " + g(ch) + " " + g(small));
        System.out.println(h(1) + " " + h("s") + " " + h(new int[0]));
        System.out.println(i(small) + " " + i(1));
        new Overloads(box);
        new Overloads(3);
        new Overloads("s");
        StringBuilder sb = new StringBuilder();
        sb.append(box).append(ch).append((Object) null).append(1.5f);
        System.out.println(sb);
        System.out.println(String.valueOf(box) + String.valueOf(ch) + Math.max(box, 5) + Math.abs(Integer.valueOf(-4)));
        System.out.println(box);
        System.out.println(ch);
        System.out.print(small);
        System.out.println();
    }
}
