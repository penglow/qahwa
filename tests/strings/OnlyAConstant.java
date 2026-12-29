// The program has a text and uses nothing of String.
class OnlyAConstant {
    public static void main(String[] args) {
        Object o = "x";
        if (o instanceof String s) {
            Object p = s;
        }
    }
}
