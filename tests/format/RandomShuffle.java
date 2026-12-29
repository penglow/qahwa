import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

// Seeded shuffles and only always-true facts for unseeded randomness and clocks.
class RandomShuffle {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>();
        for (int i = 0; i < 10; i++) a.add(i);
        List<Integer> b = new LinkedList<>(a);
        Collections.shuffle(a, new Random(42));
        Collections.shuffle(b, new Random(42));
        System.out.println("ArrayList: " + a);
        System.out.println("LinkedList: " + b);
        System.out.println("same order: " + a.equals(b));
        Collections.shuffle(a, new Random(7));
        System.out.println("seed 7: " + a);
        List<String> words = new ArrayList<>();
        words.add("a");
        words.add("b");
        words.add("c");
        words.add("d");
        Collections.shuffle(words, new Random(123));
        System.out.println("words: " + words);

        List<Integer> u = new ArrayList<>();
        for (int i = 1; i <= 10; i++) u.add(i);
        Collections.shuffle(u);
        List<Integer> sorted = new ArrayList<>(u);
        Collections.sort(sorted);
        boolean sameElements = sorted.size() == 10;
        for (int i = 0; i < sorted.size(); i++) if (sorted.get(i) != i + 1) sameElements = false;
        System.out.println("unseeded size: " + u.size() + " same elements: " + sameElements);
        List<Integer> empty = new ArrayList<>();
        Collections.shuffle(empty);
        List<Integer> one = new ArrayList<>();
        one.add(9);
        Collections.shuffle(one);
        System.out.println("empty size: " + empty.size() + " one: " + one.get(0));

        Random r = new Random();
        boolean ok = true;
        for (int i = 0; i < 1000; i++) {
            int x = r.nextInt(50);
            double d = r.nextDouble();
            if (x < 0 || x >= 50 || !(d >= 0.0 && d < 1.0)) ok = false;
        }
        System.out.println("unseeded Random in range: " + ok);

        boolean mathOk = true;
        for (int i = 0; i < 1000; i++) {
            double m = Math.random();
            if (m < 0.0 || m >= 1.0) mathOk = false;
        }
        System.out.println("Math.random in range: " + mathOk);

        long n1 = System.nanoTime();
        int sum = 0;
        for (int i = 0; i < 10000; i++) sum += i;
        long n2 = System.nanoTime();
        System.out.println("nanoTime later >= earlier: " + (n2 >= n1));

        long t1 = System.currentTimeMillis();
        for (int i = 0; i < 10000; i++) sum += i;
        long t2 = System.currentTimeMillis();
        System.out.println("currentTimeMillis positive: " + (t1 > 0) + " later >= earlier: " + (t2 >= t1));
        System.out.println("sum " + sum);
    }
}
