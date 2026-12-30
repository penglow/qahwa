// JLS 8.10.4.1: canonical constructor parameters must repeat the component names.
record BadCanonicalParamName(int x) {
    BadCanonicalParamName(int value) {
        this.x = value;
    }
}
