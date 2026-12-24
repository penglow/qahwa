// JLS: 12.1.4-110-B
// Tests: An overload of main with an int parameter is not chosen.
class MainOtherOverload {
    static void main(int n) { System.out.println(n); }
    static void main() { main(4); }
}
