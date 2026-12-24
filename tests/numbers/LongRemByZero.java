// JLS: 15.17.3-230
// Tests: long % zero throws after earlier output
public class LongRemByZero {
    public static void main(String[] args) {
        long a = 5, z = 0;
        System.out.println("before");
        System.out.println(a % z);
        System.out.println("after");
    }
}
