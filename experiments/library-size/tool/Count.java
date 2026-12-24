import java.lang.reflect.*;
import java.util.*;

/** Counts public and protected methods and constructors with bodies that the real JDK declares, for the planned library list. */
public class Count {
    static int count(Class<?> c) {
        int n = 0;
        for (Method m : c.getDeclaredMethods())
            if ((m.getModifiers() & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0 && !Modifier.isAbstract(m.getModifiers()) && !m.isBridge() && !m.isSynthetic()) n++;
        if (!c.isInterface()) for (Constructor<?> m : c.getDeclaredConstructors()) if ((m.getModifiers() & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0) n++;
        return n;
    }
    public static void main(String[] a) throws Exception {
        String[][] groups = {
            {"text", "lang.String lang.StringBuilder lang.CharSequence"},
            {"numbers", "lang.Integer lang.Long lang.Short lang.Byte lang.Character lang.Boolean lang.Double lang.Float lang.Number lang.Math"},
            {"core", "lang.Object lang.System io.PrintStream lang.Iterable lang.Enum lang.Record lang.Throwable"},
            {"lists", "util.Collection util.List util.ArrayList util.LinkedList util.Deque util.Queue util.ArrayDeque util.PriorityQueue util.Iterator util.ListIterator util.AbstractCollection util.AbstractList"},
            {"maps", "util.Map util.Map$Entry util.HashMap util.LinkedHashMap util.TreeMap util.Set util.HashSet util.LinkedHashSet util.TreeSet util.AbstractMap util.AbstractSet"},
            {"helpers", "util.Arrays util.Collections util.Objects util.Comparator util.Optional util.OptionalInt util.Random util.StringJoiner"},
            {"streams", "util.stream.Stream util.stream.IntStream util.stream.LongStream util.stream.DoubleStream util.stream.Collectors"}};
        int all = 0;
        for (String[] g : groups) {
            StringBuilder b = new StringBuilder(); int t = 0;
            for (String s : g[1].split(" ")) { int n = count(Class.forName("java." + s)); t += n; b.append(' ').append(s.substring(s.lastIndexOf('.') + 1)).append(' ').append(n); }
            all += t; System.out.println(g[0] + " " + t + ":" + b);
        }
        System.out.println("total " + all);
    }
}
