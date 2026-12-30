// JLS 14.20: alternatives of a multi-catch must be disjoint.
class BadMultiCatchRelated {
    static class A extends Exception { }
    static class SubA extends A { }
    public static void main(String[] args) {
        try {
            throw new SubA();
        } catch (A | SubA e) {
            System.out.println(e);
        }
    }
}
