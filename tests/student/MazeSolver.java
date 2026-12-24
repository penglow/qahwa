// Uses: recursion, 2D char array, DFS
public class MazeSolver {
    static char[][] g;
    static int calls = 0;
    static boolean solve(int r, int c) {
        calls++;
        if (r < 0 || c < 0 || r >= g.length || c >= g[r].length) return false;
        if (g[r][c] == 'E') return true;
        if (g[r][c] != ' ') return false;
        g[r][c] = '.';
        if (solve(r + 1, c) || solve(r, c + 1) || solve(r - 1, c) || solve(r, c - 1)) return true;
        g[r][c] = 'x';
        return false;
    }
    public static void main(String[] args) {
        String[] rows = {"  # ##", "# #   ", "    # ", " ## # ", "   # E"};
        g = new char[rows.length][];
        for (int i = 0; i < rows.length; i++) g[i] = rows[i].toCharArray();
        boolean ok = solve(0, 0);
        for (char[] row : g) System.out.println("|" + String.valueOf(row) + "|");
        System.out.println(ok + " " + calls);
    }
}
