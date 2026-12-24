/** JLS 15.26.1: an element gets the result of a static method that is called with the name of its class. */
class StoreCall {
    static int[] log = new int[3];
    int count;

    static int next(int[] a) {
        a[0]++;
        return a[0] * 10;
    }

    public static void main(String[] args) {
        int[][] best = new int[2][3];
        for (int j = 1; j < 3; j++) best[1][j] = Math.max(best[0][j], best[1][j - 1] + j);
        System.out.println(best[1][1] + " " + best[1][2]);
        int[] a = {1, 2, 3};
        a[a[0]] = StoreCall.next(a);
        System.out.println(a[0] + " " + a[1] + " " + a[2]);
        StoreCall s = new StoreCall();
        s.count = Math.abs(-4);
        a[2] = Integer.MAX_VALUE;
        StoreCall.log[1] = Math.min(s.count, StoreCall.log.length);
        System.out.println(s.count + " " + a[2] + " " + log[1]);
    }
}
