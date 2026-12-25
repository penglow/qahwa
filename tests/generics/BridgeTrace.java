/** The line of a bridge in a stack trace is the line of its class. */
class BridgeTrace {
    interface Work<T> { int run(T t); }

    static class Divide
            implements Work<Integer> {

        public int run(Integer x) {
            return 10 / x;
        }
    }
    static <T> int go(Work<T> w, T t) {
        return w.run(t);
    }
    public static void main(String[] args) {
        System.out.println(go(new Divide(), 5));
        System.out.println(go(new Divide(), 0));
    }
}
