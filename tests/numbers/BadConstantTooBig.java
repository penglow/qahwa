// JLS: 5.2-100
// Tests: constant 128 does not fit byte
public class BadConstantTooBig {
    public static void main(String[] args) {
        byte b = 128;
    }
}
