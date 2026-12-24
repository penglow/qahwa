// JLS: 12.1.4-120-B#1, 12.1.4-120-B#2
// Tests: A package-access static main with no parameters is run.
class MainNoArgs {
    static void main() { System.out.println(3); }
}
