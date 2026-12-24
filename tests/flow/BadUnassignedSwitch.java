// JLS: 16.2.9-100-A
// Tests: A switch statement without default may leave a local unassigned.
class BadUnassignedSwitch {
    public static void main(String[] args) {
        int a;
        switch (args.length) { case 0: a = 1; break; }
        System.out.println(a);
    }
}
