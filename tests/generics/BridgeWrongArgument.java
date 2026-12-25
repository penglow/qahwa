class BridgeWrongArgument {
    interface Work<T> { int run(T t); }
    static class Length implements Work<String> {
        public int run(String s) { System.out.println("run"); return s.length(); }
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        Work w = new Length();
        System.out.println(w.run("abc"));
        System.out.println(w.run(null == args ? "x" : (Object) 5));
    }
}
