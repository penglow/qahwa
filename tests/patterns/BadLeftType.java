// JLS 15.20.2: String and Integer have no testing conversion.
class BadLeftType {
    static boolean isInt(String s) {
        if (s instanceof Integer n) {
            return n > 0;
        }
        return false;
    }
}
