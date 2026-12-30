class RegexReplaceGroup {
    public static void main(String[] args) {
        System.out.println("ab".replaceAll("(a)(b)", "$2$1"));
        System.out.println("ab".replaceFirst("(a)", "$1$1"));
    }
}
