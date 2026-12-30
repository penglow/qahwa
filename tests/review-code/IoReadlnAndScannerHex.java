import java.util.*;

public class IoReadlnAndScannerHex {
    public static void main(String[] args) {
        String l1 = IO.readln();
        String l2 = IO.readln("prompt>");
        String l3 = IO.readln();
        System.out.println("l1=" + l1);
        System.out.println("l2=" + l2);
        System.out.println("l3=" + l3);
        IO.println("io-ok");
        IO.print("io-");
        IO.println(42);
        IO.println(true);
        IO.println('Z');
        IO.println(3.5);
        IO.println(9L);
        IO.println();

        String[] hexes = { "0x1.0p0", "0x1.8p3", "0x1p2", "-0x1p-1", "0XAp2", "0x1.fp+4" };
        for (String h : hexes) {
            Scanner sc = new Scanner(h);
            System.out.println(h + " has=" + sc.hasNextDouble() + (sc.hasNextDouble() ? " val=" + sc.nextDouble() : ""));
        }

        Scanner sc2 = new Scanner("a,b,,c,");
        sc2.useDelimiter(",");
        while (sc2.hasNext()) {
            System.out.println("tok=[" + sc2.next() + "]");
        }
        Scanner sc3 = new Scanner("a\r\nb\nc\rd");
        sc3.useDelimiter("\\R");
        while (sc3.hasNext()) {
            System.out.println("line=[" + sc3.next() + "]");
        }
    }
}
