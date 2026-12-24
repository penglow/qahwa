// HashMap<String, Integer>: counting words cut out of a text.
import java.util.HashMap;
import java.util.Map;

public class WordCount {
    public static void main(String[] args) {
        StringBuilder text = new StringBuilder();
        int seed = 11;
        for (int i = 0; i < 40_000; i++) {
            seed = seed * 1103515245 + 12345;
            text.append("w").append((seed >>> 16) % 3000).append(' ');
        }
        String all = text.toString();
        long check = 0;
        for (int round = 0; round < 8; round++) {
            Map<String, Integer> counts = new HashMap<>();
            int start = 0;
            for (int i = 0; i < all.length(); i++) {
                if (all.charAt(i) != ' ') continue;
                String word = all.substring(start, i);
                start = i + 1;
                if (counts.containsKey(word)) counts.put(word, counts.get(word) + 1);
                else counts.put(word, 1);
            }
            for (Map.Entry<String, Integer> entry : counts.entrySet())
                check = check * 31 + entry.getKey().hashCode() * entry.getValue();
        }
        System.out.println(check);
    }
}
