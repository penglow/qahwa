// JLS: 12.1.4-120-A#1
// Tests: main with a String array is chosen over main with no parameters.
class MainPrefersArgs {
    static void main() { System.out.println(1); }
    static void main(String[] args) { System.out.println(2); }
}
