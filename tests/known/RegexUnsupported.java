class RegexUnsupported {
    public static void main(String[] args) {
        System.out.println("a".matches("\\h"));
        System.out.println("a".matches("\\R"));
        System.out.println("a".matches("\\x{61}"));
        System.out.println("a".matches("(?<n>a)"));
        System.out.println("a".matches("(?>a)"));
    }
}
