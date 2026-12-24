// JLS: 3.10.4-300#2
// Tests: supplementary character in a char literal
public class BadCharSupplementary {
    public static void main(String[] args) {
        System.out.println('\ud83d\ude00');
    }
}
