import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class MazePath {
    enum Direction {
        NORTH(-1, 0, '^'),
        EAST(0, 1, '>'),
        SOUTH(1, 0, 'v'),
        WEST(0, -1, '<');

        final int dRow;
        final int dCol;
        final char marker;

        Direction(int dRow, int dCol, char marker) {
            this.dRow = dRow;
            this.dCol = dCol;
            this.marker = marker;
        }

        Direction turnRight() {
            return values()[(ordinal() + 1) % values().length];
        }

        Direction opposite() {
            return values()[(ordinal() + 2) % values().length];
        }

        String arrow() {
            return Character.toString(marker);
        }
    }

    record Cell(int row, int col) implements Comparable<Cell> {
        Cell {
            if (row < 0 || col < 0) {
                throw new IllegalArgumentException("negative cell");
            }
        }

        Cell step(Direction direction) {
            return new Cell(row + direction.dRow, col + direction.dCol);
        }

        boolean inside(int rows, int cols) {
            return row >= 0 && row < rows && col >= 0 && col < cols;
        }

        @Override
        public int compareTo(Cell other) {
            int byRow = Integer.compare(row, other.row);
            return byRow != 0 ? byRow : Integer.compare(col, other.col);
        }

        @Override
        public String toString() {
            return "(" + row + "," + col + ")";
        }
    }

    record SearchResult(boolean found, List<Cell> path, int visited, int explored) {
        String render() {
            if (!found) {
                return "no path after exploring " + explored + " cells";
            }
            return "path of " + (path.size() - 1) + " steps through " + path.size() + " cells, explored "
                    + explored + ", visited " + visited;
        }
    }

    static char[][] parse(String text) {
        List<String> lines = text.lines().filter(line -> !line.isBlank()).toList();
        int rows = lines.size();
        int cols = lines.get(0).length();
        char[][] grid = new char[rows][cols];
        for (int r = 0; r < rows; r++) {
            if (lines.get(r).length() != cols) {
                throw new IllegalArgumentException("row " + r + " has wrong width");
            }
            grid[r] = lines.get(r).toCharArray();
        }
        return grid;
    }

    static Cell find(char[][] grid, char target) {
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length; c++) {
                if (grid[r][c] == target) {
                    return new Cell(r, c);
                }
            }
        }
        throw new IllegalArgumentException("marker " + target + " not found");
    }

    static SearchResult search(char[][] grid, Cell start, Cell goal) {
        int rows = grid.length;
        int cols = grid[0].length;
        ArrayDeque<Cell> queue = new ArrayDeque<>();
        Set<Cell> seen = new TreeSet<>();
        Map<Cell, Cell> parent = new LinkedHashMap<>();
        queue.addLast(start);
        seen.add(start);
        parent.put(start, null);
        int explored = 0;
        while (!queue.isEmpty()) {
            Cell current = queue.pollFirst();
            explored++;
            if (current.equals(goal)) {
                List<Cell> path = new ArrayList<>();
                Cell cursor = current;
                while (cursor != null) {
                    path.add(cursor);
                    cursor = parent.get(cursor);
                }
                Collections.reverse(path);
                return new SearchResult(true, path, seen.size(), explored);
            }
            for (Direction direction : Direction.values()) {
                Cell next = current.step(direction);
                if (!next.inside(rows, cols) || grid[next.row()][next.col()] == '#') {
                    continue;
                }
                if (seen.add(next)) {
                    parent.put(next, current);
                    queue.addLast(next);
                }
            }
        }
        return new SearchResult(false, List.of(), seen.size(), explored);
    }

    static String pathString(List<Cell> path) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < path.size(); i++) {
            Cell a = path.get(i - 1);
            Cell b = path.get(i);
            for (Direction direction : Direction.values()) {
                if (a.step(direction).equals(b)) {
                    sb.append(direction.marker);
                }
            }
        }
        return sb.toString();
    }

    static void printOverlay(char[][] grid, List<Cell> path) {
        char[][] copy = new char[grid.length][];
        for (int r = 0; r < grid.length; r++) {
            copy[r] = grid[r].clone();
        }
        for (Cell cell : path) {
            if (copy[cell.row()][cell.col()] == '.') {
                copy[cell.row()][cell.col()] = '*';
            }
        }
        for (char[] row : copy) {
            System.out.println(new String(row));
        }
    }

    public static void main(String[] args) {
        String maze = """
                ############
                #S.........#
                #.####.###.#
                #....#.#...#
                ####.#.#.#.#
                #....#...#.#
                #.######.#.#
                #........#E#
                ############""";
        char[][] grid = parse(maze);
        Cell start = find(grid, 'S');
        Cell goal = find(grid, 'E');
        System.out.println("maze " + grid.length + "x" + grid[0].length + ", start=" + start + " goal=" + goal);
        System.out.println("directions: " + List.of(Direction.values()));
        for (Direction direction : Direction.values()) {
            System.out.println("  " + direction + " arrow=" + direction.arrow() + " right=" + direction.turnRight()
                    + " opposite=" + direction.opposite());
        }
        SearchResult result = search(grid, start, goal);
        System.out.println(result.render());
        if (result.found()) {
            System.out.println("moves: " + pathString(result.path()));
            System.out.println("cells: " + result.path());
            printOverlay(grid, result.path());
        }
        int open = 0;
        for (char[] row : grid) {
            for (char ch : row) {
                if (ch != '#') {
                    open++;
                }
            }
        }
        System.out.println("open cells: " + open + " of " + (grid.length * grid[0].length));
        try {
            parse("##\n###");
        } catch (IllegalArgumentException e) {
            System.out.println("bad maze: " + e.getMessage());
        }
        try {
            new Cell(-1, 2);
        } catch (IllegalArgumentException e) {
            System.out.println("bad cell: " + e.getMessage());
        }
        SearchResult blocked = search(parse("###\n#S#\n#E#\n###"), new Cell(1, 1), new Cell(2, 1));
        System.out.println("blocked: " + blocked.render());
        Direction chosen = Direction.valueOf("EAST");
        System.out.println("chosen " + chosen + " ordinal=" + chosen.ordinal() + " compare="
                + chosen.compareTo(Direction.WEST));
    }
}
