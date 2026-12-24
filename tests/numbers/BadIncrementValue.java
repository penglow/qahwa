// JLS: 15.14.2-120
// Tests: ++ on a value
public class BadIncrementValue {
    public static void main(String[] args) {
        int i = 1; (i + 1)++;
    }
}
