class WrongBox {
    public static void main(String[] args) {
        Object o = 1;
        int x = (int) o;
        System.out.println(x);
        long y = (long) o;
        System.out.println(y);
    }
}
