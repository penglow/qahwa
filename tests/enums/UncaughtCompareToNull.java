// compareTo with null.
class UncaughtCompareToNull {
    enum First {
        X,
        Y;
    }
    public static void main(String[] args) {
        System.out.println("compare to null");
        System.out.println(First.X.compareTo(null));
    }
}
