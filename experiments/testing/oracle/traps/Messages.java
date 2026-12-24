class Messages {
    String name;
    static int[] numbers;
    static Messages make() { return null; }

    static void attempt(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        String local = null;
        int[][] grid = new int[2][];
        Object text = "text";
        // jls: 15.12.4.4-200-B#2
        try { local.length(); } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        // jls: 15.10.4-100-C
        try { grid[1][0]++; } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        try { make().name = ""; } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        attempt(() -> System.out.println(numbers.length));
        // jls: 15.10.2-100-B-B#2
        attempt(() -> System.out.println(new int[3][-1].length));
        attempt(() -> { int[] three = new int[3]; three[5] = 1; });
        attempt(() -> System.out.println((Integer) text));
        attempt(() -> System.out.println("abc".charAt(9)));
        // jls: 10.5-110
        attempt(() -> { Object[] a = new String[1]; a[0] = 1; });
        attempt(() -> System.out.println("abc".substring(2, 1)));
        attempt(() -> System.out.println(Integer.parseInt("12x")));
    }
}
