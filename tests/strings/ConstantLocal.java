// Methods of local variables and fields that are constants.
class ConstantLocal {
    static final String S = "static";
    final String field = "field";

    int lengths() {
        return field.length() + this.field.length() + S.length();
    }

    static String next(int n) {
        System.out.println("next " + n);
        return "b";
    }

    public static void main(String[] args) {
        final String k = "abc";
        k.length();
        System.out.println(k.length());
        System.out.println((k).charAt(1));
        System.out.println(k.getClass().getName());
        System.out.println(k.equals("abc") + " " + k.isEmpty() + " " + (k.intern() == "abc"));
        System.out.println(k.indexOf(next(1), k.compareTo(next(2))));
        System.out.println(k.concat(k).substring(k.length() - 1));
        System.out.println(new ConstantLocal().lengths());
        for (char c : k.toCharArray()) System.out.print(c + ",");
        System.out.println();
        switch (k.length()) {
            case 3 -> System.out.println(k.hashCode());
            default -> System.out.println("other");
        }
        final int i = 5;
        System.out.println(k + i + k.repeat(i));
    }
}
