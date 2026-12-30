public class ComboInterfaceDefaultInit {
    static final StringBuilder log = new StringBuilder();

    interface BaseI {
        int B = rec("BaseI", 1);
        default int baseVal() { return B; }
    }

    interface SubI extends BaseI {
        int S = rec("SubI", 2);
        default int subVal() { return S; }
    }

    interface StaticOnlyI {
        int K = rec("StaticOnlyI", 3);
        static int get() { return K; }
    }

    static class Parent implements SubI, StaticOnlyI {
        static int P = rec("Parent", 4);
    }

    static class Child extends Parent {
        static int C = rec("Child", 5);
    }

    interface FuncWithDef {
        int F = rec("FuncWithDef", 6);
        int run(int x);
        default int twice(int x) { return run(x) * 2; }
    }

    static int rec(String name, int val) {
        log.append(name).append(";");
        return val;
    }

    public static void main(String[] args) {
        log.append("start;");
        Class<?> ci = SubI.class;
        log.append("lit=").append(ci.isInterface()).append(";");
        System.out.println("C=" + Child.C);
        log.append("afterC;");
        FuncWithDef fn = x -> x + 1;
        log.append("afterLam;");
        System.out.println("fn=" + fn.twice(4));
        log.append("afterCall;");
        System.out.println("K=" + StaticOnlyI.K);
        System.out.println("log=" + log);
    }
}
