// Printing int, long and double.
public class PrintNumbers {
    public static void main(String[] args) {
        long state = 1;
        for (int i = 0; i < 20_000; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            System.out.println(i);
            System.out.println(state);
            System.out.println(state / 1e6);
        }
    }
}
