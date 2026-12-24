// JLS: 15.14.2-200#3, 15.26.2-300-D
// Tests: char increments and wraps
public class CharArithmetic {
    public static void main(String[] args) {
        char c = 65535;
        c++;
        System.out.println((int) c);
        c--;
        System.out.println((int) c);
        char d = 'x';
        d += 2;
        System.out.println(d);
        System.out.println(++d);
    }
}
