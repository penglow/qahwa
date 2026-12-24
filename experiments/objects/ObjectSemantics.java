class ObjectSemantics {
    interface Sink<T> {
        void put(T value);
    }

    static final class StringSink implements Sink<String> {
        String value;

        public void put(String next) {
            value = next;
        }
    }

    interface Source {
        Object get();
    }

    static final class StringSource implements Source {
        public String get() {
            return "covariant";
        }
    }

    static class Stack<T> {
        @SuppressWarnings("unchecked")
        T[] items = (T[]) new Object[2];
    }

    @SafeVarargs
    static <T> T[] pair(T... items) {
        return items;
    }

    static <T> T[] indirect(T a, T b) {
        return pair(a, b);
    }

    static String message(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            return failure.toString();
        }
        throw new AssertionError("Expected an exception");
    }

    static void require(boolean value) {
        if (!value) throw new AssertionError();
    }

    static void throwsExactly(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            require(failure.getClass() == type);
            return;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    @SuppressWarnings({"rawtypes", "unchecked", "removal", "deprecation"})
    public static void main(String[] args) {
        StringSink sink = new StringSink();
        Sink raw = sink;
        raw.put("ok");
        throwsExactly(ClassCastException.class, () -> raw.put(42));
        require(sink.value.equals("ok"));

        Integer a = 127, b = 127, missing = null;
        require(a == b);
        require(new Integer(127) != a);
        throwsExactly(NullPointerException.class, () -> { int ignored = missing; });

        Object[] dst = new String[] {"old", "after", "tail"};
        dst[2] = null;
        throwsExactly(ArrayStoreException.class, () -> dst[1] = 42);
        require(dst[1].equals("after") && dst[2] == null);
        throwsExactly(ArrayStoreException.class,
                () -> System.arraycopy(new Object[] {"copied", 42, "unused"}, 0, dst, 0, 3));
        require(dst[0].equals("copied") && dst[1].equals("after") && dst[2] == null);

        Object ints = new int[1][1];
        require(ints instanceof Object[] && ints instanceof Cloneable[] && !(ints instanceof Object[][]));
        require((Sink<?>) null == null);
        throwsExactly(ClassCastException.class, () -> { Sink<?> ignored = (Sink<?>) (Object) "wrong"; });

        String text = new String(new char[] {'A', 0xD83D, 0xDE00, 0xD800});
        require(text.length() == 4 && text.charAt(1) == 0xD83D && text.charAt(3) == 0xD800);
        require(text.codePointAt(1) == 0x1F600 && text.codePointAt(3) == 0xD800);
        int hash = 0;
        for (char c : text.toCharArray()) hash = hash * 31 + c;
        require(hash == text.hashCode());
        require(new String("ab") != "ab" && new String("ab").intern() == "a" + "b");
        throwsExactly(StringIndexOutOfBoundsException.class, () -> text.charAt(-1));

        // Overriding with a narrower return type also needs a bridge.
        Source source = new StringSource();
        require(source.get().equals("covariant"));

        // Boxes of every kind share instances in the same range.
        Integer low = -128, low2 = -128, high = 128, high2 = 128, under = -129, under2 = -129;
        Long l1 = 127L, l2 = 127L, l3 = 128L, l4 = 128L;
        Short s1 = 127, s2 = 127, s3 = 128, s4 = 128;
        Character c1 = 127, c2 = 127, c3 = 128, c4 = 128;
        require(low == low2 && high != high2 && under != under2 && high.equals(high2));
        require(l1 == l2 && l3 != l4 && s1 == s2 && s3 != s4 && c1 == c2 && c3 != c4);

        // An erased T[] is an Object[]. It fails only where a caller expects the real type.
        Stack<String> stack = new Stack<>();
        throwsExactly(ClassCastException.class, () -> { String[] items = stack.items; });
        System.out.println(message(() -> { String[] items = indirect("a", "b"); }));

        // The index is checked before the element type, and interface element types are checked too.
        Object[] one = new Integer[1];
        throwsExactly(ArrayIndexOutOfBoundsException.class, () -> one[1] = "x");
        Comparable[] comparables = new Integer[1];
        throwsExactly(ArrayStoreException.class, () -> comparables[0] = "x");
        throwsExactly(ArrayStoreException.class, () -> one[0] += "x");
        System.out.println(message(() -> one[0] = "x"));
        System.out.println(message(() -> System.arraycopy(new Object[] {"x"}, 0, one, 0, 1)));
        System.out.println(message(() -> System.arraycopy(new int[1], 0, one, 0, 1)));

        // Concatenation makes a new string unless the whole expression is constant.
        final String constant = "a";
        String variable = "a", none = null;
        require(constant + "b" == "ab" && variable + "b" != "ab" && (none + "b").equals("nullb"));
        System.out.println("Verified erased bridge, boxing, covariance, partial arraycopy, casts and UTF-16.");
    }
}
