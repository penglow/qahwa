// JLS 16.2.9: a local is not definitely assigned after a switch without default.
class BadUnassignedAfterSwitch {
    enum Color { RED, GREEN }
    static int code(Color c) {
        int result;
        switch (c) {
            case RED -> result = 1;
            case GREEN -> result = 2;
        }
        return result;
    }
    public static void main(String[] args) {
        System.out.println(code(Color.GREEN));
    }
}
