// JLS: 15.15.1-210#1, 15.15.1-210#2
// Tests: ++ on a final variable
public class BadPreIncrementFinal {
    public static void main(String[] args) {
        final int i = 1; ++i;
    }
}
