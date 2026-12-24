// Tests: the trace of a failing initializer
class InitMain {
    static int z = 0;
    static int x = 1 / z;
    public static void main(String[] args) { System.out.println("m"); }
}
