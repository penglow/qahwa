import java.lang.reflect.*; import java.util.*;
public class Members { public static void main(String[] a) throws Exception {
 for (String n : "java.lang.Iterable java.util.Iterator java.util.ListIterator java.util.Collection java.util.SequencedCollection java.util.List java.util.Queue java.util.Deque java.util.AbstractCollection java.util.AbstractList java.util.AbstractSequentialList java.util.ArrayList java.util.LinkedList java.util.Collections java.util.Arrays java.util.Objects java.lang.Comparable java.util.Comparator java.lang.Number java.lang.Integer java.lang.Long java.lang.Short java.lang.Byte java.lang.Character java.lang.Boolean java.lang.Float java.lang.Double".split(" ")) {
  Class<?> c = Class.forName(n); int pub=0, fn=0; Set<String> f = new TreeSet<>();
  for (Method m : c.getDeclaredMethods()) if ((m.getModifiers() & (Modifier.PUBLIC|Modifier.PROTECTED))!=0 && !m.isSynthetic()) { pub++; boolean x=false;
    List<Class<?>> all = new ArrayList<>(List.of(m.getParameterTypes())); all.add(m.getReturnType());
    for (Class<?> p : all) if (p.getName().startsWith("java.util.function") || p.getName().startsWith("java.util.stream") || p.getSimpleName().equals("Spliterator")) x=true;
    if (x) fn++; }
  int k=0; for (Constructor<?> m : c.getDeclaredConstructors()) if ((m.getModifiers() & (Modifier.PUBLIC|Modifier.PROTECTED))!=0) k++;
  System.out.println(n+" methods "+pub+" (function/stream "+fn+") constructors "+k); } } }
