// Turning doubles into text.
public class PrintDoubles {
    public static void main(String[] args) {
        long check = 0;
        double x = 0.1;
        for (int i = 0; i < 150_000; i++) {
            x = x * 1.0000713 + 0.37;
            StringBuilder text = new StringBuilder();
            text.append(x).append(' ').append(x / 3).append(' ').append(i * 0.5);
            check = check * 31 + text.toString().hashCode();
        }
        System.out.println(check);
        System.out.println(x + " " + 1.0 / 3 + " " + 1e21 + " " + 100.0 + " " + 2e-3f);
    }
}
