import java.util.*;
class ScannerHexFloats {
    static void show(String text) {
        Scanner d = new Scanner(text);
        Scanner f = new Scanner(text);
        try { System.out.println(text + " d=" + d.nextDouble()); } catch (RuntimeException e) { System.out.println(text + " d=" + e.getClass().getSimpleName()); }
        try { System.out.println(text + " f=" + f.nextFloat()); } catch (RuntimeException e) { System.out.println(text + " f=" + e.getClass().getSimpleName()); }
    }
    public static void main(String[] args) {
        show("0x1.0p0");
        show("-0X1.8P1");
        show("0x.8p0");
        show("0x1p1");
        show("0x1.p0");
        show("0x1.0p1f");
        show("0x1,0.0p0");
        show("0x1.0p-2");
        show("-Infinity");
        show("+NaN");
    }
}
