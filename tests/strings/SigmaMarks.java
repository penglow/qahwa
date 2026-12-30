class SigmaMarks {
    static void p(String label, String s) {
        System.out.println(label + " " + (int) s.toLowerCase().charAt(1));
    }
    public static void main(String[] args) {
        p("\u0391\u03a3\u0300\u0391", "\u0391\u03a3\u0300\u0391");
        p("mark end", "\u0391\u03a3\u0300");
        p("mark before", "\u0391\u0300\u03a3");
        p("mark before x", "\u0391\u0300\u03a3X");
        p("two marks", "\u0391\u03a3\u0300\u0301");
        p("two marks x", "\u0391\u03a3\u0300\u0301X");
        p("soft hyphen", "\u0391\u03a3\u00ad");
        p("soft hyphen x", "\u0391\u03a3\u00adX");
        p("zwj", "\u0391\u03a3\u200d");
        p("zwj x", "\u0391\u03a3\u200dX");
        p("space", "\u0391\u03a3 X");
        p("start", "\u03a3\u0300");
        p("start x", "\u03a3\u0300X");
        p("high mark", "\u0391\u03a3\ufe20");
        p("high mark x", "\u0391\u03a3\ufe20X");
        p("enclosing", "\u0391\u03a3\u20d0");
    }
}
