// A guard cannot assign a field or local that it does not declare.
class BadGuardAssignsLocal {
    int count;

    static String label(BadGuardAssignsLocal holder, Object value) {
        return switch (value) {
            case String s when (holder.count = 1) > 0 -> "string";
            default -> "other";
        };
    }
}
