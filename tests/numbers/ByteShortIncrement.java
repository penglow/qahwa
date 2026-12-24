// JLS: 15.14.2-200#2, 15.14.2-200#3, 15.14.2-200#5, 15.14.3-200#2, 15.14.3-200#5, 15.15.1-200#5
// Tests: ++ and -- narrow back to the variable type
public class ByteShortIncrement {
    public static void main(String[] args) {
        byte b = 127;
        short s = -32768;
        b++;
        s--;
        System.out.println(b);
        System.out.println(s);
        System.out.println(++b);
        System.out.println(b--);
        System.out.println(b);
    }
}
