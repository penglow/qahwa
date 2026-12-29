// JLS 6.3.2.2: the pattern variable is not in scope in the else branch.
class BadElseScope {
    public static void main(String[] args) {
        Object o = "text";
        if (o instanceof String s) {
            System.out.println(s);
        } else {
            System.out.println(s);
        }
    }
}
