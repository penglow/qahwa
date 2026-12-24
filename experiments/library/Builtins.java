import java.util.Arrays;

class Builtins {
    static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }

    public static void main(String[] args) {
        int[] overlap = {1, 2, 3, 4};
        System.arraycopy(overlap, 0, overlap, 1, 3);
        check(Arrays.equals(overlap, new int[]{1, 1, 2, 3}));

        String[] partial = {"a", "b", "c"};
        try {
            System.arraycopy(new Object[]{"ok", 42, "late"}, 0, partial, 0, 3);
            throw new AssertionError("expected ArrayStoreException");
        } catch (ArrayStoreException expected) {
            check(Arrays.equals(partial, new String[]{"ok", "b", "c"}));
        }

        String pair = "\uD83D\uDE00";
        check(pair.length() == 2 && pair.charAt(0) == 0xD83D && pair.charAt(1) == 0xDE00);
        check(pair.intern() == new String(new char[]{0xD83D, 0xDE00}).intern());

        Object object = new Object() {
            @Override public int hashCode() { throw new AssertionError("virtual hashCode"); }
        };
        check(System.identityHashCode(object) == System.identityHashCode(object));
        check(System.identityHashCode(null) == 0 && object.getClass().getSuperclass() == Object.class);

        double nan = Double.longBitsToDouble(0x7ff8_0000_0000_0001L);
        check(Double.doubleToRawLongBits(nan) == 0x7ff8_0000_0000_0001L);
        check(Double.doubleToLongBits(nan) == 0x7ff8_0000_0000_0000L);
        System.out.println("Java checks passed: overlapping and partial arraycopy, UTF-16 and interning, identity/class, raw and canonical NaN bits");
    }
}
