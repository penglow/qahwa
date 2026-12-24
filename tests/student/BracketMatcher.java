// Uses: ArrayDeque as stack, chars, switch
import java.util.*;
public class BracketMatcher {
    static int check(String s) {
        Deque<Character> st = new ArrayDeque<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '(', '[', '{' -> st.push(c);
                case ')', ']', '}' -> {
                    if (st.isEmpty()) return i;
                    char o = st.pop();
                    if ("([{".indexOf(o) != ")]}".indexOf(c)) return i;
                }
                default -> {}
            }
        }
        return st.isEmpty() ? -1 : s.length();
    }
    public static void main(String[] args) {
        String[] tests = {"()", "a[b{c}d]", "(]", "((", ")", "{[()()]}x"};
        for (String t : tests) {
            System.out.println(t + " : " + check(t));
        }
    }
}
