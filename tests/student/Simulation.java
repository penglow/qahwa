// Uses: queue simulation, Random with seed, LinkedList
import java.util.*;
public class Simulation {
    record Customer(int id, int arrived, int need) {}
    public static void main(String[] args) {
        Random rng = new Random(42);
        Queue<Customer> line = new LinkedList<>();
        Customer serving = null;
        int left = 0, id = 0, waited = 0;
        for (int t = 0; t < 30; t++) {
            if (rng.nextInt(3) == 0) line.add(new Customer(++id, t, 1 + rng.nextInt(5)));
            if (serving == null && !line.isEmpty()) {
                serving = line.remove();
                left = serving.need();
                waited += t - serving.arrived();
                System.out.println(t + ": start " + serving);
            }
            if (serving != null && --left == 0) {
                System.out.println(t + ": finish #" + serving.id());
                serving = null;
            }
        }
        System.out.println("arrived " + id + " waiting " + line.size() + " waited " + waited);
        System.out.println(rng.nextDouble() + " " + rng.nextBoolean() + " " + rng.nextLong());
    }
}
