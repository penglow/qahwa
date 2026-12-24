// hashCode, equals, compareTo, substring and indexOf on many small strings.
public class StringCompare {
    public static void main(String[] args) {
        String[] words = new String[2000];
        int seed = 7;
        for (int i = 0; i < words.length; i++) {
            StringBuilder word = new StringBuilder("prefix-");
            for (int j = 0; j < 8; j++) {
                seed = seed * 1103515245 + 12345;
                word.append((char) ('a' + ((seed >>> 16) & 3)));
            }
            words[i] = word.toString();
        }
        long check = 0;
        for (int i = 0; i < words.length; i++) {
            for (int j = 0; j < 700; j++) {
                String a = words[i];
                String b = words[(i + j * 3) % words.length];
                if (a.equals(b)) check += 3;
                if (a.compareTo(b) < 0) check++;
            }
            String tail = words[i].substring(7);
            check = check * 31 + tail.hashCode() + words[i].indexOf("ab") + (tail + i).hashCode();
        }
        System.out.println(check);
    }
}
