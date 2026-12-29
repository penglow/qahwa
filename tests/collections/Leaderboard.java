import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** A score table that keeps players sorted by score and name using `TreeMap` and `TreeSet`. */
class Leaderboard {
    static TreeMap<Integer, TreeSet<String>> board = new TreeMap<>();
    static TreeMap<String, Integer> scores = new TreeMap<>();

    static void put(String player, int score) {
        Integer old = scores.get(player);
        if (old != null) {
            TreeSet<String> bucket = board.get(old);
            bucket.remove(player);
            if (bucket.isEmpty()) board.remove(old);
        }
        scores.put(player, score);
        board.computeIfAbsent(score, key -> new TreeSet<>()).add(player);
    }

    static void remove(String player) {
        Integer old = scores.remove(player);
        if (old != null) {
            TreeSet<String> bucket = board.get(old);
            bucket.remove(player);
            if (bucket.isEmpty()) board.remove(old);
        }
    }

    static void print() {
        int place = 1;
        for (Map.Entry<Integer, TreeSet<String>> entry : board.descendingMap().entrySet()) {
            for (String player : entry.getValue()) {
                System.out.println(place + ". " + player + " " + entry.getKey());
                place++;
            }
        }
        System.out.println("top " + board.lastEntry() + " floor 55 " + board.floorEntry(55) + " ceiling 55 " + board.ceilingEntry(55));
    }

    public static void main(String[] args) {
        put("anna", 40);
        put("ben", 70);
        put("cara", 55);
        put("dan", 70);
        put("eve", 25);
        put("fay", 55);
        System.out.println("scores " + scores);
        print();

        put("anna", 65);
        remove("eve");
        put("ben", 55);
        System.out.println("after changes " + scores + " " + board);
        print();

        System.out.println("players " + scores.keySet() + " " + scores.size());
        System.out.println("top score " + board.lastKey() + " lowest " + board.firstKey());
        System.out.println("has 65? " + scores.containsValue(65) + " contains cara? " + scores.containsKey("cara"));
        remove("missing");
        board.headMap(60).clear();
        System.out.println("after clearing below 60 " + board + " " + scores);
    }
}
