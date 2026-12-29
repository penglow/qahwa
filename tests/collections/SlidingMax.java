import java.util.ArrayDeque;
import java.util.Arrays;

/** Maximum of every window in an array, using an `ArrayDeque` of indices. */
class SlidingMax {
    static int[] sliding(int[] values, int window) {
        if (window <= 0) throw new IllegalArgumentException("window must be positive");
        int[] result = new int[Math.max(0, values.length - window + 1)];
        ArrayDeque<Integer> indices = new ArrayDeque<>();
        for (int i = 0; i < values.length; i++) {
            while (!indices.isEmpty() && indices.peekFirst() <= i - window) {
                indices.removeFirst();
            }
            while (!indices.isEmpty() && values[indices.peekLast()] <= values[i]) {
                indices.removeLast();
            }
            indices.addLast(i);
            if (i >= window - 1) {
                result[i - window + 1] = values[indices.peekFirst()];
            }
        }
        return result;
    }

    public static void main(String[] args) {
        int[] values = {1, 3, -1, -3, 5, 3, 6, 7};
        System.out.println("values " + Arrays.toString(values));
        for (int window = 1; window <= 4; window++) {
            System.out.println("window " + window + " " + Arrays.toString(sliding(values, window)));
        }
        System.out.println("window 8 " + Arrays.toString(sliding(values, 8)));
        System.out.println("window 9 " + Arrays.toString(sliding(values, 9)));
        System.out.println("sorted pair " + Arrays.toString(sliding(new int[] {5, 4, 3, 2, 1}, 2)));
        System.out.println("equal values " + Arrays.toString(sliding(new int[] {2, 2, 2, 2}, 3)));

        ArrayDeque<Integer> deque = new ArrayDeque<>();
        for (int value : values) deque.addLast(value);
        System.out.println("deque " + deque + " first " + deque.peekFirst() + " last " + deque.peekLast());
        deque.removeFirst();
        deque.removeLast();
        System.out.println("trimmed " + deque + " size " + deque.size());
        try {
            sliding(values, 0);
        } catch (IllegalArgumentException ex) {
            System.out.println("bad window " + ex.getMessage());
        }
    }
}
