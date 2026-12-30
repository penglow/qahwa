// Member, local and nested records; implicitly static; cyclic record types (JLS 8.10, 14.3).
class RecordNesting {
    int outer = 100;

    record Member(int x) { }

    static class InClass {
        record Inner(String s) { }

        static class Deeper {
            record Deepest(int d) { }
        }
    }

    record OuterRecord(int x) {
        record NestedRecord(int y) {
            int sum(OuterRecord o) {
                return o.x + y;
            }
        }

        class InnerClass {
            int twice() {
                return x * 2;
            }
        }

        Runnable task() {
            return new Runnable() {
                public void run() {
                    System.out.println("anon sees " + x);
                }
            };
        }
    }

    interface Holder {
        record Small(int x) { }
    }

    record Node(String name, Node next) { }

    record Left(int n, Right r) { }

    record Right(int n, Left l) { }

    static void localOnes() {
        record Local(int a, String b) {
            String joined() {
                return a + ":" + b;
            }
        }
        Local l = new Local(3, "local");
        System.out.println(l + " " + l.joined());
        {
            record InBlock(int z) { }
            System.out.println(new InBlock(4));
        }
        class LocalClass {
            void show() {
                record InMethod(String s) { }
                System.out.println(new InMethod("method"));
            }
        }
        new LocalClass().show();
    }

    public static void main(String[] args) {
        RecordNesting n = new RecordNesting();
        Member m = new Member(1);
        InClass.Inner i = new InClass.Inner("inner");
        InClass.Deeper.Deepest d = new InClass.Deeper.Deepest(2);
        OuterRecord o = new OuterRecord(10);
        OuterRecord.NestedRecord nr = new OuterRecord.NestedRecord(5);
        Holder.Small small = new Holder.Small(7);
        System.out.println(m + " " + i + " " + d + " " + o + " " + nr + " " + small);
        System.out.println(m.getClass().getSimpleName() + " " + i.getClass().getSimpleName());
        System.out.println(m.getClass().getName());
        System.out.println(i.getClass().getName());
        System.out.println(nr.sum(o) + " " + o.new InnerClass().twice());
        o.task().run();
        Node tail = new Node("tail", null);
        Node head = new Node("head", tail);
        System.out.println(head.name() + " -> " + head.next().name() + " -> " + head.next().next());
        Left l = new Left(1, null);
        Right r = new Right(2, l);
        System.out.println(new Left(1, r));
        System.out.println(l.equals(new Left(1, null)));
        localOnes();
        System.out.println(new Node("a", null).equals(new Node("a", null)));
        System.out.println(new Node("b", null) + " " + new Node("b", null).hashCode());
        System.out.println(new RecordNesting().outer);
    }
}
