// JLS 8.10.3: an accessor method must be public.
record BadAccessor(int x) {
    int x() {
        return x;
    }
}
