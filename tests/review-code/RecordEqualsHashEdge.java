import java.util.*;

public class RecordEqualsHashEdge {
    record Key(String a, int b, double c) {}

    record StaticShadow(int x) {
        static int counter = 100;
        static int bump() { return ++counter; }
    }

    record CompactTransform(String s, int n) {
        CompactTransform {
            s = s == null ? "null" : s.trim().toLowerCase();
            if (n < 0) n = -n;
        }
    }

    public static void main(String[] args) {
        Map<Key, String> map = new HashMap<>();
        map.put(new Key("x", 1, 0.0), "pos0");
        map.put(new Key("x", 1, -0.0), "neg0");
        map.put(new Key("x", 1, Double.NaN), "nan");
        System.out.println("size=" + map.size());
        System.out.println("pos0=" + map.get(new Key("x", 1, 0.0)));
        System.out.println("neg0=" + map.get(new Key("x", 1, -0.0)));
        System.out.println("nan=" + map.get(new Key("x", 1, Double.longBitsToDouble(0x7ff8000000000005L))));

        CompactTransform ct1 = new CompactTransform("  HeLLo ", -7);
        CompactTransform ct2 = new CompactTransform("hello", 7);
        System.out.println("ctEq=" + ct1.equals(ct2) + " ctTs=" + ct1);

        StaticShadow ss = new StaticShadow(5);
        System.out.println("ss=" + ss + " bump=" + StaticShadow.bump());
    }
}
