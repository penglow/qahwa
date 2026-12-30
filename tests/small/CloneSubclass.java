public class CloneSubclass {
    static class A implements Cloneable {
        int a = 1;
        public A clone() {
            try {
                return (A) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new RuntimeException(e);
            }
        }
    }
    static class B extends A {
        int b = 2;
        @Override
        public B clone() {
            return (B) super.clone();
        }
    }
    interface Maker { B make(); }
    static class Copier implements Maker {
        public B make() {
            return new B().clone();
        }
    }
    static class Outer {
        int value = 5;
        class Inner implements Cloneable {
            int own = 8;
            public Inner clone() throws CloneNotSupportedException {
                return (Inner) super.clone();
            }
            Outer owner() {
                return Outer.this;
            }
        }
    }
    public static void main(String[] args) throws Exception {
        B b = new B();
        B c = b.clone();
        System.out.println(c != b);
        System.out.println(c.a + " " + c.b);
        c.a = 11;
        System.out.println(b.a + " " + c.a);
        System.out.println(c.getClass() == B.class);
        Maker m = new Copier();
        B d = m.make();
        System.out.println(d.a + " " + d.b);
        Outer out = new Outer();
        Outer.Inner in = out.new Inner();
        Outer.Inner copy = in.clone();
        System.out.println(copy != in);
        System.out.println(copy.own);
        System.out.println(copy.owner() == out);
    }
}
