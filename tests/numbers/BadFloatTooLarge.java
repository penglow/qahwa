// JLS: 3.10.2-260
// Tests: float literal rounds to infinity
public class BadFloatTooLarge {
    public static void main(String[] args) {
        System.out.println(1e39f);
    }
}
