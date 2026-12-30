// JLS 8.9: an enum class cannot be instantiated with new.
enum Color { RED, GREEN }
class BadInstantiateEnum {
    public static void main(String[] args) {
        Color c = new Color();
        System.out.println(c);
    }
}
