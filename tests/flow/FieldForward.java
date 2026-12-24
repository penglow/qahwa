// JLS: 6.3-310#1
// Tests: A method may use a static field declared later in the class.
class FieldForward {
    public static void main(String[] args) { System.out.println(later); }
    static int later = 42;
}
