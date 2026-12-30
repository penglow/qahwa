import java.util.stream.*;
class StreamTrace {
    public static void main(String[] args) {
        try {
            Stream.of(1, 2).map(x -> { throw new IllegalStateException("boom"); }).toList();
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
        }
    }
}
