// JLS 4.12.4: a final pattern variable cannot be assigned.
class BadFinalPattern {
    static String fix(Object o) {
        if (o instanceof final String s) {
            s = "changed";
        }
        return "";
    }
}
