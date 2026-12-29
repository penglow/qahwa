class BuilderChanges {
    public static void main(String[] args) {
        for (String text : new String[]{"abcdef", "abc\u0301ef"}) {
            for (int i = 0; i <= 6; i++) {
                StringBuilder b = new StringBuilder(text);
                int length = i;
                System.out.println(b.chars().peek(c -> {
                    if (c == 'b') b.setLength(length);
                }).sum());
            }
        }
    }
}
