// Fields that only a constructor sets, and fields that look like it.
public class UnchangedFields {
    static class Base {
        final int a;
        int b = 5;
        int late;
        String text;
        static Base seen;

        Base(int a) {
            seen = this;
            show();
            this.a = a;
            show();
        }
        void show() {
            System.out.println("base " + a + " " + b + " " + late + " " + text);
        }
    }
    static class Below extends Base implements Cloneable {
        final long c;
        boolean d;
        byte never;
        final int[] e = {1};

        Below(int a, long c) {
            super(a * 2);
            this.c = c;
            text = "set below";
        }
        void show() {
            System.out.println("below " + a + " " + b + " " + late + " " + text + " " + c + " " + d + " " + never + " " + (e == null));
        }
        Below copy() throws CloneNotSupportedException {
            return (Below) clone();
        }
    }
    static class Counter {
        int n, m, k;
        float f = 1;
    }
    static class Link {
        final Link next;
        final char name;

        Link(char name, Link next) {
            this.name = name;
            this.next = next;
        }
    }

    static int loop(Counter x, Below y) {
        int s = 0;
        for (int i = 0; i < 5; i++) {
            s = s * 7 + x.n + y.b + (int) y.c;
            change(x, y, i);
        }
        return s;
    }
    static void change(Counter x, Below y, int i) {
        x.n++;
        if (i == 2) y.b = 50;
        if (i == 3) Base.seen.late += 4;
    }

    public static void main(String[] args) throws Exception {
        Below x = new Below(3, 1L << 33 | 9);
        Base.seen.show();
        Below y = x.copy();
        y.d = true;
        Runnable r = () -> y.text += "!";
        r.run();
        x.show();
        y.show();
        Counter c = new Counter();
        c.m -= 3;
        c.f /= 4;
        System.out.println(loop(c, x) + " " + c.n + " " + c.m + " " + c.k + " " + c.f);
        x.show();
        Link l = null;
        for (char n = 'a'; n < 'f'; n++) l = new Link(n, l);
        String s = "";
        for (; l != null; l = l.next) s += l.name;
        System.out.println(s + s.length());
    }
}
