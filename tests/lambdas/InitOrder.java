import java.util.function.*;

/** JLS 12.4.1: when class and interface initializers run for lambdas and method references. */
class InitOrder {
    static void log(String s) { System.out.println(s); }
    static class A {
        static { log("init A"); }
        static int f(int x) { log("call A.f"); return x + 1; }
    }
    static class B {
        static { log("init B"); }
        static String g() { log("call B.g"); return "B"; }
        static String h(String s) { log("call B.h"); return "B" + s; }
    }
    static class C {
        static { log("init C"); }
        C() { log("new C"); }
    }
    static class G {
        static { log("init G"); }
        G() { log("new G"); }
    }
    static class Holder {
        static final int K = 7;
        static final Integer BOX = 8;
        static { log("init Holder"); }
        static int read() { log("call Holder.read"); return K; }
    }
    interface WithDefault {
        Integer Z = make();
        static Integer make() { log("init WithDefault"); return 1; }
        default String d() { log("WithDefault.d"); return "d"; }
    }
    static class ImplDefault implements WithDefault {
        static { log("init ImplDefault"); }
    }
    interface NoDefault {
        Integer Z = make();
        static Integer make() { log("init NoDefault"); return 2; }
    }
    static class ImplNone implements NoDefault {
        static { log("init ImplNone"); }
    }

    public static void main(String[] args) {
        IntUnaryOperator a = A::f;
        log("created A::f");
        Supplier<String> bLambda = () -> B.g();
        log("created lambda B.g");
        Function<String, String> bRef = B::h;
        log("created B::h");
        Supplier<C> cRef = C::new;
        log("created C::new");
        log("result " + a.applyAsInt(5));
        log("result " + a.applyAsInt(6));
        log("result " + bLambda.get());
        log("result " + bRef.apply("x"));
        log("result " + cRef.get().getClass().getSimpleName());
        G[] array = new G[2];
        log("created G array " + array.length);
        array[0] = new G();
        log("filled G array");
        Supplier<G> gRef = G::new;
        log("created G::new");
        gRef.get();
        log("read constant " + Holder.K);
        log("read boxed " + Holder.BOX);
        log("read static call " + Holder.read());
        WithDefault wd = new ImplDefault();
        log("made ImplDefault " + wd.d());
        log("read WithDefault.Z " + WithDefault.Z);
        NoDefault nd = new ImplNone();
        log("made ImplNone");
        log("read NoDefault.Z " + NoDefault.Z);
    }
}
