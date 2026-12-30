import java.util.*;
import java.util.function.*;

public class ComboAllFeaturesOne {
    sealed interface Node permits Leaf, Branch {}
    record Leaf(Kind kind, String text) implements Node {}
    record Branch(Node left, Node right) implements Node {}
    enum Kind { NUM, WORD, PUNCT }

    static int eval(Node n) {
        return switch (n) {
            case Leaf(Kind k, String t) when k == Kind.NUM -> Integer.parseInt(t);
            case Leaf(Kind k, String t) when k == Kind.WORD -> t.length();
            case Leaf(Kind k, var t) -> 0;
            case Branch(var l, var r) -> eval(l) + eval(r);
        };
    }

    static class Tracker implements Cloneable {
        final EnumMap<Kind, Integer> counts = new EnumMap<>(Kind.class);
        final EnumSet<Kind> seen = EnumSet.noneOf(Kind.class);

        void record(Node n) {
            switch (n) {
                case Leaf(Kind k, String t) -> {
                    seen.add(k);
                    counts.put(k, counts.getOrDefault(k, 0) + 1);
                }
                case Branch(Node l, Node r) -> {
                    record(l);
                    record(r);
                }
            }
        }

        synchronized String summary(Function<String, String> fmt) {
            assert !seen.isEmpty();
            return fmt.apply(seen + ":" + counts);
        }

        public Tracker clone() {
            try { return (Tracker) super.clone(); }
            catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        }
    }

    public static void main(String[] args) {
        Node tree = new Branch(
            new Leaf(Kind.NUM, "12"),
            new Branch(
                new Leaf(Kind.WORD, "hello"),
                new Leaf(Kind.PUNCT, "!")
            )
        );
        System.out.println("eval=" + eval(tree));
        Tracker tr = new Tracker();
        tr.record(tree);
        Tracker tr2 = tr.clone();
        System.out.println(tr.summary(s -> s.replaceAll("(\\w+)=(\\d+)", "$1:$2")));
        System.out.println("cls=" + Node.class.isInterface() + "," + Leaf.class.isRecord() + "," + Kind.class.isEnum());
        System.out.println("sameCounts=" + (tr.counts == tr2.counts));
    }
}
