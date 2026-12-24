// JLS: 14.16-400
// Tests: continue outside any loop is rejected.
class BadContinueOutside {
    public static void main(String[] args) {
        System.out.println(1);
        continue;
    }
}
