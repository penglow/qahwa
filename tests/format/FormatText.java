// Text, characters, booleans, hashes, percent signs and line breaks.
class FormatText {
    static class Named {
        public String toString() {
            return "named";
        }
    }

    public static void main(String[] args) {
        System.out.println(String.format("[%s][%S][%10s][%-10s][%.3s][%10.3s]", "Hello", "Hello", "Hello", "Hello", "Hello", "Hello"));
        System.out.println(String.format("[%s][%S][%b][%B][%h][%H]", null, null, null, null, null, null));
        System.out.println(String.format("%.3s|%.0s|%5.2s|", "abcdef", "abcdef", "abcdef"));
        System.out.println(String.format("[%c][%C][%c][%C][%5c][%-5c]", 'a', 'a', 'z', 'z', 'x', 'x'));
        int codePoint = 0x1F600;
        System.out.println(String.format("[%c][%C]", codePoint, codePoint));
        System.out.println(String.format("[%b][%B][%b][%B][%b][%B]", true, true, false, 0, new Named(), new Named()));
        System.out.println(String.format("[%h][%H][%h][%H][%h]", "hello", "hello", 42, -1, true));
        System.out.println(String.format("[%s][%s][%s][%s]", 42, true, 2.5, new Named()));
        System.out.println(String.format("line%nnext%%done"));
        System.out.println(String.format("[%5%][%-5%]"));
        System.out.println(String.format("[%S][%S]", "straße", "é"));
    }
}
