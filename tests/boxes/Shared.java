// Which boxes are the same object.
public class Shared {
    public static void main(String[] args) {
        for (int i : new int[] {-2147483648, -129, -128, -1, 0, 127, 128, 2147483647}) {
            Integer a = i, b = Integer.valueOf(i);
            Long c = (long) i, d = Long.valueOf(i);
            System.out.println(i + " " + (a == b) + " " + a.equals(b) + " " + (c == d) + " " + c.equals(d) + " " + a.hashCode() + " " + c.hashCode());
        }
        for (long i : new long[] {Long.MIN_VALUE, (1L << 32) + 5, -(1L << 32), Long.MAX_VALUE}) {
            Long a = i, b = i;
            System.out.println(a + " " + (a == b) + " " + a.equals(b));
        }
        Integer[] ints = new Integer[400];
        Long[] longs = new Long[400];
        int same = 0;
        for (int round = 0; round < 3; round++) {
            for (int i = 0; i < 400; i++) {
                Integer a = i - 200;
                Long b = i - 200L;
                if (a == ints[i]) same++;
                if (b == longs[i]) same += 1000;
                ints[i] = a;
                longs[i] = b;
            }
        }
        System.out.println(same);
    }
}
