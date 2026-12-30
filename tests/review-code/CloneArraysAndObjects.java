public class CloneArraysAndObjects {
    static class Base implements Cloneable {
        int a = 1;
        String b = "hi";
        public Base clone() {
            try { return (Base) super.clone(); }
            catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        }
    }

    static class Sub extends Base {
        double c = 2.5;
        int[] arr = { 1, 2 };
    }

    static class NotCloneable {
        Object tryClone() throws CloneNotSupportedException {
            return super.clone();
        }
    }

    static class CloneViaInterface {
        interface C extends Cloneable {}
        static class Impl implements C {
            int x = 7;
            public Object clone() throws CloneNotSupportedException { return super.clone(); }
        }
    }

    public static void main(String[] args) {
        Sub s = new Sub();
        s.a = 10; s.b = "mod"; s.c = 9.5;
        Sub s2 = (Sub) s.clone();
        System.out.println("sameCls=" + (s2.getClass() == Sub.class) + " diff=" + (s2 != s));
        System.out.println("fields=" + s2.a + "," + s2.b + "," + s2.c + " sameArr=" + (s2.arr == s.arr));
        s2.a = 99;
        System.out.println("origA=" + s.a + " copyA=" + s2.a);

        try {
            new NotCloneable().tryClone();
        } catch (CloneNotSupportedException e) {
            System.out.println("nc=" + e.getMessage());
        }

        try {
            CloneViaInterface.Impl im = new CloneViaInterface.Impl();
            im.x = 42;
            CloneViaInterface.Impl im2 = (CloneViaInterface.Impl) im.clone();
            System.out.println("viaIface=" + im2.x + "," + (im2 != im));
        } catch (CloneNotSupportedException e) {
            System.out.println("viaIfaceFail");
        }

        int[] ia = { 1, 2, 3 };
        int[] ia2 = ia.clone();
        ia2[0] = 9;
        System.out.println("ia=" + ia[0] + "," + ia2[0]);

        String[] sa = { "x", "y" };
        Object[] oa = sa;
        Object[] oa2 = oa.clone();
        System.out.println("saCls=" + oa2.getClass().getName() + " len=" + oa2.length);
        int[][] m = { { 1, 2 }, { 3, 4 } };
        int[][] m2 = m.clone();
        System.out.println("mSameRow=" + (m[0] == m2[0]) + " mDiff=" + (m != m2));
        java.util.function.UnaryOperator<int[]> fn = int[]::clone;
        System.out.println("fn=" + fn.apply(ia)[2]);
    }
}
