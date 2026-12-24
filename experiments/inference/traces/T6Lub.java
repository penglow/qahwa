import java.util.*;

/** How deep does lub go when every level is a different pair, and when the same pair comes back? */
class T6Lub {
    interface C<T> { }
    static class P0 implements C<P1> { } static class Q0 implements C<Q1> { }
    static class P1 implements C<P2> { } static class Q1 implements C<Q2> { }
    static class P2 implements C<P3> { } static class Q2 implements C<Q3> { }
    static class P3 implements C<P4> { } static class Q3 implements C<Q4> { }
    static class P4 implements C<P5> { } static class Q4 implements C<Q5> { }
    static class P5 { } static class Q5 { }
    static class R implements C<R> { } static class S implements C<S> { }
    static class U0 implements C<U1> { } static class V0 implements C<V1> { }
    static class U1 implements C<U0> { } static class V1 implements C<V0> { }

    static void test(boolean b) {
        var chain = b ? new P0() : new Q0();
        var self = b ? new R() : new S();
        var two = b ? new U0() : new V0();
    }
}
