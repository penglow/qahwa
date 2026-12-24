// Uses: TreeMap, descendingMap, navigation
import java.util.*;
public class TreeMapLeaderboard {
    public static void main(String[] args) {
        TreeMap<Integer, List<String>> board = new TreeMap<>();
        String[] players = {"amy", "ben", "cat", "dan", "eve", "fay"};
        int[] scores = {70, 90, 70, 55, 90, 82};
        for (int i = 0; i < players.length; i++) {
            board.computeIfAbsent(scores[i], k -> new ArrayList<>()).add(players[i]);
        }
        int rank = 1;
        for (var e : board.descendingMap().entrySet()) {
            System.out.println(rank + ". " + e.getKey() + " " + e.getValue());
            rank += e.getValue().size();
        }
        System.out.println(board.higherKey(70) + " " + board.lowerKey(55));
        System.out.println(board.tailMap(82, true));
        System.out.println(board.pollFirstEntry().getValue());
        board.remove(90);
        System.out.println(board + " " + board.size());
        System.out.println(board.containsKey(70) ? "has70" : "no70");
    }
}
