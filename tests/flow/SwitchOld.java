// JLS: 14.11.3-200-C-D#1, 14.11.3-300-A, 14.11.2-100
// Tests: Old switch statements fall through, group labels and place default anywhere.
class SwitchOld {
    static void f(int n) {
        int r = 0;
        switch (n) {
            case 1: r += 1;
            case 2: r += 2; break;
            default: r += 100;
            case 3: case 4: r += 4; break;
            case 5, 6: r += 8;
        }
        System.out.println(r);
    }
    public static void main(String[] args) { for (int i = 0; i < 8; i++) f(i); }
}
