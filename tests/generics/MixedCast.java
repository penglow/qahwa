class MixedCast {
    interface One { }
    interface Two { }
    static class Only implements One { }
    public static void main(String[] args) {
        Object o = new Only();
        One a = (One) o;
        System.out.println("one");
        var b = (One & Two) o;
        System.out.println("not here");
    }
}
