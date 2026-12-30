import java.nio.*;
class CharBufferFull {
    public static void main(String[] args) {
        try {
            CharBuffer.allocate(1).put("ab");
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName());
        }
    }
}
