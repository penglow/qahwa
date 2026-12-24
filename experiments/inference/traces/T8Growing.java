class T8Growing {
    interface N<Z> { }
    static class C<X> implements N<N<? super C<C<X>>>> { }
    static void grow(C<String> c) { N<? super C<String>> n = c; }
}
