class Text {
    public static void main(String[] args) {
        System.out.print('\ud83d');
        System.out.println('\ude00');
        System.out.println("é \ud83d alone, naïve 日本 " + (char) 0);
        System.out.printf("%.2f %,d%n", 1234.5, 1234567);
        System.out.print("no newline, high half last \ud83d");
    }
}
