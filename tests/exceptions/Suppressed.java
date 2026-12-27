/** JLS 11.3: suppressed exceptions, their order, and the errors of addSuppressed. */
class Suppressed {
    public static void main(String[] args) {
        Exception main = new Exception("main");
        System.out.println("empty=" + main.getSuppressed().length);
        Exception s1 = new IllegalStateException("s1");
        Exception s2 = new IllegalArgumentException("s2");
        Exception s3 = new RuntimeException("s3");
        main.addSuppressed(s1);
        main.addSuppressed(s2);
        main.addSuppressed(s1);
        Throwable[] sup = main.getSuppressed();
        System.out.println("len=" + sup.length);
        for (int i = 0; i < sup.length; i++) {
            System.out.println(i + ": " + sup[i].getClass().getSimpleName() + " " + sup[i].getMessage()
                    + " same=" + (sup[i] == (i == 1 ? s2 : s1)));
        }
        // the returned array is a copy
        sup[0] = s3;
        System.out.println("after array change len=" + main.getSuppressed().length + " first=" + main.getSuppressed()[0].getMessage());
        // null and self are rejected with their own messages
        Exception other = new Exception("other");
        try {
            other.addSuppressed(null);
        } catch (NullPointerException e) {
            System.out.println("null: " + e.getClass().getName() + " " + e.getMessage());
        }
        try {
            other.addSuppressed(other);
        } catch (IllegalArgumentException e) {
            System.out.println("self: " + e.getClass().getName() + " " + e.getMessage());
        }
        System.out.println("other suppressed=" + other.getSuppressed().length);
        // suppressed on an Error and a cause may also be suppressed
        Error err = new Error("err");
        Exception cause = new Exception("cause");
        err.initCause(cause);
        err.addSuppressed(cause);
        err.addSuppressed(s2);
        System.out.println("err len=" + err.getSuppressed().length + " " + err.getSuppressed()[0].getMessage() + " " + err.getSuppressed()[1].getMessage());
        // suppressed of a Throwable with no message
        Throwable t = new Throwable();
        t.addSuppressed(new Throwable("inner"));
        System.out.println("t null msg=" + (t.getMessage() == null) + " sup=" + t.getSuppressed()[0].getMessage());
        // adding the same suppressed exception twice is allowed
        Exception dup = new Exception("dup");
        dup.addSuppressed(s3);
        dup.addSuppressed(s3);
        System.out.println("dup len=" + dup.getSuppressed().length + " same=" + (dup.getSuppressed()[0] == dup.getSuppressed()[1]));
        // getSuppressed array of Throwable type; print class names in order
        StringBuilder sb = new StringBuilder();
        for (Throwable x : main.getSuppressed()) {
            sb.append(x.getMessage()).append(',');
        }
        System.out.println("order=" + sb);
    }
}
