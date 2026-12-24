/**
 * The hole found by Amin and Tate (OOPSLA 2016): a null of type Proof<? super V> "proves" that
 * some type lies above V and below R, whatever V and R are. No raw type, no cast, no warning.
 * Written for this project after the shape in the paper. The witness type must be inferred from
 * the proof alone; inferring it from the proof and the value in one call is rejected by javac.
 */
class NullWitness<R> {
    class Proof<W extends R> {}

    class Step<W extends R> {
        R widen(W value) { return value; }
    }

    <W extends R> Step<W> open(Proof<W> proof) { return new Step<W>(); }

    <V> R pass(V value) {
        Proof<? super V> proof = null;
        return open(proof).widen(value);
    }

    /** The same hole with a bound: V erases to Object, but the parameter of widen erases to Number. */
    static class Bounded<R extends Number> {
        class Proof<W extends R> {}

        class Step<W extends R> {
            R widen(W value) { System.out.println("  widen ran"); return value; }
        }

        <W extends R> Step<W> open(Proof<W> proof) { return new Step<W>(); }

        <V> R pass(V value) {
            Proof<? super V> proof = null;
            return open(proof).widen(value);
        }
    }

    public static void main(String[] args) {
        Object loose = new NullWitness<String>().pass(7);
        System.out.println("as Object: " + loose);
        try {
            String strict = new NullWitness<String>().pass(7);
            System.out.println("as String: " + strict);
        } catch (ClassCastException e) {
            System.out.println("as String: ClassCastException in " + e.getStackTrace()[0].getMethodName());
        }
        try {
            Object bounded = new Bounded<Integer>().pass("text");
            System.out.println("bounded: " + bounded);
        } catch (ClassCastException e) {
            System.out.println("bounded: ClassCastException in " + e.getStackTrace()[0].getMethodName());
        }
    }
}
