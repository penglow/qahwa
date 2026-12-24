// Uses: arrays, merge sort, bubble sort, swaps
import java.util.*;
public class SortingAlgos {
    static int swaps = 0;
    static void bubble(int[] a) {
        for (int i = 0; i < a.length - 1; i++)
            for (int j = 0; j < a.length - 1 - i; j++)
                if (a[j] > a[j + 1]) {
                    int t = a[j]; a[j] = a[j + 1]; a[j + 1] = t;
                    swaps++;
                }
    }
    static int[] mergeSort(int[] a) {
        if (a.length < 2) return a;
        int m = a.length / 2;
        int[] l = mergeSort(Arrays.copyOfRange(a, 0, m));
        int[] r = mergeSort(Arrays.copyOfRange(a, m, a.length));
        int[] out = new int[a.length];
        int i = 0, j = 0, k = 0;
        while (i < l.length && j < r.length) out[k++] = l[i] <= r[j] ? l[i++] : r[j++];
        while (i < l.length) out[k++] = l[i++];
        while (j < r.length) out[k++] = r[j++];
        return out;
    }
    public static void main(String[] args) {
        int[] a = new int[20];
        int seed = 7;
        for (int i = 0; i < a.length; i++) { seed = seed * 31 + 11; a[i] = seed % 100; }
        System.out.println(Arrays.toString(a));
        System.out.println(Arrays.toString(mergeSort(a)));
        bubble(a);
        System.out.println(Arrays.toString(a) + " swaps=" + swaps);
    }
}
