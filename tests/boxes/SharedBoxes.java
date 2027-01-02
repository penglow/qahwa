// Boxes of small numbers are shared, others are new. Each kind has its own limits.
import java.util.ArrayList;
import java.util.List;

public class SharedBoxes {
    static boolean sameInt(int a) {
        Integer x = a, y = a;
        return x == y;
    }
    static boolean sameLong(long a) {
        Long x = a, y = a;
        return x == y;
    }
    static boolean sameShort(short a) {
        Short x = a, y = a;
        return x == y;
    }
    static boolean sameByte(byte a) {
        Byte x = a, y = a;
        return x == y;
    }
    static boolean sameChar(char a) {
        Character x = a, y = a;
        return x == y;
    }
    static <T> T pass(T x) {
        return x;
    }

    public static void main(String[] args) {
        int[] places = {Integer.MIN_VALUE, -32768, -257, -256, -129, -128, -127, -1, 0, 1, 126, 127, 128, 255, 256, 383, 384, 32767, Integer.MAX_VALUE};
        for (int a : places)
            System.out.println(a + " " + sameInt(a) + " " + sameLong(a) + " " + sameShort((short) a) + " " + sameByte((byte) a) + " " + sameChar((char) a));
        // The low half of a long is small, the number is not.
        for (long a : new long[] {1L << 32, (1L << 32) + 5, -1L << 32, Long.MIN_VALUE, Long.MAX_VALUE, (1L << 32) - 128})
            System.out.println(a + " " + sameLong(a) + " " + Long.valueOf(a));

        // All ways to a box give the same one.
        List<Object> all = new ArrayList<>();
        Integer seven = 7;
        all.add(seven == Integer.valueOf(7));
        all.add(seven == Integer.valueOf("7"));
        all.add(seven == pass(7));
        all.add(seven == (Object) 7);
        all.add(new Integer(7) == seven);
        all.add(new Integer(7).equals(seven));
        all.add(Long.valueOf(7).equals(seven));
        all.add((Object) Long.valueOf(7) == (Object) seven);
        all.add(Character.valueOf('\7').equals(Character.valueOf((char) 7)));
        System.out.println(all);

        // Each place has its own number, whatever order they are made in.
        long sum = 0;
        for (int i = 127; i >= -128; i--) {
            Integer a = i;
            Long b = (long) i;
            Short c = (short) i;
            Byte d = (byte) i;
            sum = sum * 31 + a + b * 3 + c * 5 + d * 7;
            if (a != i || b != i || c != i || d != i) System.out.println("wrong " + i);
        }
        for (char c = 0; c < 300; c++) {
            Character x = c;
            sum = sum * 31 + x;
        }
        System.out.println(sum);

        Integer count = 126;
        Integer before = count++;
        Integer after = count++;
        System.out.println(before + " " + after + " " + count + " " + (after == Integer.valueOf(127)) + " " + (count == Integer.valueOf(128)));
        System.out.println(System.identityHashCode(Integer.valueOf(5)) == System.identityHashCode(Integer.valueOf(5)));
        Integer big = 5000;
        System.out.println(System.identityHashCode(big) == System.identityHashCode(big));
    }
}
