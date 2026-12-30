// JLS 8.9: a local enum is static and cannot capture a local variable.
class BadLocalCapture {
    static void run() {
        int limit = 3;
        enum Local {
            X, Y;
            int capped() {
                return Math.min(limit, 2);
            }
        }
        System.out.println(Local.X.capped());
    }
    public static void main(String[] args) {
        run();
    }
}
