// Uses: binary search, Arrays.sort, loops
import java.util.*;
public class BinarySearch {
    static int search(int[] a, int key) {
        int lo = 0, hi = a.length - 1, steps = 0;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            steps++;
            if (a[mid] == key) {
                System.out.println("found " + key + " in " + steps);
                return mid;
            }
            if (a[mid] < key) lo = mid + 1;
            else hi = mid - 1;
        }
        return -(lo + 1);
    }
    public static void main(String[] args) {
        int[] a = {42, 7, 19, 3, 88, 61, 25, 54, 10};
        Arrays.sort(a);
        System.out.println(Arrays.toString(a));
        for (int k : new int[]{3, 25, 88, 4, 100, -5}) {
            System.out.println(search(a, k));
        }
        System.out.println(Arrays.binarySearch(a, 20));
    }
}
