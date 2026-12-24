// The first string with a text that is interned, or used as a constant, is the one that everybody gets.
class Interning {
    static String word(String s) {
        return s + "ord";
    }

    public static void main(String[] args) {
        String x = new String(new char[] { 'x', 'y', 'z' });
        System.out.println(x.intern() == x);
        System.out.println(x == "xyz");
        System.out.println(new String("xyz").intern() == x);
        String w = word("w");
        System.out.println("word" == w);
        System.out.println(w.intern() == w);
        System.out.println(w.intern() == "word");
        String l = "late".concat("r");
        System.out.println(l.intern() == ("lat" + "er"));
        System.out.println(("lat" + "er") == l);
        System.out.println(String.valueOf('q').intern() == "q");
        System.out.println(new String("").intern() == "");
        for (int i = 0; i < 2; i++) System.out.println("loop" == (i == 0 ? "loop" : word("l").intern()));
    }
}
