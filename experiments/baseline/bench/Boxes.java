// Boxes without a list: generic classes and methods over Integer, Long, Double and Character.
public class Boxes {
    static class Pair<A extends Comparable<A>, B> {
        A key;
        B value;

        Pair(A key, B value) {
            this.key = key;
            this.value = value;
        }

        A getKey() {
            return key;
        }
    }

    static <T extends Comparable<T>> T largest(T[] items) {
        T best = items[0];
        for (T item : items) {
            if (item.compareTo(best) > 0) best = item;
        }
        return best;
    }

    static <K extends Comparable<K>, V> void sort(Pair<K, V>[] pairs) {
        for (int i = 1; i < pairs.length; i++) {
            Pair<K, V> moved = pairs[i];
            int at = i;
            while (at > 0 && pairs[at - 1].getKey().compareTo(moved.getKey()) > 0) {
                pairs[at] = pairs[at - 1];
                at--;
            }
            pairs[at] = moved;
        }
    }

    public static void main(String[] args) {
        long check = 0;
        Integer count = 0;
        Long total = 0L;
        Double mean = 0.0;
        for (int i = 0; i < 1_000_000; i++) {
            count++;
            total += i ^ count;
            mean += (i - mean) / count;
        }
        check += total + count;
        System.out.println(mean);

        Integer[] numbers = new Integer[100_000];
        Character[] letters = new Character[100_000];
        for (int round = 0; round < 10; round++) {
            for (int i = 0; i < numbers.length; i++) {
                numbers[i] = i * 31 % 65_537 ^ round;
                letters[i] = (char) (' ' + i % 90);
            }
            check += largest(numbers) + largest(letters);
            int same = 0;
            for (int i = 1; i < numbers.length; i++) {
                if (numbers[i].equals(numbers[i - 1]) || letters[i].equals(letters[i / 2])) same++;
            }
            check = check * 31 + same;
        }

        @SuppressWarnings("unchecked")
        Pair<Integer, Long>[] pairs = new Pair[2_000];
        for (int i = 0; i < pairs.length; i++) pairs[i] = new Pair<>(i * 7919 % 10_007, (long) i);
        sort(pairs);
        for (Pair<Integer, Long> pair : pairs) check = check * 31 + pair.value;
        System.out.println(check);
    }
}
