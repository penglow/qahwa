/** The methods of the boxes that an object has. */
class Methods {
    public static void main(String[] args) {
        Integer i = 300;
        System.out.println(i.byteValue() + " " + i.shortValue() + " " + i.intValue() + " " + i.longValue() + " " + i.floatValue() + " " + i.doubleValue());
        Double d = -2.75;
        System.out.println(d.intValue() + " " + d.longValue() + " " + d.byteValue() + " " + d.isNaN() + " " + d.isInfinite());
        System.out.println(i.compareTo(299) + " " + i.compareTo(300) + " " + Long.valueOf(1).compareTo(2L) + " " + d.compareTo(-2.75) + " " + Character.valueOf('b').compareTo('e'));
        System.out.println(Byte.valueOf((byte) 5).compareTo((byte) 9) + " " + Short.valueOf((short) 5).compareTo((short) 9) + " " + Boolean.TRUE.compareTo(false));
        System.out.println(i.equals(300) + " " + i.equals(300L) + " " + i.equals(null) + " " + Double.valueOf(Double.NaN).equals(Double.NaN) + " " + Double.valueOf(0.0).equals(-0.0));
        System.out.println(i.hashCode() + " " + Long.valueOf(1L << 32).hashCode() + " " + d.hashCode() + " " + Boolean.TRUE.hashCode() + " " + Character.valueOf('a').hashCode() + " " + Float.valueOf(1.5f).hashCode() + " " + Byte.valueOf((byte) -1).hashCode());
        System.out.println(i.toString().length() + " " + d + " " + Float.valueOf(1f / 3) + " " + Character.valueOf('x').charValue() + " " + Boolean.valueOf("TRUE").booleanValue());
        System.out.println(Integer.valueOf("12") + Integer.valueOf("ff", 16) + " " + Long.valueOf("-9") + " " + Double.valueOf("1e3") + " " + Short.valueOf("77") + " " + Byte.valueOf("-128"));
        Number[] all = {1, 2L, 3.5f, 4.5, (byte) 6, (short) 7};
        double sum = 0;
        for (Number n : all) sum += n.doubleValue();
        System.out.println(sum);
        System.out.println(Integer.compare(3, 4) + " " + Character.compare('a', 'c') + " " + Boolean.compare(true, false) + " " + Integer.sum(4, 5) + " " + Double.max(1, 2));
        System.out.println(Short.parseShort("-5") + Byte.parseByte("7") + " " + Short.MAX_VALUE + " " + Byte.MIN_VALUE + " " + Character.MAX_VALUE + 0);
        Object o = 'c';
        System.out.println(o.equals('c') + " " + o.hashCode() + " " + o + " " + "c".equals(o));
    }
}
