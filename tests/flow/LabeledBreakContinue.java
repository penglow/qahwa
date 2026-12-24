// JLS: 14.15-300#1, 14.16-300#1, 14.7-310#1
// Tests: Labeled break and continue act on the outer loop.
class LabeledBreakContinue {
    public static void main(String[] args) {
        int sum = 0;
        outer: for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 6; j++) {
                if (j > i) continue outer;
                if (i == 4) break outer;
                sum += 10 * i + j;
            }
        }
        System.out.println(sum);
    }
}
