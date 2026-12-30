/** JLS 15.13.3, 15.27.4: method references and lambdas with abrupt receivers and bridge casts. */
import java.util.function.Consumer;
import java.util.function.IntSupplier;

class MethodRefsLambdas {
    static class Word {
        final String text;
        Word(String text) { this.text = text; }
        int length() { return text.length(); }
    }

    static Word makeWord() { throw new IllegalStateException("receiver"); }

    // jls: 15.13.3-200#2
    static void nullReceiverThrows() {
        Word w = null;
        try {
            IntSupplier f = w::length;
            System.out.println("created " + f.getAsInt());
        } catch (NullPointerException e) {
            System.out.println("null receiver " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.13.3-200#3
    static void receiverAbrupt() {
        try {
            IntSupplier f = makeWord()::length;
            System.out.println("created " + f.getAsInt());
        } catch (IllegalStateException e) {
            System.out.println("receiver " + e.getMessage());
        }
    }

    // jls: 15.13.3-300-B.2
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void methodReferenceBridgeCast() {
        Consumer<String> c = System.out::println;
        c.accept("hello");
        Consumer raw = c;
        try {
            raw.accept(Integer.valueOf(1));
            System.out.println("not cast");
        } catch (ClassCastException e) {
            System.out.println("reference " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.27.4-300-B.2
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void lambdaBridgeCast() {
        Consumer<String> c = s -> System.out.println("body " + s.length());
        c.accept("hi");
        Consumer raw = c;
        try {
            raw.accept(Integer.valueOf(1));
            System.out.println("not cast");
        } catch (ClassCastException e) {
            System.out.println("lambda " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        nullReceiverThrows();
        receiverAbrupt();
        methodReferenceBridgeCast();
        lambdaBridgeCast();
    }
}
