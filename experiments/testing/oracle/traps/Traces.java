import java.util.List;

class Traces {
    static void inner(int depth) {
        if (depth == 0) throw new IllegalStateException("deep");
        inner(depth - 1);
    }

    static void outer() {
        try {
            inner(2);
        } catch (IllegalStateException e) {
            RuntimeException wrapped = new RuntimeException("wrapped", e);
            wrapped.addSuppressed(new ArithmeticException("side"));
            throw wrapped;
        }
    }

    public static void main(String[] args) {
        try {
            outer();
        } catch (RuntimeException e) {
            e.printStackTrace();
            e.printStackTrace(System.out);
            System.out.println(e.getStackTrace().length + " " + e.getCause().getStackTrace().length);
        }
        List.of(1, 2).forEach(x -> {
            if (x == 2) outer();
        });
    }
}
