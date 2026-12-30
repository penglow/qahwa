class SplitSurrogateLookbehind {
    public static void main(String[] args) {
        String s = "a\ud83d\ude00b";
        String[] parts = s.split("(?<=..)");
        System.out.println(parts.length);
        String[] q = s.split("\ud83d.");
        System.out.println(q.length + " " + q[0].length());
    }
}
