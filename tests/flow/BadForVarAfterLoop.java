// JLS: 6.3-530
// Tests: A for-loop variable is not in scope after the loop.
class BadForVarAfterLoop {
    public static void main(String[] args) {
        for (int i = 0; i < 1; i++) { }
        System.out.println(i);
    }
}
