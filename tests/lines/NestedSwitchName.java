class NestedSwitchName {
    static String value;
    public static void main(String[] args) {
        Runnable r = () -> {
            switch (value) {
                case "x": switch (value) { case "y": break; }
            }
        };
        try { r.run(); } catch (Exception e) { System.out.println(e.getMessage()); }
    }
}
