public class ClassLiteralsNoInit {
    static final StringBuilder log = new StringBuilder();

    static class Lazy {
        static { log.append("Lazy;"); }
        static int x = 1;
    }

    enum LazyEnum {
        A, B;
        static { log.append("LazyEnum;"); }
    }

    record LazyRec(int a) {
        static { log.append("LazyRec;"); }
    }

    interface LazyIface {
        int K = init();
        default int f() { return K; }
        static int init() {
            log.append("LazyIface;");
            return 5;
        }
    }

    public static void main(String[] args) {
        log.append("1;");
        Class<?> c1 = Lazy.class;
        Class<?> c2 = LazyEnum.class;
        Class<?> c3 = LazyRec.class;
        Class<?> c4 = LazyIface.class;
        Class<?> c5 = Lazy[].class;
        log.append("2;");
        System.out.println(c1.getName() + "," + c2.isEnum() + "," + c3.isRecord() + "," + c4.isInterface() + "," + c5.isArray());
        System.out.println("same=" + (c1 == Lazy.class) + "," + (c1.isInstance(null)) + "," + (c1.isInstance("x")));
        System.out.println("castNull=" + c1.cast(null));
        try {
            c1.cast("not-lazy");
        } catch (ClassCastException e) {
            System.out.println("cce=" + e.getMessage());
        }
        System.out.println("beforeInit=" + log);
        System.out.println("lazyX=" + Lazy.x);
        System.out.println("afterLazy=" + log);
        System.out.println("ecLen=" + LazyEnum.class.getEnumConstants().length);
        System.out.println("afterEC=" + log);
        System.out.println("rec=" + new LazyRec(3));
        System.out.println("afterRec=" + log);
    }
}
