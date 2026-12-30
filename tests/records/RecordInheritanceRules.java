// Legal oddities around records that look wrong but compile (JLS 8.10, 8.1.1, 14.30).
class RecordInheritanceRules {
    static class T { }

    record R<T>(T value) {
        record Inner(int x) { }

        class Member {
            int read() {
                return x();
            }

            int x() {
                return 3;
            }
        }

        int x() {
            return 4;
        }
    }

    record CycA(CycB b) { }

    record CycB(CycA a) { }

    record Node(String name, Node next) { }

    record Names(int record, int var, int yield, int when, int permits, int module) {
        public int record() {
            return record + 1;
        }

        static int record(int v) {
            return v * 2;
        }
    }

    record Empty() { }

    record Varargs(int... values) { }

    record WithAnonymous(int base) {
        Runnable make() {
            return new Runnable() {
                public void run() {
                    System.out.println("base " + base);
                }
            };
        }
    }

    static class Record { }

    interface I {
        default int x() {
            return 9;
        }
    }

    record DefaultBeaten(int x) implements I { }

    record Bounded<T extends Comparable<T>>(T value) { }

    public static void main(String[] args) {
        T plain = new T();
        R<String> r = new R<>("value");
        R<String>.Member member = r.new Member();
        R.Inner inner = new R.Inner(5);
        System.out.println(plain.getClass().getSimpleName() + " " + r + " " + member.read() + " " + member.x());
        System.out.println(inner + " " + r.value());
        CycA a = new CycA(null);
        CycB b = new CycB(a);
        CycA full = new CycA(b);
        System.out.println(a + " " + b);
        System.out.println(full.b().a().equals(a));
        Node n = new Node("first", null);
        System.out.println(n + " " + n.name());
        Names names = new Names(1, 2, 3, 4, 5, 6);
        System.out.println(names + " " + names.record() + " " + Names.record(7));
        names.record();
        int record = 10;
        int var = 20;
        int yield = 30;
        System.out.println(record + var + yield);
        System.out.println(new Empty() + " " + new Varargs(1, 2).values().length);
        new WithAnonymous(8).make().run();
        Record rec = new Record();
        System.out.println(rec.getClass().getSimpleName());
        DefaultBeaten d = new DefaultBeaten(11);
        I i = d;
        System.out.println(d.x() + " " + i.x() + " " + d);
        Bounded<String> bound = new Bounded<>("z");
        Bounded<Integer> number = new Bounded<>(3);
        System.out.println(bound.value().compareTo("a") + " " + number.value().compareTo(1));
        System.out.println(r.equals(new R<>("value")) + " " + (r.hashCode() == new R<>("value").hashCode()));
        record Local(int a) { }
        System.out.println(new Local(1) + " " + (new Local(1) instanceof Local(int localA) && localA == 1));
        System.out.println(new R<>(new Empty()) instanceof R(Empty()));
        Object nullInner = new R<Empty>(null);
        System.out.println(nullInner instanceof R(Empty()));
    }
}
