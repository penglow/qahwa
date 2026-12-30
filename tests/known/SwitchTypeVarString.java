class SwitchTypeVarString {
    static <T extends String> int f(T t) {
        return switch (t) {
            default -> 0;
        };
    }
    public static void main(String[] args) {
        System.out.println(f("a"));
    }
}
