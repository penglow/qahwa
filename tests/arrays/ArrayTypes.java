import java.io.Serializable;

/** JLS 10.8: every array is Cloneable and Serializable. */
class ArrayTypes {
    static class Own implements Cloneable { }
    static String what(Object o) {
        return (o instanceof Cloneable) + " " + (o instanceof Serializable) + " " + (o instanceof Comparable) + " " + (o instanceof Object[]);
    }
    static int count(Serializable s) { return 1; }
    static int count(Object s) { return 2; }
    public static void main(String[] args) {
        int[] a = {1, 2};
        Cloneable c = a;
        Serializable s = new String[][] {{"x"}};
        System.out.println(what(a) + ", " + what(s) + ", " + what("s") + ", " + what(3) + ", " + what(new Own()) + ", " + what(null));
        System.out.println(((int[]) c)[1] + ((String[][]) s)[0][0] + count(a) + count(new Own()) + count('c'));
        Object o = args;
        Cloneable d = (Cloneable) o;
        System.out.println(d == o);
        Cloneable[] all = {a, new Own(), new long[3]};
        Object[] same = all;
        same[0] = new char[0];
        System.out.println(all.length + " " + (new int[2][3] instanceof Cloneable[]));
        Object[] rows = new int[2][];
        Serializable[] t = (Serializable[]) rows;
        System.out.println(t.length);
        var x = args.length == 0 ? a : "text";
        System.out.println(x == a);
        try1(new Own());
    }
    static void try1(Object o) { Serializable s = (Serializable) o; }
}
