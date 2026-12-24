import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;

class Count {
    static boolean visible(Member member) {
        int flags = member.getModifiers();
        return Modifier.isPublic(flags) || Modifier.isProtected(flags);
    }

    public static void main(String[] names) throws ClassNotFoundException {
        for (String name : names) {
            Class<?> type = Class.forName(name, false, Count.class.getClassLoader());
            Method[] methods = Arrays.stream(type.getDeclaredMethods()).filter(Count::visible).toArray(Method[]::new);
            var constructors = Arrays.stream(type.getDeclaredConstructors()).filter(Count::visible).toList();
            var fields = Arrays.stream(type.getDeclaredFields()).filter(Count::visible).toList();
            long abstracts = Arrays.stream(methods).filter(m -> Modifier.isAbstract(m.getModifiers())).count();
            long natives = Arrays.stream(methods).filter(m -> Modifier.isNative(m.getModifiers())).count();
            long bridges = Arrays.stream(methods).filter(Method::isBridge).count();
            long synthetic = Arrays.stream(methods).filter(Method::isSynthetic).count()
                + constructors.stream().filter(c -> c.isSynthetic()).count()
                + fields.stream().filter(f -> f.isSynthetic()).count();
            System.out.printf("%s %d %d %d %d %d %d %d%n", name, methods.length,
                constructors.size(), fields.size(), abstracts, natives, bridges, synthetic);
        }
    }
}
