// JLS: 3.10.2-280
// Tests: double literal rounds to zero
public class BadDoubleTooSmall {
    public static void main(String[] args) {
        System.out.println(1e-400);
    }
}
