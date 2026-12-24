// Characters outside the first 65,536 take two chars, and half of one prints as `?`.
class OutsideTheBasicPlane {
    public static void main(String[] args) {
        String s = "a😀é€";
        System.out.println(s + " " + s.length() + " " + (int) s.charAt(1) + " " + s.codePointAt(1));
        System.out.println(s.substring(0, 2) + s.substring(2));
        String half = s.substring(0, 2);
        System.out.println(half);
        System.out.println(half + s.charAt(2));
        System.out.println("ß".toUpperCase() + "İ".length() + "ÀÉ".toLowerCase());
    }
}
