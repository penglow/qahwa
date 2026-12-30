public class CloneRecordsEnums {
    record R(int x, String name) implements Cloneable {
        R copy() throws CloneNotSupportedException {
            return (R) super.clone();
        }
    }
    enum E {
        A;
        E copy() throws CloneNotSupportedException {
            return (E) super.clone();
        }
    }
    static class Base implements Cloneable {
        int v = 3;
        public Object copy() throws CloneNotSupportedException {
            return super.clone();
        }
    }
    public static void main(String[] args) throws Exception {
        R r = new R(4, "hi");
        R c = r.copy();
        System.out.println(c != r);
        System.out.println(c.x() + " " + c.name());
        System.out.println(c.equals(r));
        System.out.println(c.getClass() == R.class);
        try {
            E e = E.A.copy();
            System.out.println(e == E.A);
        } catch (CloneNotSupportedException e) {
            System.out.println(e.getMessage() == null);
            System.out.println(e.getClass() == CloneNotSupportedException.class);
        }
        Base anon = new Base() { int extra = 9; };
        Base a = (Base) anon.copy();
        System.out.println(a != anon);
        System.out.println(a.getClass() == anon.getClass());
        System.out.println(a.v);
    }
}
