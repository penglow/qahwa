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
 // A label counts only if the hash of the value leads to it; a part of `+` never does.
        String m = word("m");
        switch (m) {
            case "mord": System.out.println("found");
            case "nord":
        }
        System.out.println(m.intern() == m);
        System.out.println(word("n").intern() == "nord");
        String o = word("o");
        String p = "oord" + o + "pord";
        System.out.println(o.intern() == o);
        String r = word("r");
        System.out.println("rord".equals(r.intern()));
        System.out.println(r.intern() == r);
        String wide = new String(new char[] { '\u4e2d' });
        System.out.println(wide.intern() == wide);
        for (int i = 0; i < 2; i++) System.out.println("loop" == (i == 0 ? "loop" : word("l").intern()));
    }
}
