// JLS 8.10.4.1: a canonical constructor must not have a throws clause.
record BadThrowsCanonical(int x) {
    BadThrowsCanonical(int x) throws Exception {
        this.x = x;
    }
}
