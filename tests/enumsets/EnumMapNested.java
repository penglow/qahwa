import java.util.*;

class EnumMapNested {
    enum Row { TOP, MIDDLE, BOTTOM }
    enum Col { LEFT, RIGHT }

    public static void main(String[] args) {
        EnumMap<Row, EnumMap<Col, Integer>> grid = new EnumMap<>(Row.class);
        for (Row r : Row.values()) {
            grid.put(r, new EnumMap<>(Col.class));
            for (Col c : Col.values()) grid.get(r).put(c, r.ordinal() * 10 + c.ordinal());
        }
        System.out.println("grid " + grid);
        System.out.println("cell " + grid.get(Row.MIDDLE).get(Col.RIGHT));
        grid.computeIfAbsent(Row.TOP, r -> new EnumMap<>(Col.class)).merge(Col.LEFT, 5, Integer::sum);
        System.out.println("merged " + grid.get(Row.TOP));
        EnumMap<Row, EnumMap<Col, Integer>> copy = new EnumMap<>(grid);
        copy.get(Row.TOP).put(Col.LEFT, 100);
        System.out.println("shallow " + grid.get(Row.TOP).get(Col.LEFT) + " " + copy.get(Row.TOP).get(Col.LEFT) + " eq " + copy.equals(grid));
        EnumMap<Row, EnumMap<Col, Integer>> empty = new EnumMap<>(Row.class);
        for (Row r : Row.values()) empty.put(r, new EnumMap<>(Col.class));
        System.out.println("empty " + empty + " eq " + empty.equals(grid));
        System.out.println("entries " + grid.entrySet());
        for (Map.Entry<Row, EnumMap<Col, Integer>> e : grid.entrySet()) {
            System.out.println("row " + e.getKey() + " " + e.getValue() + " sum "
                    + e.getValue().values().stream().mapToInt(Integer::intValue).sum());
        }
        EnumMap<Row, EnumMap<Col, Integer>> computed = new EnumMap<>(Row.class);
        for (Row r : Row.values()) {
            for (Col c : Col.values()) {
                computed.computeIfAbsent(r, x -> new EnumMap<>(Col.class)).merge(c, r.ordinal() + c.ordinal() + 1, Integer::sum);
            }
        }
        System.out.println("computed " + computed);
        EnumMap<Row, EnumMap<Col, Integer>> totals = new EnumMap<>(Row.class);
        for (Row r : Row.values()) {
            EnumMap<Col, Integer> line = new EnumMap<>(Col.class);
            for (Col c : Col.values()) line.put(c, computed.get(r).get(c) * 2);
            totals.put(r, line);
        }
        System.out.println("totals " + totals);
        EnumMap<Row, Integer> flat = new EnumMap<>(Row.class);
        for (Row r : Row.values()) {
            int sum = 0;
            for (int v : computed.get(r).values()) sum += v;
            flat.put(r, sum);
        }
        System.out.println("flat " + flat);
        Map<Row, ? extends Map<Col, Integer>> asMap = grid;
        System.out.println("asMap " + asMap.equals(grid) + " " + (asMap.hashCode() == grid.hashCode()));
        EnumMap<Row, Integer> nullValues = new EnumMap<>(Row.class);
        nullValues.put(Row.TOP, null);
        nullValues.put(Row.BOTTOM, 3);
        System.out.println("nulls " + nullValues + " " + nullValues.getOrDefault(Row.TOP, 9) + " " + nullValues.values());
    }
}
