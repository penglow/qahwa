/** JLS 15.12.4.5: erased signatures of generic functional interfaces implemented by lambdas. */
class Bridges {
    interface Sink<T> { void put(T t); }
    interface Source<T> { T get(); }
    interface StringSink extends Sink<String> { }
    interface NumSink<T extends Number> { void put(T t); }
    interface IntNumSink extends NumSink<Integer> { }
    interface Pair<A, B> { String join(A a, B b); }
    interface Boxed<T> { void put(T t); default void putTwice(T t) { put(t); put(t); } }

    static void show(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + " ok");
        } catch (RuntimeException e) {
            System.out.println(label + " " + e.getClass().getName());
        }
    }
    static void sendRaw(Sink sink, Object value) { sink.put(value); }

    public static void main(String[] args) {
        Sink<String> s = x -> System.out.println("put " + x);
        s.put("direct");
        Sink raw = s;
        raw.put("raw ok");
        show("raw int", () -> raw.put(Integer.valueOf(1)));
        StringSink ss = x -> System.out.println("ss " + x);
        Sink raw2 = ss;
        raw2.put("sub ok");
        show("sub int", () -> raw2.put(Integer.valueOf(2)));
        IntNumSink ins = x -> System.out.println("ins " + (x + 1));
        ins.put(5);
        NumSink rawNum = ins;
        rawNum.put(Integer.valueOf(6));
        show("num double", () -> rawNum.put(1.5));
        show("intnum long", () -> ((NumSink) ins).put(9L));
        Pair<String, Integer> p = (a, b) -> a + ":" + b;
        Pair rawP = p;
        System.out.println(rawP.join("k", 3));
        show("pair int", () -> rawP.join(Integer.valueOf(1), "z"));
        show("pair str", () -> rawP.join("k", "z"));
        Boxed<String> b = x -> System.out.println("b " + x);
        Boxed rawB = b;
        rawB.putTwice("t");
        show("boxed int", () -> rawB.putTwice(Integer.valueOf(3)));
        Sink<String> asSuper = ss;
        asSuper.put("super");
        show("super raw int", () -> ((Sink) asSuper).put(Long.valueOf(4)));
        Source<String> src = () -> "value";
        Source rawSrc = src;
        Object got = rawSrc.get();
        System.out.println(got + " " + (got instanceof String));
        sendRaw(s, "sent");
        show("send int", () -> sendRaw(s, Integer.valueOf(5)));
        StringSink narrowed = ss;
        narrowed.put("narrow");
        show("narrow via sink", () -> ((Sink) narrowed).put(Double.valueOf(1.0)));
    }
}
