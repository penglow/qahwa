/** An uncaught exception when a null functional interface variable is called. */
class NullLambda {
    interface Sink { void put(String s); }
    static void send(Sink sink, String value) {
        sink.put(value);
    }
    public static void main(String[] args) {
        Sink ok = s -> System.out.println("ok " + s);
        ok.put("one");
        Sink none = null;
        send(none, "two");
    }
}
