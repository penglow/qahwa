import java.util.Arrays;

// A `]` right after `[` stands for itself, and looking back can have a loop in it.
class PatternBrackets {
    static void split(String s, String by) {
        try {
            System.out.println(by + " " + Arrays.toString(s.split(by)));
        } catch (RuntimeException e) {
            System.out.println(by + " refused");
        }
    }
    public static void main(String[] args) {
        String s = "a]b[c^d-aab";
        for (String by : new String[] {"[]a]", "[^]a]", "[]]", "[^]]", "[]-a]", "[]\\[]", "[]", "[^]", "(?<=a+)", "(?<!a*)b", "(?<=a{1,})", "(?<=(a|b+)c)", "(?<=a{1,2})", "(?<=a?)b", "(?<=a)b+", "(?=a+)"})
            split(s, by);
    }
}
