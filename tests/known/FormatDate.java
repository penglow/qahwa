class FormatDate {
    public static void main(String[] args) {
        System.out.println(String.format("%tY", new java.util.Date(0)));
        System.out.println(String.format("%tB", new java.util.Date(0)));
    }
}
