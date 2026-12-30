import java.util.*;
class ArraysCompareMore {
    public static void main(String[] args) {
        System.out.println(Arrays.compare(new int[] {1, 2}, new int[] {1, 2}));
        System.out.println(Arrays.compare(new int[] {1, 2}, new int[] {1, 3}));
        System.out.println(Arrays.compare(new int[] {5}, new int[] {2}));
        System.out.println(Arrays.compare(new int[] {1}, new int[] {1, 2}));
        System.out.println(Arrays.compare(new int[] {1, 2}, new int[] {1}));
        System.out.println(Arrays.compare(new int[0], new int[0]));
        System.out.println(Arrays.mismatch(new String[] {null, "b"}, new String[] {null, "b"}));
        System.out.println(Arrays.mismatch(new String[] {null, "b"}, new String[] {null, "c"}));
        System.out.println(Arrays.mismatch(new String[] {"a"}, new String[] {"a", "b"}));
        System.out.println(Arrays.equals(new int[] {1, 2, 3}, 0, 2, new int[] {1, 2}, 0, 2));
        System.out.println(Arrays.equals(new int[] {1, 2, 3}, 1, 3, new int[] {9, 2, 3}, 1, 3));
        System.out.println(Arrays.equals(new int[] {1, 2, 3}, 0, 3, new int[] {1, 2}, 0, 2));
        System.out.println(Arrays.equals(new int[] {1, 2}, 1, 1, new int[] {3}, 0, 0));
        try { Arrays.equals(new int[] {1}, 0, 2, new int[] {1}, 0, 1); } catch (RuntimeException e) { System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage()); }
    }
}
