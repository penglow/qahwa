import java.util.Objects;

// The identity hash belongs to the object, not to its value, and asking for it changes nothing.
public class PackedIdentity {
    record Point(int x, int y) { }

    static class Own {
        int n;

        Own(int n) {
            this.n = n;
        }
        public int hashCode() {
            return 1;
        }
    }

    static void check(Object a, Object b) {
        int h = System.identityHashCode(a);
        System.out.println((h == System.identityHashCode(a)) + " " + (h == System.identityHashCode(b)) + " " + a.equals(b) + " " + a.hashCode());
    }

    public static void main(String[] args) {
        Integer a = 1000, b = 1000, zero = 0;
        check(a, b);
        check(zero, 0);
        check(new Point(0, 1), new Point(0, 1));
        Own x = new Own(0), y = new Own(12);
        check(x, y);
        System.out.println(a + " " + b + " " + zero + " " + x.n + " " + y.n);
        System.out.println(Objects.toIdentityString(a).startsWith("java.lang.Integer@") + " " + System.identityHashCode(null));
    }
}
