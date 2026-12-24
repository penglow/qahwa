// JLS: 16.2.11-100-A
// Tests: continue can skip the assignment before a do condition is false.
class BadUnassignedContinue {
    public static void main(String[] args) {
        int a;
        int i = 0;
        do { if (i++ == 0) continue; a = 1; } while (i < 1);
        System.out.println(a);
    }
}
