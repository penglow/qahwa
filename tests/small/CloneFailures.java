public class CloneFailures {
    static class Plain {
        int p = 4;
        Object copy() throws CloneNotSupportedException {
            return super.clone();
        }
    }
    record NoClone(int x) {
        NoClone copy() throws CloneNotSupportedException {
            return (NoClone) super.clone();
        }
    }
    static Object[] make() {
        return new String[] {"a", "b"};
    }
    public static void main(String[] args) throws Exception {
        try {
            new Plain().copy();
        } catch (CloneNotSupportedException e) {
            System.out.println(e.getMessage());
        }
        try {
            new NoClone(1).copy();
        } catch (CloneNotSupportedException e) {
            System.out.println(e.getMessage());
        }
        int[] a = {1, 2, 3};
        int[] b = a.clone();
        System.out.println(b != a);
        System.out.println(b[0] + b[1] + b[2]);
        b[0] = 9;
        System.out.println(a[0] + " " + b[0]);
        String[] s = {"x", "y"};
        String[] t = s.clone();
        System.out.println(t != s);
        System.out.println(t[0] == s[0] && t[1].equals(s[1]));
        Object[] o = make();
        String[] cast = (String[]) o.clone();
        System.out.println(cast != o);
        System.out.println(cast[1]);
    }
}
