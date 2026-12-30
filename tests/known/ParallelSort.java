import java.util.*;
class ParallelSort {
    public static void main(String[] args) {
        int[] a = {3, 1, 2};
        Arrays.parallelSort(a);
        System.out.println(Arrays.toString(a));
    }
}
