class RegexBadPattern {
    public static void main(String[] args) {
        try {
            System.out.println("a".matches("["));
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName());
        }
    }
}
