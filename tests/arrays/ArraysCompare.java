import java.util.*;
class ArraysCompare {
    public static void main(String[] args) {
        System.out.println(Arrays.compare(new int[] {1}, new int[] {2}));
        System.out.println(Arrays.mismatch(new String[] {"a"}, new String[] {"a", "b"}));
        System.out.println(Arrays.equals(new int[] {1, 2, 3}, 0, 2, new int[] {1, 2}, 0, 2));
    }
}
