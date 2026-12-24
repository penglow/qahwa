// Uses: custom unchecked exceptions, cause, stack unwinding, finally
public class ExceptionChain {
    static class BadInput extends RuntimeException {
        BadInput(String m, Throwable c) { super(m, c); }
    }
    static void deep(int n) {
        try {
            if (n == 0) throw new IllegalStateException("bottom");
            deep(n - 1);
        } finally {
            System.out.println("leaving " + n);
        }
    }
    static void wrap() {
        try {
            deep(3);
        } catch (IllegalStateException e) {
            throw new BadInput("wrapped", e);
        }
    }
    public static void main(String[] args) {
        try {
            wrap();
        } catch (BadInput e) {
            System.out.println(e.getMessage());
            System.out.println(e.getCause().getMessage());
            System.out.println(e);
        }
        System.out.println("end");
    }
}
