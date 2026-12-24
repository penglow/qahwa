class BadSwitchBoolUnassigned {
    public static void main(String[] a) {
        int x;
        boolean b = switch (a.length) {
            case 1 -> (x = 1) == 1;
            default -> true;
        };
        System.out.println(b);
        System.out.println(x);
    }
}
