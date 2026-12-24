class Exit {
    public static void main(String[] args) {
        System.out.println("before");
        try {
            if (args.length == 0) System.exit(259);
        } catch (Throwable t) {
            System.out.println("caught " + t);
        } finally {
            System.out.println("finally");
        }
    }
}
