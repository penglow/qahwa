import java.util.*;
class ScannerNextDoubleHex {
    public static void main(String[] args) {
        System.out.println(new Scanner("0x1.0p0").nextDouble());
        System.out.println(new Scanner("Infinity").nextDouble());
        System.out.println(new Scanner("NaN").nextDouble());
    }
}
