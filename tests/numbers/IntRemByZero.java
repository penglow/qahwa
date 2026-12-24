// JLS: 15.17.3-230
// Tests: int % zero throws after earlier output
public class IntRemByZero {
    public static void main(String[] args) {
        int a = 5, z = 0;
        System.out.println("before");
        System.out.println(a % z);
        System.out.println("after");
    }
}
