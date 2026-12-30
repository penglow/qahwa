// JLS 14.30.1: a record pattern needs one subpattern for each record component.
class BadRecordPatternCount {
    record Point(int x, int y) { }

    boolean test(Object o) {
        return o instanceof Point(int x);
    }
}
