// Uses: 2D arrays, ArrayDeque, BFS
import java.util.*;
public class BfsGrid {
    public static void main(String[] args) {
        String[] map = {"S..#....", ".#.#.##.", ".#...#..", ".####.#.", "......#E"};
        int h = map.length, w = map[0].length();
        int[][] dist = new int[h][w];
        for (int[] row : dist) Arrays.fill(row, -1);
        Deque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{0, 0});
        dist[0][0] = 0;
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : dirs) {
                int r = c[0] + d[0], k = c[1] + d[1];
                if (r < 0 || k < 0 || r >= h || k >= w) continue;
                if (map[r].charAt(k) == '#' || dist[r][k] >= 0) continue;
                dist[r][k] = dist[c[0]][c[1]] + 1;
                q.add(new int[]{r, k});
            }
        }
        for (int[] row : dist) System.out.println(Arrays.toString(row));
        System.out.println("answer " + dist[h - 1][w - 1]);
    }
}
