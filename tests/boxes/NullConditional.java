class NullConditional {
    static Integer find(boolean b) { return b ? 1 : null; }
    public static void main(String[] args) {
        System.out.println(find(true));
        System.out.println(find(false));
        Integer x = args.length == 0 ? find(false) : 0;
        System.out.println(x);
    }
}
