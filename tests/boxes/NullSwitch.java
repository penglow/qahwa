class NullSwitch {
    public static void main(String[] args) {
        Integer[] all = {2, null};
        for (Integer x : all) {
            switch (x) {
                case 2 -> System.out.println("two");
                default -> System.out.println("other");
            }
        }
    }
}
