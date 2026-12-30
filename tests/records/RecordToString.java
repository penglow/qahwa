// The exact text of toString for records: nested, generic, local, arrays and special values (JLS 8.10.3).
class RecordToString {
    record Empty() { }

    record Top(int x, String s) { }

    static class Holder {
        record Inner(int x) { }

        static class Deep {
            record Deeper(String s) { }
        }
    }

    record Outer(int x) {
        record Nested(String s) { }
    }

    record Box<T>(T value) { }

    record Arr(int[] a, String[][] b, Object[] c, int[][] d) { }

    record Values(float f, double d, char c, boolean z, byte b, short s, long l) { }

    record UsesField(int x) {
        public int x() {
            return 99;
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
        System.out.println(new Empty());
        System.out.println(new Top(1, "hi"));
        System.out.println(new Top(1, null));
        System.out.println(new Holder.Inner(5));
        System.out.println(new Holder.Deep.Deeper("deep"));
        System.out.println(new Outer(7));
        System.out.println(new Outer.Nested("nested"));
        System.out.println(new Box<>("x"));
        System.out.println(new Box<>(new Top(2, "t")));
        System.out.println(new Box<>(null));
        System.out.println(new Values(1.5f, -0.0, 'x', false, (byte) -3, (short) 4, 5L));
        System.out.println(new Values(Float.NaN, Double.POSITIVE_INFINITY, 'a', true, (byte) 0, (short) 0, 0L));
        System.out.println(new Values(1e20f, 1.0, 'q', true, (byte) 127, (short) -32768, Long.MIN_VALUE));
        System.out.println(new Values(0.0f, Double.MIN_VALUE, 'z', false, Byte.MIN_VALUE, Short.MAX_VALUE, Long.MAX_VALUE));
        System.out.println(new UsesField(7));
        System.out.println(new UsesField(7).x());
        int[] a = { 1, 2 };
        String[][] b = { { "a" }, null };
        Object[] c = { null, new Top(3, "in"), new int[] { 4 } };
        int[][] d = { { 1 }, { 2, 3 } };
        Arr arr = new Arr(a, b, c, d);
        System.out.println(erase(arr.toString()));
        System.out.println(erase(arr.toString()).contains("Top[x=3, s=in]"));
        record Local(int x, String s) { }
        System.out.println(new Local(9, "local"));
        class Inside {
            void run() {
                record LocalInMethod(String s) { }
                System.out.println(new LocalInMethod("method"));
            }
        }
        new Inside().run();
        System.out.println(new Top(0, "").toString().length());
        System.out.println(new Top(-1, "a\nb").toString().length());
        System.out.println(erase(new Box<>(new Arr(new int[0], null, null, null)).toString()));
        System.out.println(erase(new Box<>(new Arr(new int[1], null, null, null)).toString()));
    }
}
