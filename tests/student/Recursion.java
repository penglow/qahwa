// Uses: recursion, memoization, HashMap
import java.util.*;
public class Recursion {
    static Map<Integer, Long> memo = new HashMap<>();
    static long fib(int n) {
        if (n < 2) return n;
        Long hit = memo.get(n);
        if (hit != null) return hit;
        long r = fib(n - 1) + fib(n - 2);
        memo.put(n, r);
        return r;
    }
    static void hanoi(int n, char a, char b, char c, List<String> moves) {
        if (n == 0) return;
        hanoi(n - 1, a, c, b, moves);
        moves.add("" + a + c);
        hanoi(n - 1, b, a, c, moves);
    }
    static void permute(String pre, String rest) {
        if (rest.isEmpty()) { System.out.print(pre + " "); return; }
        for (int i = 0; i < rest.length(); i++)
            permute(pre + rest.charAt(i), rest.substring(0, i) + rest.substring(i + 1));
    }
    public static void main(String[] args) {
        System.out.println(fib(80) + " " + fib(92));
        List<String> m = new ArrayList<>();
        hanoi(4, 'A', 'B', 'C', m);
        System.out.println(m.size() + " " + m);
        permute("", "abcd");
        System.out.println();
    }
}
