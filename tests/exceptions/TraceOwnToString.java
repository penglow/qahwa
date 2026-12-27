/** JLS 11.3: an uncaught exception whose class overrides toString. */
class TraceOwnToString {
    static class Odd extends RuntimeException {
        final int code;
        Odd(int code, String msg) {
            super(msg);
            this.code = code;
        }
        public String toString() {
            return "Odd(" + code + "): " + getMessage();
        }
    }
    public static void main(String[] args) {
        Odd inner = new Odd(1, "inner problem");
        Odd outer = new Odd(2, "outer problem");
        outer.initCause(inner);
        System.out.println("before");
        throw outer;
    }
}
