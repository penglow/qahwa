import java.util.*;
import java.util.stream.*;

/** A reduce operator throws and the exception ends the program. */
class UncaughtReduce {
    static List<Integer> values() {
        List<Integer> values = new ArrayList<>();
        for (int i = 1; i <= 5; i++) values.add(i);
        return values;
    }

    static int plainSum(List<Integer> values) {
        int total = 0;
        for (int value : values) total += value;
        return total;
    }

    public static void main(String[] args) {
        List<Integer> values = values();
        System.out.println("values " + values);
        System.out.println("count " + values.size());
        int total = 0;
        for (int value : values) total += value;
        System.out.println("plain total " + total);
        System.out.println("method total " + plainSum(values));
        System.out.println("max " + values.stream().max(Integer::compare));
        System.out.println("reducing");
        int result = values.stream()
                .reduce(0, (a, b) -> {
                    if (b == 4) throw new ArithmeticException("bad add " + b);
                    return a + b;
                });
        System.out.println("result " + result);
        System.out.println("done");
    }
}
