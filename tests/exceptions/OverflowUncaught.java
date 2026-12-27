/** A full stack that nobody catches: every `finally` still runs. */
class OverflowUncaught {
    static int fin;
    static int f(int n) {
        try {
            return f(n + 1) + 1;
        } finally {
            fin++;
        }
    }
    public static void main(String[] args) {
        try {
            f(0);
        } finally {
            System.out.println(fin > 1000);
        }
    }
}
