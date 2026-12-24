// Characters of two units, and halves of them, in regular expressions.
class HalvesInPatterns {
    static void show(String s, String regex, int limit) {
        System.out.print(regex.length() + " " + limit + ": ");
        for (String x : s.split(regex, limit)) {
            for (int i = 0; i < x.length(); i++) System.out.print(Integer.toHexString(x.charAt(i)) + ".");
            System.out.print("|");
        }
        System.out.println();
    }

    static void show(String s, String regex) {
        show(s, regex, -1);
        show(s, regex, 0);
        show(s, regex, 2);
    }

    public static void main(String[] args) {
        String[] all = {
            "\\uD83D\\uDE00", "\\uDE00", "\\uD83D", "", "x*", "[\\uDE00]", "[\\uD83D\\uDE00]", "[\\uD83D\\uDE00-\\uD83D\\uDE05]", "😀", "[😀]", "(?=\\uDE00)", "(?!\\uDE00)", "(?<=\\uD83D)", "(?<!\\uD83D)", ".", "[^a]", "\\W", "\\D", "a\\uD83D", "\\uDE00|x*", "\uDE00", "\uD83D", "[\uDE00]", "\\uD83D\uDE00", "(?=.b)", "(?<=.b)", "(?<=.)", "\\b", "\\uD83D+", "\\uD83D\\uDE00+", "\\uDE00*", "[^\\uDE00]", "c\uD83D", "(?<!.)[^a]", "(?<!a)\\W", "(?<!.)\\D", "(?<=a)[^a]", "(?<!a)[\\S]", "(?<!.)."
        };
        for (String regex : all) {
            show("😀", regex);
            show("a😀b\uDE00c\uD83Dd😀", regex);
            show("", regex);
            show("\uDE00", regex);
            show("\uD83D\uD83D\uDE00\uDE00", regex);
        }
    }
}
