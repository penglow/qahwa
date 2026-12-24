// JLS: 14.15-400
// Tests: break outside any loop or switch is rejected.
class BadBreakOutside {
    public static void main(String[] args) {
        System.out.println(1);
        break;
    }
}
