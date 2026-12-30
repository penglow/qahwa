/** JLS 5.1.5, 5.1.10, 5.2, 5.3, 15.12.4.5: conversions and generic erasure checks. */
import java.util.ArrayList;
import java.util.List;

class Conversions {
    static class Box<T> {
        Object value;
        Box(Object value) { this.value = value; }
        @SuppressWarnings("unchecked")
        T get() { return (T) value; }
    }

    static class Base<T> {
        void put(T t) { System.out.println("base " + t); }
    }

    static class StringBase extends Base<String> {
        @Override void put(String s) { System.out.println("string " + s.length()); }
    }

    static void showString(String s) { System.out.println("show " + s); }
    static void takeInt(int x) { System.out.println("take " + x); }

    static void caught(String label, Throwable t) {
        System.out.println(label + ": " + t.getClass().getSimpleName());
    }

    // jls: 5.1.5-200#1
    static void wideningReferenceNeverThrows() {
        String s = "text";
        CharSequence cs = s;
        Object o = cs;
        Object array = new int[2];
        Object plain = new Object();
        System.out.println(cs.length() + " " + (o == s) + " " + (array instanceof int[]) + " " + (plain != null));
    }

    // jls: 5.1.10-400
    static void captureConversionNeverThrows() {
        List<String> names = new ArrayList<>();
        names.add("a");
        List<?> wild = names;
        Object first = wild.get(0);
        System.out.println("capture: " + first);
    }

    // jls: 5.2-500-A
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void assignmentCastFails() {
        Box raw = new Box(Integer.valueOf(1));
        Box<String> box = raw;
        try { String s = box.get(); System.out.println(s); } catch (ClassCastException e) { caught("assignment", e); }
    }

    // jls: 5.2-500-C
    static void assignmentUnboxingNull() {
        Integer box = null;
        try { int x = box; System.out.println(x); } catch (NullPointerException e) { caught("unboxing", e); }
    }

    // jls: 5.2-500-D
    static void assignmentArrayStore() {
        Object[] array = new String[1];
        try { array[0] = new Object(); System.out.println("stored"); } catch (ArrayStoreException e) { caught("store", e); }
    }

    // jls: 5.3-500-A
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void invocationCastFails() {
        Box raw = new Box(Integer.valueOf(1));
        Box<String> box = raw;
        try { showString(box.get()); } catch (ClassCastException e) { caught("invocation", e); }
    }

    // jls: 5.3-500-C
    static void invocationUnboxingNull() {
        try { takeInt((Integer) null); } catch (NullPointerException e) { caught("unboxing", e); }
    }

    // jls: 15.12.4.5-130
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void bridgeCastFails() {
        Base raw = new StringBase();
        raw.put("ok");
        try { raw.put(Integer.valueOf(1)); } catch (ClassCastException e) { caught("bridge", e); }
    }

    public static void main(String[] args) {
        wideningReferenceNeverThrows();
        captureConversionNeverThrows();
        assignmentCastFails();
        assignmentUnboxingNull();
        assignmentArrayStore();
        invocationCastFails();
        invocationUnboxingNull();
        bridgeCastFails();
    }
}
