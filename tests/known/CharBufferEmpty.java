import java.nio.*;
class CharBufferEmpty {
    public static void main(String[] args) {
        try {
            CharBuffer.allocate(1).get(new char[2]);
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName());
        }
    }
}
