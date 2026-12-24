/** The two examples of Kennedy and Pierce (2007): a subtype question that needs itself, and one that grows. */
class T8Cycle {
    interface N<Z> { }
    static class C implements N<N<? super C>> { }
    static void cycle(C c) { N<? super C> n = c; }
}
