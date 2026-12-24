// Uses: compile error: checked exception not caught or declared
public class BadUncheckedRule {
    static void load(int n) {
        if (n < 0) throw new Exception("negative");
    }
    static String reverse(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = s.length() - 1; i >= 0; i--) {
            out.append(s.charAt(i));
        }
        return out.toString();
    }

    static int countVowels(String s) {
        int count = 0;
        for (char c : s.toCharArray()) {
            if ("aeiou".indexOf(c) >= 0) count++;
        }
        return count;
    }

    public static void main(String[] args) {
        load(1);
    }
}
