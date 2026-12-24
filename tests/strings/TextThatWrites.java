// A CharSequence whose methods write, and change the builder that reads it.
class TextThatWrites implements CharSequence {
    static StringBuilder b;
    static int mode;
    int n;

    TextThatWrites(int n) {
        this.n = n;
    }

    public int length() {
        System.out.print("L");
        if (mode == 5) b.append("!");
        return n;
    }

    public char charAt(int i) {
        System.out.print("C" + i);
        if (mode == 1) b.append("x");
        if (mode == 2) b.setLength(0);
        if (mode == 3) b.append("0123456789012345678901234567890123456789");
        if (mode == 5) b.append("y");
        return (char) ((mode == 4 ? '\u263a' : '1') + i);
    }

    public CharSequence subSequence(int from, int to) {
        System.out.print("S" + from + "," + to);
        return "123456789".substring(from, to);
    }

    public String toString() {
        System.out.print("T");
        return "text";
    }

    static void run(int which) {
        b = new StringBuilder("zz");
        switch (which) {
            case 0 -> b.append(new TextThatWrites(3));
            case 1 -> b.append(new TextThatWrites(3), 1, 2);
            case 2 -> b.repeat(new TextThatWrites(2), 3);
            case 3 -> b.repeat(new TextThatWrites(2), 0);
            case 4 -> b.repeat(new TextThatWrites(0), 3);
            case 5 -> b.repeat((CharSequence) null, 2);
            case 6 -> b.repeat(b, 3);
            case 7 -> b.append((Object) new TextThatWrites(3));
            case 8 -> b = new StringBuilder(new TextThatWrites(3));
            case 9 -> b.insert(1, new TextThatWrites(mode == 3 ? 0 : 3));
            case 10 -> b.insert(1, new TextThatWrites(3), 1, mode == 3 ? 1 : 3);
            case 11 -> b.repeat(new TextThatWrites(1), 3);
            case 13 -> b.repeat(new TextThatWrites(1), 1);
            case 14 -> b.repeat(new TextThatWrites(3), 1);
            default -> b.insert(1, new TextThatWrites(1));
        }
        System.out.print(" " + b.length() + " ");
        for (int i = 0; i < b.length(); i++) System.out.print(Integer.toHexString(b.charAt(i)) + ".");
        System.out.println();
    }

    public static void main(String[] args) {
        for (mode = 0; mode < 6; mode++) for (int which = 0; which < 15; which++) if (mode != 3 || which != 12) run(which);
        mode = 0;
        System.out.println(Integer.parseInt(new TextThatWrites(4), 1, 3, 10));
        System.out.println(Long.parseLong(new TextThatWrites(4), 0, 4, 16));
        System.out.println(new StringBuilder("a").repeat(-1, 0).length());
        System.out.println(new StringBuilder("a").repeat("", 2147483647).length());
    }
}
