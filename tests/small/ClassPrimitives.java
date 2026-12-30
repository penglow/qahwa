public class ClassPrimitives {
    public static void main(String[] args) {
        Class<Integer> bi = int.class;
        Class<Long> bl = long.class;
        Class<Double> bd = double.class;
        Class<Float> bf = float.class;
        Class<Boolean> bb = boolean.class;
        Class<Character> bc = char.class;
        Class<Byte> by = byte.class;
        Class<Short> bs = short.class;
        Class<Void> bv = void.class;
        Class<?>[] all = { bi, bl, bd, bf, bb, bc, by, bs, bv, int[].class, int[][].class, String[].class, String[][].class };
        for (Class<?> c : all) {
            System.out.println(c.getName() + " / " + c.getSimpleName() + " / " + c);
        }
        System.out.println(bi == int.class);
        System.out.println(bv == void.class);
        System.out.println(int[].class == int[].class);
        System.out.println(String[].class.getName());
        System.out.println(String[][].class.getName());
    }
}
