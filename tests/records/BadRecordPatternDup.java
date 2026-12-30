// JLS 14.30.1: a record pattern cannot declare the same pattern variable twice.
class BadRecordPatternDup {
    record Pair(int a, int b) { }

    boolean test(Object o) {
        return o instanceof Pair(int x, int x);
    }
}
