// javac cannot make these objects, but it leaves out code after a constant condition before it notices.
class DeadCode {
    static int count(String s) {
        System.out.print(s);
        return s.length();
    }

    public static void main(String[] args) {
        class J extends DeadCode {
            class K { }
            class L extends J { }
        }
        new J().new L() {
            void show(int x) {
                if (3 < 0) { K b = new K(); }
                if (3 > 0) { System.out.println("then"); } else { K b = new K(); }
                K c = 3 > 0 ? null : new K();
                System.out.println(c);
                boolean d = 3 > 0 || new K() == null;
                boolean e = 3 < 0 && new K() == null;
                System.out.println(d + " " + e);
                if (3 > 0 || new K() == null) System.out.println("or");
                if (3 < 0 && new K() == null) System.out.println("and");
                if (!(3 < 0 && new K() == null && x > 1)) System.out.println("not and");
                boolean f = 3 > 0 && count("ab") > x;
                boolean g = 3 < 0 || count("cd") > x || count("ef") > 1;
                System.out.println(f + " " + g);
                if (3 > 0 && x > 1 && count("gh") > 1) System.out.println("three");
                while (3 < 0 || x > 1) x--;
                System.out.println(x);
            }
        }.show(2);
    }
}
