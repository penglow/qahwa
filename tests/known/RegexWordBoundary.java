class RegexWordBoundary {
    public static void main(String[] args) {
        String r = "e\u0301".replaceAll("\\b", "|");
        for (int i = 0; i < r.length(); i++) System.out.print((int) r.charAt(i) + " ");
        System.out.println();
    }
}
