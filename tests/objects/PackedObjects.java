import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Objects whose first field is an int, in a program that never asks for an identity hash.
public class PackedObjects {
    record Point(int x, int y) { }
    record One(int only) { }
    record Mixed(int n, String s, long l, double d, byte b) { }

    static abstract class Shape {
        int id = 7;
        protected String name;

        Shape(String name) {
            this.name = name;
        }
        public abstract int hashCode();
        public boolean equals(Object o) {
            return o instanceof Shape s && s.id == id && s.name.equals(name);
        }
    }
    static class Square extends Shape implements Cloneable {
        int side;
        int[] more = {1, 2};

        Square(int side) {
            super("square");
            this.side = side;
            id += side;
        }
        public int hashCode() {
            return id * 31 + side;
        }
        Square copy() throws CloneNotSupportedException {
            return (Square) clone();
        }
    }
    static class Big extends Square {
        long big = 1L << 40;

        Big() {
            super(3);
        }
        public int hashCode() {
            return super.hashCode() + (int) (big >> 38);
        }
    }
    // Without a hashCode of its own: only compared.
    static class Plain {
        int n;

        Plain(int n) {
            this.n = n;
        }
    }
    static class Empty {
        public int hashCode() {
            return 5;
        }
    }
    static class Below extends Empty {
        int n = -1;
        int m = 2;
    }

    public static void main(String[] args) throws Exception {
        Point p = new Point(0, -5);
        System.out.println(p + " " + p.hashCode() + " " + p.equals(new Point(0, -5)) + " " + new One(Integer.MIN_VALUE) + " " + new One(3).hashCode());
        System.out.println(new Mixed(1, "a", 2L, 3.5, (byte) -4));
        Square s = new Square(4), t = s.copy();
        t.side++;
        t.id = 0;
        System.out.println(s.id + " " + s.side + " " + s.name + " " + t.id + " " + t.side + " " + t.name + " " + (s.more == t.more) + " " + s.hashCode() + " " + t.hashCode());
        Shape b = new Big();
        b.id -= 20;
        System.out.println(b.id + " " + b.name + " " + ((Big) b).big + " " + b.hashCode() + " " + b.equals(s));
        Plain x = new Plain(9), y = new Plain(9);
        System.out.println(x.n + y.n + " " + x.equals(y) + " " + x.equals(x));
        Below e = new Below();
        System.out.println(e.n + " " + e.m + " " + e.hashCode());

        Set<Object> set = new HashSet<>();
        for (int i = -300; i < 300; i++) {
            set.add(i);
            set.add(new Point(i % 7, i % 3));
            set.add((long) i);
        }
        System.out.println(set.size() + " " + set.contains(-300) + " " + set.contains(new Point(6, 2)) + " " + set.contains(300));
        Integer a = 1000, c = 1000, d = 100, f = 100;
        System.out.println(a.equals(c) + " " + (d == f) + " " + a.hashCode() + " " + a.compareTo(d) + " " + (a + d));
        Map<List<Integer>, Integer> lists = new HashMap<>();
        for (int i = 0; i < 5; i++) {
            List<Integer> list = new ArrayList<>(List.of(i, i + 1000));
            list.add(-i);
            lists.merge(list, i, Integer::sum);
            lists.merge(new ArrayList<>(list), i, Integer::sum);
        }
        System.out.println(lists);
        ArrayList<Integer> first = new ArrayList<>(List.of(1, 2, 3));
        Object second = first.clone();
        first.add(4);
        System.out.println(first + " " + second + " " + second.hashCode());
    }
}
