/** JLS 14.20.1, 11.3: try, several catch clauses, first match wins, catch parameter reassigned. */
class TryCatch {
    static class Called {
        void run(int k) {
            if (k == 0) throw new IllegalStateException("state");
            if (k < 0) throw new IllegalArgumentException("arg");
            System.out.println("called " + k + " " + (20 / k));
        }
    }

    static String order(int k) {
        try {
            new Called().run(k);
            return "normal";
        } catch (IllegalStateException e) {
            return "ISE " + e.getMessage();
        } catch (IllegalArgumentException e) {
            return "IAE " + e.getMessage();
        } catch (ArithmeticException e) {
            return "AE " + e.getMessage();
        } catch (RuntimeException e) {
            return "RE " + e.getMessage();
        }
    }

    public static void main(String[] args) {
        try {
            System.out.println("start");
            int r = 10 / 2;
            System.out.println("r=" + r);
        } catch (ArithmeticException e) {
            System.out.println("not here");
        }
        System.out.println(order(0));
        System.out.println(order(-1));
        System.out.println(order(1));
        System.out.println(order(2));
        for (int k = 0; k < 3; k++) {
            try {
                if (k == 0) throw new IllegalStateException("s" + k);
                if (k == 1) throw new IllegalArgumentException("a" + k);
                System.out.println("no throw " + k);
            } catch (IllegalArgumentException e) {
                System.out.println("caught IAE " + e.getMessage());
            } catch (IllegalStateException e) {
                System.out.println("caught ISE " + e.getMessage());
            }
        }
        try {
            throw new java.io.FileNotFoundException("missing");
        } catch (java.io.IOException e) {
            System.out.println("IO " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        try {
            throw new IllegalStateException("sub");
        } catch (RuntimeException e) {
            System.out.println("RE catches ISE " + e.getMessage());
        }
        try {
            throw new AssertionError("err");
        } catch (Exception e) {
            System.out.println("wrong branch");
        } catch (Throwable t) {
            System.out.println("Throwable " + t.getClass().getSimpleName() + " " + t.getMessage());
        }
        String got = "";
        try {
            throw new IllegalArgumentException("first");
        } catch (IllegalArgumentException e) {
            System.out.println("before " + e.getMessage());
            e = new IllegalArgumentException("second");
            got = e.getMessage();
        }
        System.out.println("after " + got);
        try {
            try {
                throw new RuntimeException("inner");
            } catch (RuntimeException e) {
                System.out.println("inner catch " + e.getMessage());
                throw new IllegalStateException("from catch");
            }
        } catch (IllegalStateException e) {
            System.out.println("outer catch " + e.getMessage());
        }
        int n = 0;
        try {
            n = 5;
        } catch (RuntimeException e) {
            n = 99;
        }
        System.out.println("n=" + n);
        try {
            new Called().run(1);
        } catch (RuntimeException e) {
            System.out.println("never");
        }
        try {
            new Called().run(-5);
        } catch (IllegalArgumentException e) {
            System.out.println("from call " + e.getMessage());
        }
    }
}
