/** JLS 5.1.7, 5.1.8, 5.2: boxing with a wider reference type, unboxing with a wider primitive one, constants. */
class Conversions {
    static long l = Integer.valueOf(7);

    static double half(Integer x) { return x / 2.0; }
    static Object any(int x) { return x; }

    public static void main(String[] args) {
        Integer i = 5;
        long a = i;
        double b = i;
        float c = 'x';
        Character ch = 'x';
        int d = ch;
        float e = ch;
        Object o = 3;
        Number n = 4.5;
        Comparable<Integer> cmp = 6;
        Byte small = 12;
        final short s = 30;
        Byte fromShort = s;
        Character fromInt = 65;
        Short negative = -3;
        System.out.println(a + " " + b + " " + c + " " + d + " " + e + " " + o + " " + n + " " + cmp + " " + small + " " + fromShort + " " + fromInt + " " + negative);
        System.out.println(l + " " + half(9) + " " + any(1).getClass().getName() + " " + n.intValue() + " " + n.getClass().getSimpleName());
        int back = (int) o;
        long wide = (Integer) o;
        double real = (int) o;
        Object[] all = {1, 2L, 3f, 4.0, 'c', (byte) 6, (short) 7, true, "s", null};
        for (Object x : all) System.out.print((x == null ? "null" : x.getClass().getSimpleName()) + "=" + x + " ");
        System.out.println();
        System.out.println(back + wide + real);
        Integer[] boxes = {1, 2, 3};
        int sum = 0;
        for (int x : boxes) sum += x;
        for (Integer x : new int[] {10, 20}) sum += x;
        System.out.println(sum + " " + boxes.length);
        System.out.println((Object) 1 instanceof Integer);
        System.out.println(o instanceof Number && !(o instanceof Long));
        long cast = (long) (Integer) 8;
        Long boxedCast = (long) 8;
        System.out.println(cast + boxedCast);
        char letter = (Character) (Object) 'q';
        System.out.println(letter);
    }
}
