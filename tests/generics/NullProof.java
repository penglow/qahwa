/** The hole of Amin and Tate: any value gets any type without a warning, and the check comes at its use. */
class NullProof {
    static class Has<R, W extends R> { }
    static class Step<R, W extends R> { R widen(W value) { return value; } }
    static class Turn<R> {
        <W extends R> Step<R, W> open(Has<R, W> proof) { return new Step<R, W>(); }
        <V> R pass(V value) { Has<R, ? super V> proof = null; return open(proof).widen(value); }
    }
    static class NumberStep<R extends Number, W extends R> { R widen(W value) { System.out.println("widen ran"); return value; } }
    static class NumberTurn<R extends Number> {
        <W extends R> NumberStep<R, W> open(Has<R, W> proof) { return new NumberStep<R, W>(); }
        <V> R pass(V value) { Has<R, ? super V> proof = null; return open(proof).widen(value); }
    }
    public static void main(String[] args) {
        Object o = new Turn<String>().pass(7);
        System.out.println(o);
        Number n = new NumberTurn<Number>().pass(8);
        System.out.println(n);
        Object bounded = new NumberTurn<Integer>().pass("text");
        System.out.println("not here");
    }
}
