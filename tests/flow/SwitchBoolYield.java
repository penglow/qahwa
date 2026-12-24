class SwitchBoolYield {
    public static void main(String[] a) {
        int k = a.length;
        boolean b = switch (k) {
            case 0 -> {
                yield true;
            }
            default -> {
                int t = k + 1;
                yield t > 2;
            }
        };
        System.out.println(b);
    }
}
