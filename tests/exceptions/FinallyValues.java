/** JLS 14.17, 14.20.2: values of return expressions are fixed before finally; order of evaluation. */
class FinallyValues {
    static int x = 7;
    static int a() {
        int x = 1;
        try {
            return x;
        } finally {
            x = 2;
            System.out.println("a finally x=" + x);
        }
    }
    static long b() {
        long x = 10L;
        try {
            return x;
        } finally {
            x = 20L;
            System.out.println("b finally x=" + x);
        }
    }
    static double c() {
        double x = 1.5;
        try {
            return x;
        } finally {
            x = 9.5;
            System.out.println("c finally x=" + x);
        }
    }
    static int fieldCase() {
        try {
            return x;
        } finally {
            x = 70;
            System.out.println("field finally x=" + x);
        }
    }
    static StringBuilder d() {
        StringBuilder s = new StringBuilder("ab");
        try {
            return s;
        } finally {
            s.append("cd");
            s = new StringBuilder("other");
            System.out.println("d finally " + s);
        }
    }
    static int[] e() {
        int[] arr = {1, 2};
        try {
            return arr;
        } finally {
            arr[0] = 9;
            arr = new int[]{5};
            System.out.println("e finally " + arr[0]);
        }
    }
    static int f(String tag) {
        System.out.println("f(" + tag + ")");
        return tag.length();
    }
    static int g() {
        try {
            return f("g");
        } finally {
            System.out.println("g finally");
        }
    }
    static int post() {
        int i = 0;
        try {
            return i++;
        } finally {
            System.out.println("post finally i=" + i);
        }
    }
    static int pre() {
        int i = 0;
        try {
            return ++i;
        } finally {
            System.out.println("pre finally i=" + i);
        }
    }
    static int nested() {
        int v = 1;
        try {
            System.out.println("n1");
            try {
                System.out.println("n2");
                try {
                    System.out.println("n3");
                    return v;
                } finally {
                    v = 4;
                    System.out.println("f3 v=" + v);
                }
            } finally {
                v = 3;
                System.out.println("f2 v=" + v);
            }
        } finally {
            v = 2;
            System.out.println("f1 v=" + v);
        }
    }
    static String call(String s) {
        System.out.println("call " + s);
        return s;
    }
    static String nestedCalls() {
        try {
            return "A" + call("one") + call("two");
        } finally {
            System.out.println("nf finally " + call("fin"));
        }
    }
    static int catchReturn() {
        int v = 5;
        try {
            throw new IllegalStateException("x");
        } catch (IllegalStateException ex) {
            return v;
        } finally {
            v = 6;
            System.out.println("catchReturn finally v=" + v);
        }
    }
    public static void main(String[] args) {
        System.out.println("a=" + a());
        System.out.println("b=" + b());
        System.out.println("c=" + c());
        System.out.println("fieldCase=" + fieldCase() + " x=" + x);
        System.out.println("d=" + d());
        System.out.println("e0=" + e()[0]);
        System.out.println("g=" + g());
        System.out.println("post=" + post());
        System.out.println("pre=" + pre());
        System.out.println("nested=" + nested());
        System.out.println("nestedCalls=" + nestedCalls());
        System.out.println("catchReturn=" + catchReturn());
    }
}
