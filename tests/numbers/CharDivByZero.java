// JLS: 15.17.2-210#3
// Tests: char / zero throws after earlier output
public class CharDivByZero {
    public static void main(String[] args) {
        char a = 5, z = 0;
        System.out.println("before");
        System.out.println(a / z);
        System.out.println("after");
    }
}
