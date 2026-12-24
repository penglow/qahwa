// Uses: uncaught ArithmeticException, integer average
import java.util.*;
public class DivideByZero {
    static int average(List<Integer> xs) {
        int t = 0;
        for (int x : xs) t += x;
        return t / xs.size();
    }
    public static void main(String[] args) {
        List<List<Integer>> groups = new ArrayList<>();
        groups.add(new ArrayList<>(List.of(1, 2, 4)));
        groups.add(new ArrayList<>(List.of(-7, 2)));
        groups.add(new ArrayList<>());
        System.out.println(groups);
        System.out.println("groups: " + groups.size());
        for (List<Integer> g : groups) {
            System.out.println(g + " -> " + average(g));
        }
    }
}
