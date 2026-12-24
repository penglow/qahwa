// JLS: 14.22-100, 14.22-300-V
// Tests: A statement after return is unreachable.
class BadAfterReturn {
    public static void main(String[] args) {
        return;
        System.out.println(1);
    }
}
