import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Finding two positions whose values add to a target with a map from value to position. */
class TwoSum {
    static int[] find(int[] nums, int target) {
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < nums.length; i++) {
            int need = target - nums[i];
            Integer j = seen.get(need);
            if (j != null) return new int[] {j, i};
            seen.put(nums[i], i);
        }
        return new int[] {-1, -1};
    }

    static void check(int[] nums, int target) {
        int[] r = find(nums, target);
        System.out.println(Arrays.toString(nums) + " target " + target + " -> " + r[0] + "," + r[1] + (r[0] < 0 ? " none" : " " + nums[r[0]] + "+" + nums[r[1]]));
    }

    public static void main(String[] args) {
        check(new int[] {2, 7, 11, 15}, 9);
        check(new int[] {3, 2, 4}, 6);
        check(new int[] {3, 3}, 6);
        check(new int[] {3}, 6);
        check(new int[] {1, 2, 3, 4, 5}, 100);
        check(new int[] {-3, 4, 3, 90}, 0);
        check(new int[] {0, 4, 3, 0}, 0);
        check(new int[] {-1, -2, -3, -4}, -7);
        check(new int[] {Integer.MAX_VALUE, 1, -2, Integer.MIN_VALUE}, Integer.MAX_VALUE);
        check(new int[] {Integer.MIN_VALUE, 0, -2147483647}, Integer.MIN_VALUE);
        check(new int[] {5, 1, 5}, 10);
        check(new int[0], 5);

        Map<Integer, Integer> lastSeen = new HashMap<>();
        int[] data = {4, 7, 4, 2, 9, 7};
        for (int i = 0; i < data.length; i++) {
            Integer old = lastSeen.put(data[i], i);
            System.out.println("put " + data[i] + " at " + i + " old " + old + " size " + lastSeen.size());
        }
        System.out.println("last " + lastSeen.get(4) + " " + lastSeen.get(7) + " " + lastSeen.get(99) + " " + lastSeen);
    }
}
