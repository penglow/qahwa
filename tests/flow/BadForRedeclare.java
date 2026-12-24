// JLS: 6.4-210
// Tests: A for initializer cannot redeclare a local in scope.
class BadForRedeclare {
    public static void main(String[] args) {
        int i = 1;
        for (int i = 0; i < 2; i++) { }
    }
}
