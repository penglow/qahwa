// All sizes are worked out before one of them is found to be negative.
class NegativeSize {
    static int say(int n) { System.out.println("size " + n); return n; }

    public static void main(String[] args) {
        int[][] a = new int[say(-2)][say(3)];
    }
}
