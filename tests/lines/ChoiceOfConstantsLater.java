// The failure comes after a choice between two constants on lines of their own.
class ChoiceOfConstantsLater {
    static int zero = 0;

    public static void main(String[] args) {
        int x = (zero == 1
            ? 1
            : 2)
            / zero;
        System.out.println(x);
    }
}
