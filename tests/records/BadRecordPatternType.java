// JLS 14.30.1: a record pattern can only name a record class.
class BadRecordPatternType {
    boolean test(Object o) {
        return o instanceof String(int length);
    }
}
