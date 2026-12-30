import java.lang.annotation.*; import java.util.*; import java.util.stream.*;
public class LibraryEnums { public static void main(String[] a) {
 System.out.println(Arrays.toString(ElementType.values()) + RetentionPolicy.valueOf("CLASS").ordinal() + Collector.Characteristics.values().length);
 System.out.println(EnumSet.allOf(ElementType.class)); ElementType e = ElementType.FIELD;
 switch (e) { case TYPE -> System.out.println(1); case FIELD -> System.out.println(2); default -> {} }
 try { ElementType.valueOf("x"); } catch (IllegalArgumentException x) { System.out.println(x); }
 System.out.println(new B() .getClass().isInterface() + " " + I.class.isInterface() + " " + I.class + " " + Collector.Characteristics.valueOf("UNORDERED"));
 I i = new I() { public String v() { return "v"; } public Class<? extends Annotation> annotationType() { return I.class; } }; System.out.println(i.v() + i.annotationType()); }
 @interface I { String v() default "q"; } @I static class B {} }
