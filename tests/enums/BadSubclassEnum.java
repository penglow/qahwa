// JLS 8.9: Enum cannot be extended by a class.
enum Color { RED, GREEN }
class BadSubclassEnum extends Enum<Color> {
    public static void main(String[] args) {
        System.out.println(Color.RED);
    }
}
