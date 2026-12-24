// The condition of `a ? 1 : 2` can fail, and its line must be the same whether or not a jump is used.
class ChoiceOfConstants {
    static int zero = 0;

    public static void main(String[] args) {
        int x = 1 / zero == 1
            ? 1
            : 2;
        System.out.println(x);
    }
}
