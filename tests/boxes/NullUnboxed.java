class NullUnboxed {
    static Integer value;
    public static void main(String[] args) {
        System.out.println("before");
        int x = value;
        System.out.println(x);
    }
}
