package java.lang;

public final class IO {
    private IO() { }
    public static void print(Object a) { System.out.print(a); }
    public static void println(Object a) { System.out.println(a); }
    static void print(boolean a) { System.out.print(a); }
    static void println(boolean a) { System.out.println(a); }
    static void print(char a) { System.out.print(a); }
    static void println(char a) { System.out.println(a); }
    static void print(int a) { System.out.print(a); }
    static void println(int a) { System.out.println(a); }
    static void print(long a) { System.out.print(a); }
    static void println(long a) { System.out.println(a); }
    static void print(float a) { System.out.print(a); }
    static void println(float a) { System.out.println(a); }
    static void print(double a) { System.out.print(a); }
    static void println(double a) { System.out.println(a); }
    public static void println() { System.out.println(); }
    private static java.io.BufferedReader input;
    public static String readln() {
        if (input == null) input = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
        try {
            return input.readLine();
        } catch (java.io.IOException e) {
            throw new Error("java.io.IOException: " + e.getMessage());
        }
    }
    public static String readln(String a) {
        System.out.print(a);
        return readln();
    }
}
