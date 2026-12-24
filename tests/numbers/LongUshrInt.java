class LongUshrInt {
    static int pick(int x) {
        switch (x) {
            case (int) (4L >>> 2):
                return 9;
            default:
                return 0;
        }
    }

    public static void main(String[] a) {
        System.out.println(pick(1));
    }
}
