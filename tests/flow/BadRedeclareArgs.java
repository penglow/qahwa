// JLS: 6.4-200
// Tests: A loop body cannot redeclare the args parameter.
class BadRedeclareArgs {
    public static void main(String[] args) {
        while (true) {
            int args = 1;
        }
    }
}
