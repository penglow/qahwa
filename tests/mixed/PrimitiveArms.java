// JLS 15.25.2, 15.25.3: numeric conditionals and boxing into an intersection.
class PrimitiveArms {
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var a = f ? 1 : "s";
        var b = f ? 1.0 : "s";
        var c = f ? 'c' : "s";
        var d = f ? true : "s";
        var e = f ? 1 : new Object();
        System.out.println(a + " " + b + " " + c + " " + d + " " + e);
        System.out.println(a instanceof java.io.Serializable);
        var g = f ? 1 : 2L;
        var h = f ? 1 : 2.0;
        var i = f ? 'a' : 1;
        var j = f ? (byte) 1 : 1;
        System.out.println(g + " " + h + " " + i + " " + j);
        System.out.println((f ? 1 : "s") == null);
        var k = f ? 1 : (String) null;
        System.out.println(k);
        var l = f ? 1 : 2.0f;
        System.out.println(l);
    }
}
