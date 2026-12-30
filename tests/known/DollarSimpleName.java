class DollarSimpleName {
    static class A$B { }
    public static void main(String[] args) {
        System.out.println(new A$B().getClass().getSimpleName());
    }
}
