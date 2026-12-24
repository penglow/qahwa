// JLS: 3.10.1-210#2
// Tests: underscore right after 0x
public class BadUnderscoreAfterPrefix {
    public static void main(String[] args) {
        System.out.println(0x_1);
    }
}
