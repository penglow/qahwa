// JLS 14.22: an enum switch statement without a default can complete normally.
class BadMissingReturn {
    enum Color { RED, GREEN }
    static int code(Color c) {
        switch (c) {
            case RED -> { return 1; }
            case GREEN -> { return 2; }
        }
    }
    public static void main(String[] args) {
        System.out.println(code(Color.RED));
    }
}
