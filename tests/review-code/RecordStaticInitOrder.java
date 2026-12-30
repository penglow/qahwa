public class RecordStaticInitOrder {
    static final StringBuilder log = new StringBuilder();

    record R(int x) {
        static final int CONST = 77;
        static final String DYN = initDyn();
        static {
            log.append("R.static(").append(DYN).append(");");
        }
        R {
            log.append("R.compact(").append(x).append(");");
        }
        R(int a, int b) {
            this(a + b);
            log.append("R.alt(").append(a).append(",").append(b).append(");");
        }
        static String initDyn() {
            log.append("initDyn;");
            return "ok";
        }
    }

    record OnlyConst(int x) {
        static final int K = 5;
        static { log.append("OnlyConst.static;"); }
    }

    public static void main(String[] args) {
        log.append("s1;");
        System.out.println("CONST=" + R.CONST);
        System.out.println("K=" + OnlyConst.K);
        log.append("s2;");
        System.out.println("cls=" + R.class.getSimpleName() + " isRec=" + R.class.isRecord());
        log.append("s3;");
        R r = new R(3, 4);
        System.out.println("r=" + r);
        System.out.println("DYN=" + R.DYN);
        System.out.println("log=" + log);
    }
}
