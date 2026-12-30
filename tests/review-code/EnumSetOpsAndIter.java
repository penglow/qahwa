import java.util.*;

public class EnumSetOpsAndIter {
    enum E { A, B, C, D, F }
    enum O { X, Y }

    static void check(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (Throwable t) {
            System.out.println(label + ": " + t.getClass().getName() + " | " + t.getMessage());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        check("noneOfNull", () -> EnumSet.noneOf(null));
        check("noneOfStr", () -> EnumSet.noneOf((Class) String.class));
        check("copyEmpty", () -> EnumSet.copyOf(List.<E>of()));
        check("rangeBack", () -> EnumSet.range(E.D, E.B));
        check("rangeNull1", () -> EnumSet.range(null, E.B));
        check("rangeNull2", () -> EnumSet.range(E.B, null));
        check("rangeDiff", () -> ((EnumSet) EnumSet.noneOf(E.class)).add(O.X));
        check("addNull", () -> EnumSet.noneOf(E.class).add(null));
        check("ofNullVar", () -> EnumSet.of(E.A, E.B, null));
        check("of1to6", () -> {
            System.out.println(EnumSet.of(E.A));
            System.out.println(EnumSet.of(E.A, E.B));
            System.out.println(EnumSet.of(E.A, E.B, E.C));
            System.out.println(EnumSet.of(E.A, E.B, E.C, E.D));
            System.out.println(EnumSet.of(E.A, E.B, E.C, E.D, E.F));
            System.out.println(EnumSet.of(E.F, E.A, E.C, E.B, E.D, E.A));
        });

        EnumSet<E> s = EnumSet.of(E.A, E.C, E.F);
        Iterator<E> it = s.iterator();
        System.out.println("first=" + it.next());
        s.add(E.B);
        s.remove(E.C);
        while (it.hasNext()) System.out.println("next=" + it.next());
        check("itPastEnd", it::next);
        it.remove();
        check("itDoubleRm", it::remove);
        System.out.println("after=" + s);

        EnumSet<E> fromList = EnumSet.copyOf(List.of(E.F, E.A, E.F));
        System.out.println("fromList=" + fromList + " eq=" + fromList.equals(Set.of(E.A, E.F)));
        EnumSet<E> copy = EnumSet.copyOf(fromList);
        copy.add(E.D);
        System.out.println("orig=" + fromList + " copy=" + copy);
        System.out.println("containsO=" + copy.contains(O.X) + " removeO=" + copy.remove(O.X));
    }
}
