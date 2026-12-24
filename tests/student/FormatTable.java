// Uses: String.format, printf widths and flags
public class FormatTable {
    public static void main(String[] args) {
        String[] names = {"apple", "kiwi", "watermelon"};
        double[] price = {0.5, 0.255, 3.999};
        int[] qty = {12, 1500000, -3};
        for (int i = 0; i < names.length; i++) {
            System.out.printf("%-12s|%6.2f|%+,d|%n", names[i], price[i], qty[i]);
        }
        System.out.println(String.format("%05d %x %X %o", 42, 255, 255, 8));
        System.out.println(String.format("%.0f %.0f %.0f", 0.5, 1.5, 2.5));
        System.out.println(String.format("%10.4s|%c|%b|%%", "abcdefg", 'q', null));
        System.out.println(String.format("%e", 12345.678));
        System.out.println(String.format("[%8.3f][%-8d]", Math.PI, 7));
        System.out.println(0.1 + 0.2);
        System.out.println(100.0 / 3);
        System.out.println(1e21 + " " + 1e-7 + " " + 100f / 7 + " " + (float) 1e10);
        System.out.println(Math.round(-2.5) + " " + Math.floor(-1.5) + " " + (int) -1.9);
    }
}
