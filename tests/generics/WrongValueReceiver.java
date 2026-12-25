class WrongValueReceiver {
    static class Box<T> { T v; }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        Box<String> s = new Box<>();
        ((Box) s).v = 1;
        s.v += "x";
        System.out.println(s.v);
        ((Box) s).v = 2;
        System.out.println(s.v.hashCode());
    }
}
