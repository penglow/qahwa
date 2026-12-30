// JLS 14.30.3: boxing conversions in patterns are a preview feature in Java 25.
class BadRecordPatternPreview {
    record Cell(int value) { }

    boolean test(Object o) {
        return o instanceof Cell(Integer v);
    }
}
