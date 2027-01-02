// A hashCode of its own that asks for the one of Object, which must not disturb the first field.
public class PackedSuper {
    static class Counted {
        int n = 41;

        public int hashCode() {
            int a = super.hashCode(), b = super.hashCode();
            return a == b ? n : -1;
        }
    }
    static class Referred {
        int n = 17;

        public int hashCode() {
            java.util.function.IntSupplier s = super::hashCode;
            return s.getAsInt() == s.getAsInt() ? n : -1;
        }
    }
    static class Around {
        int n = 5;

        class Inner {
            int ask() {
                return Around.super.hashCode();
            }
        }
        public int hashCode() {
            return new Inner().ask() == new Inner().ask() ? n : -1;
        }
    }

    public static void main(String[] args) {
        Counted c = new Counted();
        System.out.println(c.hashCode() + " " + c.hashCode() + " " + c.n);
        Referred r = new Referred();
        System.out.println(r.hashCode() + " " + r.hashCode() + " " + r.n);
        Around a = new Around();
        System.out.println(a.hashCode() + " " + a.hashCode() + " " + a.n);
        System.out.println(new Object().hashCode() == new Object().hashCode());
    }
}
