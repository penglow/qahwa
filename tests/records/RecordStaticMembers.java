// Static members, static initializers and initialization order of record classes (JLS 8.10.2, 8.10.3).
class RecordStaticMembers {
    static StringBuilder log = new StringBuilder();

    static {
        log.append("outer-init ");
    }

    record Counter(int id) {
        static int next = 1;
        static int created = 0;

        static {
            log.append("counter-init ");
        }

        static final Counter ZERO = new Counter(0);

        Counter {
            created++;
            log.append("ctor(" + id + ") ");
        }

        static Counter make() {
            return new Counter(next++);
        }

        static int total() {
            return created;
        }
    }

    static class Lazy {
        static int value = compute();

        static int compute() {
            log.append("lazy-compute ");
            return 42;
        }
    }

    record Config(String name, int level) {
        static final String DEFAULT_NAME = "default";
        static final int DEFAULT_LEVEL = 1;
        static int changes = 0;

        static Config standard() {
            changes++;
            return new Config(DEFAULT_NAME, DEFAULT_LEVEL);
        }

        static Config named(String name) {
            changes++;
            return new Config(name, DEFAULT_LEVEL);
        }
    }

    record Holder(int x) {
        static int square(int v) {
            return v * v;
        }

        int squared() {
            return square(x);
        }
    }

    public static void main(String[] args) {
        System.out.println("start [" + log + "]");
        Counter first = Counter.make();
        System.out.println("after make [" + log + "]");
        System.out.println(first + " next=" + Counter.next + " created=" + Counter.created);
        Counter second = Counter.make();
        System.out.println(second + " total=" + Counter.total());
        System.out.println(Counter.ZERO + " created=" + Counter.created);
        System.out.println("before lazy [" + log + "]");
        System.out.println("lazy=" + Lazy.value);
        System.out.println("after lazy [" + log + "]");
        System.out.println("again lazy=" + Lazy.value);
        Config c1 = Config.standard();
        Config c2 = Config.named("custom");
        System.out.println(c1 + " " + c2 + " changes=" + Config.changes);
        System.out.println(c1.equals(new Config("default", 1)));
        System.out.println(c2.equals(c1));
        Holder h = new Holder(6);
        System.out.println(h + " squared=" + h.squared() + " static=" + Holder.square(7));
        System.out.println("end [" + log + "]");
        System.out.println(Counter.created + " " + Config.changes + " " + Lazy.value);
    }
}
