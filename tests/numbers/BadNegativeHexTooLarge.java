class BadNegativeHexTooLarge {
    public static void main(String[] a) {
        int x = -0x1FFFFFFFF;
        System.out.println(x);
    }
}
