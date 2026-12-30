class ConstantNullConditional {
    public static void main(String[] args) {
        String a = null, b = null;
        try {
            System.out.println(("b" == null ? a : b).length());
        } catch (NullPointerException e) {
            System.out.println(e.getMessage());
        }
    }
}
