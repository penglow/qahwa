class WrongValueArgument {
    static class Box<T> { T v; }
    static <T> T id(T t) { System.out.println("id ran"); return t; }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        Box<String> s = new Box<>();
        ((Box) s).v = 1;
        id(s.v);
    }
}
