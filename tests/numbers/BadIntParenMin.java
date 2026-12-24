// JLS: 3.10.1-720
// Tests: parenthesised 2147483648 after minus
public class BadIntParenMin {
    public static void main(String[] args) {
        System.out.println(-(2147483648));
    }
}
