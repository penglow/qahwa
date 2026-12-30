public class RecordLocalAndAnon {
    static Object makeLocal(int x, String s) {
        record L(int x, String s) {
            String fmt() { return x + ":" + s; }
        }
        L l = new L(x, s);
        System.out.println("name=" + l.getClass().getName()
            + " simple=" + l.getClass().getSimpleName()
            + " isRec=" + l.getClass().isRecord()
            + " isAnon=" + l.getClass().isAnonymousClass()
            + " ts=" + l);
        return l;
    }

    public static void main(String[] args) {
        Object a = makeLocal(1, "one");
        Object b = makeLocal(1, "one");
        System.out.println("eq=" + a.equals(b) + " h=" + (a.hashCode() == b.hashCode()));

        Runnable r = new Runnable() {
            record InAnon(int k) {}
            public void run() {
                InAnon ia = new InAnon(9);
                System.out.println("anonRec=" + ia + " simple=" + ia.getClass().getSimpleName() + " isRec=" + ia.getClass().isRecord());
                int v = switch (ia) {
                    case InAnon(int k) -> k * 2;
                };
                System.out.println("anonSw=" + v);
            }
        };
        r.run();

        int res = switch ((Object) "x") {
            case String s -> {
                record InSwitch(String s) {}
                yield new InSwitch(s).toString().length();
            }
            default -> 0;
        };
        System.out.println("inSwLen=" + res);
    }
}
