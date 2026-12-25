class NullOuter {
    class In { }
    static NullOuter none() { return null; }
    public static void main(String[] args) {
        System.out.println("before");
        Object o =
            none().
            new In();
    }
}
