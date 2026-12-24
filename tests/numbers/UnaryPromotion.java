// JLS: 15.15.3-200, 15.15.4-200, 5.6-200-A
// Tests: unary + and - promote small types
public class UnaryPromotion {
    public static void main(String[] args) {
        byte b = -128;
        char c = 'a';
        System.out.println(-b);
        System.out.println(+c);
        System.out.println(-c);
    }
}
