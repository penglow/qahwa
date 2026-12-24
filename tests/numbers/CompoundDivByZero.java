// JLS: 15.26.2-300-C#2, 15.17.2-210#3
// Tests: compound division by zero leaves the variable unchanged
public class CompoundDivByZero {
    static int x;
    public static void main(String[] args) {
        x = 9;
        x /= 0;
    }
}
