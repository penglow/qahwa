// JLS: 4.2.2-200#1, 4.2.2-200#2, 4.2.4-200, 4.2.4-210#1, 4.2.4-210#2, 4.2.4-220#1, 4.2.4-220#2
// Tests: binary promotion picks the wider type
public class PromoteToLongFloatDouble {
    public static void main(String[] args) {
        int i = 2147483647;
        long l = 1;
        float f = 1;
        double d = 0.5;
        System.out.println(i + l);
        System.out.println(l + f);
        System.out.println(f + d);
        System.out.println(i + f);
        System.out.println('a' + 1L);
    }
}
