// JLS: 14.11.3-200-C-A#1, 14.11.3-200-C-B#1
// Tests: Arrow switch statements do not fall through and may match nothing.
class SwitchArrowStatement {
    static int r;
    static void f(char c) {
        switch (c) {
            case 'a', 'b' -> r += 1;
            case 'c' -> { r += 10; break; }
            case 'd' -> { }
        }
        System.out.println(r);
    }
    public static void main(String[] args) { f('a'); f('b'); f('c'); f('d'); f('z'); }
}
