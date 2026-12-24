import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.util.Arrays;

/** Times a program's main inside one JVM with stdout redirected. */
public class JdkTimer {
    public static void main(String[] args) throws Exception {
        Method main = Class.forName(args[0], false, JdkTimer.class.getClassLoader()).getMethod("main", String[].class);
        PrintStream out = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        long[] times = new long[Integer.parseInt(args[1])];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            main.invoke(null, (Object) new String[0]);
            times[i] = System.nanoTime() - start;
        }
        Arrays.sort(times, 1, times.length);
        int middle = times.length / 2;
        double median = (times.length % 2 == 0 ? times[middle] : (times[middle] + times[middle + 1]) / 2.0);
        out.println(times[0] / 1e6 + " " + median / 1e6);
    }
}
