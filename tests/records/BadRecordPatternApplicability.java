// JLS 15.20.2: a pattern must be applicable at the type of the left operand.
class BadRecordPatternApplicability {
    record Point(int x) { }

    boolean test(String s) {
        return s instanceof Point(int x);
    }
}
