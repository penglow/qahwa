public class RecordArraysAndNull {
    record Arr(int[] nums, String[] strs, int... varargs) {}
    record Empty() {}
    record Nulls(Object a, String b, Object c) {}

    public static void main(String[] args) {
        int[] n1 = { 1, 2, 3 };
        String[] s1 = { "a", null };
        Arr a1 = new Arr(n1, s1, 4, 5);
        Arr a2 = new Arr(n1, s1, a1.varargs());
        Arr a3 = new Arr(new int[] { 1, 2, 3 }, new String[] { "a", null }, 4, 5);
        System.out.println("sameRefEq=" + a1.equals(a2));
        System.out.println("diffRefEq=" + a1.equals(a3));
        System.out.println("hashSame=" + (a1.hashCode() == a2.hashCode()));
        System.out.println("hashDiff=" + (a1.hashCode() == a3.hashCode()));
        System.out.println("tsPrefix=" + a1.toString().startsWith("Arr[nums=[I@"));
        System.out.println("varLen=" + a1.varargs().length);
        Arr aEmptyVar = new Arr(null, null);
        System.out.println("emptyVar=" + aEmptyVar.varargs().length + " eq=" + aEmptyVar.equals(aEmptyVar));

        Empty e1 = new Empty();
        Empty e2 = new Empty();
        System.out.println("emptyEq=" + e1.equals(e2) + " h=" + e1.hashCode() + " ts=" + e1);
        System.out.println("emptyEqNull=" + e1.equals(null) + " emptyEqObj=" + e1.equals(new Object()));

        Nulls u1 = new Nulls(null, null, null);
        Nulls u2 = new Nulls(null, null, null);
        Nulls u3 = new Nulls(null, "x", null);
        System.out.println("u12=" + u1.equals(u2) + " u13=" + u1.equals(u3) + " h=" + u1.hashCode() + " ts=" + u1);
        System.out.println("u3h=" + u3.hashCode() + " u3ts=" + u3);

        Arr nullArr = new Arr(null, null, (int[]) null);
        System.out.println("nullArrH=" + nullArr.hashCode() + " ts=" + nullArr);
    }
}
