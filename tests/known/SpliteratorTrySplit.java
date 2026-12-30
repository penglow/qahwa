import java.util.*;
class SpliteratorTrySplit {
    public static void main(String[] args) {
        var a = new ArrayList<>(List.of(1, 2, 3)).spliterator();
        System.out.println(a.trySplit() != null);
    }
}
