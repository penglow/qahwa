// Uses: StringBuilder, char arithmetic
public class CaesarCipher {
    static String shift(String s, int k) {
        StringBuilder out = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isUpperCase(c)) out.append((char) ('A' + (c - 'A' + k + 26) % 26));
            else if (Character.isLowerCase(c)) out.append((char) ('a' + (c - 'a' + k + 26) % 26));
            else out.append(c);
        }
        return out.toString();
    }
    public static void main(String[] args) {
        String msg = "Attack at Dawn, 6am!";
        String enc = shift(msg, 3);
        System.out.println(enc);
        System.out.println(shift(enc, -3));
        StringBuilder sb = new StringBuilder(msg);
        sb.reverse().insert(0, ">>").append(1.5f).append(true).append('c').append(10L);
        System.out.println(sb);
        sb.deleteCharAt(0).delete(0, 3).setCharAt(0, '#');
        System.out.println(sb + " " + sb.length() + " " + sb.indexOf("a"));
    }
}
