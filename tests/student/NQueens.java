// Uses: recursion, backtracking, char 2D array
import java.util.*;
public class NQueens {
    static int solutions = 0;
    static void place(char[][] b, int row) {
        int n = b.length;
        if (row == n) {
            if (++solutions == 1) for (char[] r : b) System.out.println(new String(r));
            return;
        }
        for (int c = 0; c < n; c++) {
            if (safe(b, row, c)) {
                b[row][c] = 'Q';
                place(b, row + 1);
                b[row][c] = '.';
            }
        }
    }
    static boolean safe(char[][] b, int row, int c) {
        for (int i = 1; i <= row; i++) {
            if (b[row - i][c] == 'Q') return false;
            if (c - i >= 0 && b[row - i][c - i] == 'Q') return false;
            if (c + i < b.length && b[row - i][c + i] == 'Q') return false;
        }
        return true;
    }
    public static void main(String[] args) {
        char[][] board = new char[7][7];
        for (char[] r : board) Arrays.fill(r, '.');
        place(board, 0);
        System.out.println("solutions " + solutions);
    }
}
