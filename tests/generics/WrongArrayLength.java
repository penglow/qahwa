class WrongArrayLength {
    static class Row<T> { T[] all; @SuppressWarnings("unchecked") Row() { all = (T[]) new Object[2]; } int size() { return all.length; } }
    static int say() { System.out.println("say"); return 0; }
    public static void main(String[] args) {
        Row<String> r = new Row<>();
        System.out.println(r.size());
        r.all[say()] = "x";
    }
}
