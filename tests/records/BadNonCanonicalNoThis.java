// JLS 8.10.4: every non-canonical constructor must invoke another constructor with this(...).
record BadNonCanonicalNoThis(int x) {
    BadNonCanonicalNoThis(int a, int b) {
        this.x = a + b;
    }
}
