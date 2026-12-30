public class RecordWithInterfaceDefaults {
    static final StringBuilder log = new StringBuilder();

    interface HasDefault {
        int SEED = initSeed();
        default String greet() { return "hi:" + SEED; }
        static int initSeed() {
            log.append("HasDefault.init;");
            return 9;
        }
    }

    interface NoDefault {
        int X = initX();
        static int initX() {
            log.append("NoDefault.init;");
            return 3;
        }
    }

    record WithBoth(int v) implements HasDefault, NoDefault {}
    record WithNoDef(int v) implements NoDefault {}

    public static void main(String[] args) {
        log.append("start;");
        WithNoDef w1 = new WithNoDef(1);
        log.append("afterW1;");
        WithBoth w2 = new WithBoth(2);
        log.append("afterW2;");
        System.out.println(w1 + " " + w2 + " " + w2.greet());
        System.out.println("X=" + NoDefault.X);
        System.out.println("log=" + log);
    }
}
