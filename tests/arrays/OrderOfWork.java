// The array, then the index, then the value, then the checks (JLS 15.26.1).
class OrderOfWork {
    static int[] data = { 10, 20, 30 };
    static int[] array(String s) { System.out.println(s); return data; }
    static int index(int i) { System.out.println("index " + i); return i; }
    static int value(int v) { System.out.println("value " + v); return v; }

    public static void main(String[] args) {
        array("a")[index(1)] = value(5);
        array("b")[index(2)] += value(6);
        array("c")[index(0)]++;
        int i = 0;
        data[i++] = data[i++] + i;
        System.out.println(data[0] + " " + data[1] + " " + data[2] + " " + i);
        int[] a = { 0, 1 };
        int[] b = a;
        a[a[1] = 0] = (a = new int[] { 7, 8 })[1];
        System.out.println(b[0] + " " + b[1] + " " + a[0]);
        i = 1;
        i = b[i] = 4;
        System.out.println(i + " " + b[1]);
    }
}
