// Argument indexes: %n$ picks one argument and %< repeats the last one.
class FormatIndexes {
    public static void main(String[] args) {
        System.out.println(String.format("%1$s %2$s %1$s", "left", "right"));
        System.out.println(String.format("%2$d then %1$d", 10, 20));
        System.out.println(String.format("%s %<s %s %<s", "a", "b", "c"));
        System.out.println(String.format("%2$s %s %s", "a", "b", "c"));
        System.out.println(String.format("%s %2$s %s", "a", "b", "c"));
        System.out.println(String.format("%1$s %3$s %s %<s", "a", "b", "c", "d"));
        System.out.println(String.format("%1$s %1$s %s %s %<s", "a", "b"));
        System.out.println(String.format("%2$8.3s|%1$,d|%<08d", 1234, "abcdef"));
        System.out.println(String.format("%2$+.2f %1$s %<s", "name", 12.5));
        System.out.println(String.format("%s %1$s %<s", "only"));
        System.out.println(String.format("%3$s-%3$s-%1$s", "a", "b", "c"));
        System.out.println(String.format("%s %<s %<s", "repeat"));
        System.out.println(String.format("%2$,-10d|%1$05d", 42, 1234567));
        System.out.println(String.format("%2$s %<s %<s", "a", "b"));
        System.out.println(String.format("%1$08.3f|%2$+10.2e", 3.14159, 12345.0));
        System.out.println(String.format("%3$5d %2$5d %1$5d", 1, 2, 3));
        System.out.println(String.format("%1$s %<s %2$s %<s", "x", "y"));
        System.out.println(String.format("%2$h %1$h", "one", "two"));
        System.out.println(String.format("%2$c%1$c", 'a', 'b'));
        System.out.println(String.format("%2$b %1$b", true, false));
    }
}
