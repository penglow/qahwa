// Uses: compile error: variable already defined
public class BadDuplicateVariable {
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
        int i = 0;
        for (int i = 1; i < 3; i++) {
            System.out.println(i);
        }
    }
}
