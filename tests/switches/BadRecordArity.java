// A record pattern must have one component pattern per record component.
class BadRecordArity {
    record Point(int x, int y) {}

    static int first(Object value) {
        return switch (value) {
            case Point(int x, int y, int z) -> 1;
            default -> 0;
        };
    }
}
