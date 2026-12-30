class SbCapacityMore {
    static void show(String label, StringBuilder b, int op, int n) {
        System.out.print(label + " " + b.capacity());
        for (int i = 0; i < n; i++) {
            if (op == 0) b.append('a');
            else if (op == 1) b.append('\u0100');
            else if (op == 2) b.append("\u0100");
            else if (op == 3) b.append(new char[] {'\u0100'});
            else if (op == 4) b.insert(0, '\u0100');
            else b.append("a\u0100");
            System.out.print(" " + b.capacity());
        }
        System.out.println();
    }
    public static void main(String[] args) {
        StringBuilder b = new StringBuilder(1);
        b.append('\u0100');
        show("fit", b, 0, 4);
        b = new StringBuilder(1);
        show("char", b, 1, 3);
        b = new StringBuilder(0);
        show("zero", b, 1, 3);
        b = new StringBuilder(2);
        b.append("aa");
        show("two", b, 1, 3);
        b = new StringBuilder(10);
        b.append("0123456789");
        show("ten", b, 1, 2);
        b = new StringBuilder(1);
        b.append("0");
        show("string", b, 2, 3);
        b = new StringBuilder(1);
        b.append("0");
        show("chars", b, 3, 3);
        b = new StringBuilder(1);
        b.append("0");
        show("insert", b, 4, 3);
        b = new StringBuilder(1);
        b.append("0");
        show("pair", b, 5, 2);
        b = new StringBuilder(1);
        b.append("0");
        b.ensureCapacity(2);
        System.out.println("ensure " + b.capacity());
        b = new StringBuilder(1);
        b.append("0");
        b.append('\u0100');
        b.setCharAt(0, '\u0101');
        show("set", b, 0, 3);
        b = new StringBuilder(2);
        b.append("aa");
        b.append('\u0100');
        System.out.println("string2 " + b.capacity());
        b = new StringBuilder("\u0100\u0100");
        b.append("abcdefghij");
        System.out.println("built " + b.capacity());
    }
}
