// JLS: 15.19-210
// Tests: floating shift count
public class BadShiftCountFloat {
    public static void main(String[] args) {
        System.out.println(1 << 2.0f);
    }
}
