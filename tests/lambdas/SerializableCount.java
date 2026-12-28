public class SerializableCount {
    public static void main(String[] a) {
        Runnable r = (Runnable & java.io.Serializable) () -> {};
        Runnable q = () -> { throw new RuntimeException("x"); };
        q.run();
    }
}
