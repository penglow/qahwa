public class EnumNestedInEnum {
    enum Outer {
        A(Inner.X),
        B(Inner.Y) {
            record Local(Outer o, Inner i) {
                String desc() { return o.name() + "/" + i.name(); }
            }
            String describe() { return new Local(this, inner).desc(); }
        };

        enum Inner {
            X(1), Y(2);
            final int v;
            Inner(int v) { this.v = v; }
            int squared() { return v * v; }
        }

        final Inner inner;
        Outer(Inner inner) { this.inner = inner; }
        String describe() { return name() + ":" + inner.squared(); }
    }

    interface HasEnum {
        enum Status { OK, FAIL }
        default Status status() { return Status.OK; }
    }

    static class Impl implements HasEnum {}

    public static void main(String[] args) {
        for (Outer o : Outer.values()) {
            System.out.println(o + " -> " + o.describe() + " inner=" + o.inner.getDeclaringClass().getName());
        }
        System.out.println("same=" + (Outer.Inner.valueOf("X") == Outer.A.inner));
        System.out.println("impl=" + new Impl().status());
        System.out.println("iface=" + HasEnum.Status.FAIL.getDeclaringClass().getName());
        for (Outer.Inner i : Outer.Inner.values()) {
            System.out.println("inner=" + switch (i) {
                case X -> "xx";
                case Y -> "yy";
            });
        }
    }
}
