import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Nothing here is fixed by Java: the stored result of such a program would be worthless. */
class Unstable {
    enum Suit {CLUBS, DIAMONDS, HEARTS, SPADES}

    public static void main(String[] args) {
        System.out.println(Set.of("a", "b", "c", "d", "e", "f"));
        System.out.println(Map.of("a", 1, "b", 2, "c", 3, "d", 4));
        System.out.println(new HashSet<>(List.of(Suit.values())));
        System.out.println(new Object().hashCode());
    }
}
