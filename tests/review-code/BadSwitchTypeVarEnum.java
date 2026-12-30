public class BadSwitchTypeVarEnum {
    enum E { A, B }
    static <T extends E> int f(T t) {
        return switch (t) {
            case E.A -> 1;
            case E.B -> 2;
        };
    }
    public static void main(String[] args) {
        System.out.println(f(E.A));
    }
}
