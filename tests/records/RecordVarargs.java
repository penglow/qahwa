// Variable arity record components: arrays, delegation, compact bodies and constructors (JLS 8.10.1, 8.10.4).
class RecordVarargs {
    record V(int... xs) { }

    record C(String first, String... rest) {
        C(String first, String... rest) {
            this.first = first;
            this.rest = rest.clone();
        }
    }

    record Adjust(int... xs) {
        Adjust {
            if (xs.length > 0) {
                xs[0] = xs[0] + 100;
            }
            if (xs.length > 2) {
                xs = new int[] { xs[0], xs[1] };
            }
        }
    }

    record WithArray(int... data) { }

    record Named(String... names) {
        int count() {
            return names.length;
        }

        String at(int i) {
            return i < names.length ? names[i] : "-";
        }
    }

    static String erase(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '@') {
                out.append('@');
                i++;
                while (i < s.length() && "0123456789abcdef".indexOf(s.charAt(i)) >= 0) {
                    i++;
                }
                i--;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    public static void main(String[] args) {
        V none = new V();
        V two = new V(1, 2);
        V array = new V(new int[] { 3, 4, 5 });
        System.out.println(none.xs().length + " " + two.xs().length + " " + array.xs().length);
        System.out.println(two.xs()[0] + " " + two.xs()[1]);
        System.out.println(array.equals(new V(new int[] { 3, 4, 5 })));
        System.out.println(array.equals(new V(array.xs())));
        System.out.println(erase(array.toString()));
        System.out.println(array.hashCode() == array.xs().hashCode());
        C c = new C("a", "b", "c");
        String[] source = { "x", "y" };
        C fromArray = new C("s", source);
        source[0] = "changed";
        System.out.println(c.first() + " " + c.rest().length + " " + c.rest()[1]);
        System.out.println(fromArray.rest()[0] + " " + fromArray.rest()[1]);
        C empty = new C("only");
        System.out.println(empty.first() + " " + empty.rest().length);
        Adjust a1 = new Adjust(1, 2, 3);
        Adjust a2 = new Adjust(1);
        Adjust a3 = new Adjust();
        System.out.println(java.util.Arrays.toString(a1.xs()));
        System.out.println(java.util.Arrays.toString(a2.xs()));
        System.out.println(a3.xs().length);
        WithArray wa = new WithArray(7, 8, 9);
        System.out.println(wa.data().length + " " + wa.data()[2]);
        Named n = new Named("red", "blue");
        System.out.println(n.count() + " " + n.at(0) + " " + n.at(1) + " " + n.at(5));
        Object o = n;
        if (o instanceof Named(String[] names)) {
            System.out.println("pattern names " + names.length);
        }
        if (o instanceof Named(var names)) {
            System.out.println("pattern var length " + names.length);
        }
        System.out.println(new Named("x").equals(new Named("x")));
        System.out.println(new Named("x").equals(new Named("x", "y")));
    }
}
