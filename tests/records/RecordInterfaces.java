// Records and interfaces: accessors implement interface methods, defaults lose to accessors (JLS 8.10.3).
class RecordInterfaces {
    interface Named {
        String name();

        default String greeting() {
            return "hello " + name();
        }
    }

    interface Sized {
        int size();

        default int twice() {
            return size() * 2;
        }
    }

    interface Tagged {
        default String tag() {
            return "tagged";
        }
    }

    interface OtherTagged {
        default String tag() {
            return "other";
        }
    }

    interface Labeled {
        CharSequence label();
    }

    interface Risky {
        int value() throws Exception;
    }

    interface Scored {
        int score();

        static String grade(int score) {
            return score >= 10 ? "high" : "low";
        }
    }
    record Person(String name) implements Named { }
    record Bag(int size) implements Sized { }
    record Both(int size, String tag) implements Sized, Tagged, OtherTagged { }
    record Label(String label) implements Labeled { }
    record Safe(int value) implements Risky { }
    record Explicit(int score) implements Scored {
        public int score() {
            return score + 1;
        }

        public String toString() {
            return "Explicit[" + score + "]";
        }
    }
    record Point(int x, int y) implements Comparable<Point> {
        public int compareTo(Point other) {
            int c = Integer.compare(x, other.x);
            return c != 0 ? c : Integer.compare(y, other.y);
        }
    }
    record Derived(int value) implements Risky {
        public int value() {
            return value * 2;
        }
    }

    public static void main(String[] args) {
        Person p = new Person("alpha");
        System.out.println(p.name() + " " + p.greeting() + " " + p + " " + p.equals(new Person("alpha")) + " " + (p.hashCode() == "alpha".hashCode()));
        Bag b = new Bag(4);
        System.out.println(b.size() + " " + b.twice() + " " + b + " " + b.equals(new Bag(4)) + " " + (b.hashCode() == 4));
        Both both = new Both(3, "mine");
        System.out.println(both.size() + " " + both.twice() + " " + both.tag());
        System.out.println(both.equals(new Both(3, "mine")) + " " + (both.hashCode() == new Both(3, "mine").hashCode()));
        System.out.println(both instanceof Both(int size, String tag) ? size + tag.length() : -1);
        Tagged asTagged = both;
        OtherTagged asOther = both;
        System.out.println(asTagged.tag() + " " + asOther.tag());
        Label l = new Label("long");
        System.out.println(l.label().length() + " " + l);
        Safe s = new Safe(8);
        Risky r = s;
        try {
            System.out.println(r.value() + " " + s);
        } catch (Exception e) {
            System.out.println("unexpected " + e);
        }
        Explicit e = new Explicit(5);
        Scored sc = e;
        System.out.println(sc.score() + " " + Scored.grade(sc.score()) + " " + e);
        Point a = new Point(1, 2);
        Point c = new Point(1, 3);
        System.out.println(a.compareTo(c) + " " + c.compareTo(a) + " " + a.compareTo(new Point(1, 2)));
        Derived d = new Derived(3);
        System.out.println(d.value() + " " + d.equals(new Derived(3)) + " " + (d.hashCode() == new Derived(3).hashCode()));
        Named named = new Named() {
            public String name() {
                return "anonymous";
            }
        };
        System.out.println(named.greeting());
    }
}
