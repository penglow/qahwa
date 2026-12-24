// Two-dimensional dynamic programming over int[][] and String.charAt.
public class CommonSubsequence {
    static int longest(String a, String b) {
        int[][] best = new int[a.length() + 1][b.length() + 1];
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) best[i][j] = best[i - 1][j - 1] + 1;
                else best[i][j] = Math.max(best[i - 1][j], best[i][j - 1]);
            }
        }
        return best[a.length()][b.length()];
    }

    static String letters(int length, int seed) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < length; i++) {
            seed = seed * 1103515245 + 12345;
            text.append((char) ('a' + ((seed >>> 16) & 7)));
        }
        return text.toString();
    }

    public static void main(String[] args) {
        int check = 0;
        for (int round = 0; round < 6; round++)
            check = check * 31 + longest(letters(1500, round + 1), letters(1500, round + 100));
        System.out.println(check);
    }
}
