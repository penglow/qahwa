class NullCondition {
    static Boolean done() { return null; }
    public static void main(String[] args) {
        if (done()) System.out.println("done");
    }
}
