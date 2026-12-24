class Line51 {
    static int z;

    static int t() {
        int x =
            true ? 1 / z : 2;
        return x;
    }

    public static void main(String[] args) {
        System.out.println(t());
    }
}
