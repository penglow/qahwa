// JLS: 14.15-300#2, 14.22-300-G-B
// Tests: break leaves a labeled block or if that is not a loop.
class LabeledBlockBreak {
    public static void main(String[] args) {
        int x = 0;
        b: { x = 1; if (x == 1) break b; x = 2; }
        System.out.println(x);
        c: if (x == 1) { x = 3; break c; }
        System.out.println(x);
    }
}
