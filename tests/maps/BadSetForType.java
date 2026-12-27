import java.util.HashSet;
import java.util.Set;

/** A for loop over a set of strings cannot put them into an integer variable. */
class BadSetForType {
    public static void main(String[] args) {
        Set<String> s = new HashSet<>();
        s.add("a");
        for (Integer x : s) System.out.println(x);
    }
}
