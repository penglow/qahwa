import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Iteration order of `HashSet` for several element types, constructors and histories. */
class SetOrder {
    static class Key {
        final int h;
        final String name;
        Key(int h, String name) { this.h = h; this.name = name; }
        public int hashCode() { return h; }
        public boolean equals(Object o) {
            if (!(o instanceof Key)) return false;
            Key k = (Key) o;
            return k.h == h && k.name.equals(name);
        }
        public String toString() { return h + name; }
    }

    public static void main(String[] args) {
        Set<String> s = new HashSet<>();
        for (String k : new String[] {"pear", "fig", "apple", "kiwi", "date", "plum", "lime"}) s.add(k);
        System.out.println("strings " + s);
        s.remove("kiwi");
        s.remove("pear");
        System.out.println("strings removed " + s);
        s.add("kiwi");
        System.out.println("strings again " + s);

        Set<Integer> i = new HashSet<>();
        for (int k : new int[] {0, 1, 2, 15, 16, 17, -1, -16, -17, Integer.MIN_VALUE, Integer.MAX_VALUE, 65536}) i.add(k);
        System.out.println("ints " + i);
        i.remove(-1);
        i.remove(Integer.MAX_VALUE);
        i.remove(0);
        System.out.println("ints removed " + i);

        Set<Key> own = new HashSet<>();
        own.add(new Key(1, "a"));
        own.add(new Key(17, "b"));
        own.add(new Key(33, "c"));
        own.add(new Key(1, "d"));
        own.add(new Key(5, "e"));
        System.out.println("own " + own);
        System.out.println("own check " + own.contains(new Key(17, "b")) + " " + own.remove(new Key(1, "a")) + " " + own);

        Set<Integer> c16 = new HashSet<>(16);
        Set<Integer> c32 = new HashSet<>(32);
        Set<Integer> c16lf = new HashSet<>(16, 0.5f);
        int[] keys = {1, 16, 2, 18, 3, 19, 4, 20, 5, 21};
        for (int k : keys) {
            c16.add(k);
            c32.add(k);
            c16lf.add(k);
        }
        System.out.println("cap16 " + c16);
        System.out.println("cap32 " + c32);
        System.out.println("cap16lf " + c16lf);

        Set<String> stringsSmall = new HashSet<>(4, 0.75f);
        for (int k = 1; k <= 12; k++) stringsSmall.add("w" + k);
        System.out.println("strings small " + stringsSmall);
        stringsSmall.remove("w2");
        stringsSmall.remove("w9");
        System.out.println("strings small removed " + stringsSmall);

        List<String> many = new ArrayList<>();
        for (int k = 0; k < 20; k++) many.add("u" + k);
        for (int k = 0; k < 900; k++) many.add("u" + (k % 4));
        Set<String> fromList = new HashSet<>(many);
        System.out.println("fromList " + fromList.size() + " " + fromList);
        List<Integer> manyInts = new ArrayList<>();
        for (int k = 0; k < 900; k++) manyInts.add(k % 5);
        for (int k = 0; k < 20; k++) manyInts.add(k * 100);
        Set<Integer> fromListInts = new HashSet<>(manyInts);
        System.out.println("fromListInts " + fromListInts.size() + " " + fromListInts);

        HashSet<Integer> newSet = HashSet.newHashSet(8);
        for (int k : new int[] {9, 2, 7, 4, 1}) newSet.add(k);
        System.out.println("newHashSet " + newSet + " " + newSet.size());
        newSet.remove(7);
        newSet.add(17);
        System.out.println("newHashSet changed " + newSet);

        Set<String> copy = new HashSet<>(s);
        copy.add("extra");
        copy.remove("fig");
        System.out.println("copy " + copy + " orig " + s);
    }
}
