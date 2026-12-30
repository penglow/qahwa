class CharSeqHighCodes {
    static class CS implements CharSequence {
        final StringBuilder sb;
        CS(StringBuilder sb) { this.sb = sb; }
        public int length() { return 3; }
        public char charAt(int i) {
            if (i == 0) sb.append('\u0100');
            return 'x';
        }
        public CharSequence subSequence(int a, int b) { return ""; }
        public String toString() { return "CS"; }
    }
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder("start");
        sb.append(new CS(sb));
        System.out.println(sb.length());
        for (int i = 0; i < sb.length(); i++) System.out.print((int) sb.charAt(i) + " ");
        System.out.println();
    }
}
