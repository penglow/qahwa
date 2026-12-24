import java.io.Serializable;
import java.util.*;
import java.util.function.*;

/** One method per situation. casts.py prints the checkcast instructions javac puts in each. */
@SuppressWarnings({"unchecked", "rawtypes", "unused"})
class Casts {
    static class Box<T> {
        T v;
        T get() { return v; }
        void set(T t) { v = t; }
        T[] arr() { return null; }
        List<T> list() { return null; }
        Box<T> self() { return this; }
    }
    static class NumBox<T extends Number> { T v; T get() { return v; } }
    static class Both<T extends Number & Comparable<T>> { T v; T get() { return v; } }
    static class BothI<T extends Runnable & Comparable<T>> { T v; T get() { return v; } }
    static class A { int f; void m() {} public String toString() { return "A"; } }
    static class B extends A { void n() {} }
    static class SBox extends Box<String> { String get() { return super.get(); } void set(String s) { super.set(s); } }
    static <T> T id(T t) { return t; }
    static <T> T pick(T a, T b) { return a; }
    static void takesObject(Object o) {}
    static void takesString(String o) {}
    static void takesRunnable(Runnable r) {}
    static void over(Object o) {}
    static void over(String o) {}
    static <T> void va(T... ts) {}
    static <T> T[] mk(T... ts) { return ts; }

    // --- results of generic calls and field reads
    static void ret_toObject(Box<String> b) { Object o = b.get(); }
    static void ret_toString(Box<String> b) { String s = b.get(); }
    static void ret_toSupertypeCharSequence(Box<String> b) { CharSequence s = b.get(); }
    static void ret_toSupertypeA(Box<B> b) { A a = b.get(); }
    static void ret_var(Box<String> b) { var s = b.get(); }
    static void ret_varThenObject(Box<String> b) { var s = b.get(); Object o = s; }
    static void ret_discarded(Box<String> b) { b.get(); }
    static void ret_idDiscarded(String s) { id(s); }
    static void ret_parenthesized(Box<String> b) { String s = (b.get()); }
    static Object ret_returnObject(Box<String> b) { return b.get(); }
    static String ret_returnString(Box<String> b) { return b.get(); }
    static <T> T ret_returnT(Box<T> b) { return b.get(); }
    static void field_toObject(Box<String> b) { Object o = b.v; }
    static void field_toString(Box<String> b) { String s = b.v; }
    static void field_write(Box<String> b) { b.v = "x"; }
    static void field_writeResultObject(Box<String> b) { Object o = b.v = "x"; }
    static void field_writeResultString(Box<String> b) { String o = b.v = "x"; }
    static void field_compoundConcat(Box<String> b) { b.v += "x"; }
    static void field_increment(Box<Integer> b) { b.v++; }
    static void field_compoundInt(Box<Integer> b) { b.v += 1; }
    static void fieldOfFieldReceiver(Box<A> b) { int x = b.v.f; }
    static void fieldOfFieldWrite(Box<A> b) { b.v.f = 1; }

    // --- receivers
    static void recv_stringMethod(Box<String> b) { b.get().length(); }
    static void recv_objectMethod_toString(Box<String> b) { b.get().toString(); }
    static void recv_objectMethod_hashCode(Box<String> b) { b.get().hashCode(); }
    static void recv_objectMethod_equals(Box<A> b) { b.get().equals(null); }
    static void recv_getClass(Box<String> b) { b.get().getClass(); }
    static void recv_inheritedFromA(Box<B> b) { b.get().m(); }
    static void recv_interface(Box<Runnable> b) { b.get().run(); }
    static void recv_interfaceObjectMethod(Box<List<String>> b) { b.get().hashCode(); }
    static void recv_chain(Box<Box<Box<String>>> b) { b.get().get().get().length(); }
    static void recv_selfNoCast(Box<String> b) { b.self().self().get(); }

    // --- arguments
    static void arg_object(Box<String> b) { takesObject(b.get()); }
    static void arg_string(Box<String> b) { takesString(b.get()); }
    static void arg_overloadChosenString(Box<String> b) { over(b.get()); }
    static void arg_generic(Box<String> b) { id(b.get()); }
    static void arg_genericThenUse(Box<String> b) { id(b.get()).length(); }
    static void arg_setter(Box<String> b, Box<String> c) { b.set(c.get()); }
    static void arg_varargsObject(Box<String> b) { String.format("%s", b.get()); }
    static void arg_println(Box<String> b) { System.out.println(b.get()); }
    static void arg_printlnInteger(Box<Integer> b) { System.out.println(b.get()); }
    static void arg_printlnA(Box<A> b) { System.out.println(b.get()); }
    static void arg_ctor(Box<String> b) { new StringBuilder(b.get()); }

    // --- operators
    static void op_concatString(Box<String> b) { String s = "a" + b.get(); }
    static void op_concatInteger(Box<Integer> b) { String s = "a" + b.get(); }
    static void op_concatA(Box<A> b) { String s = "a" + b.get(); }
    static void op_concatT(Box<List<String>> b) { String s = "a" + b.get(); }
    static void op_eqNull(Box<String> b) { boolean x = b.get() == null; }
    static void op_eqRef(Box<String> b, String s) { boolean x = b.get() == s; }
    static void op_eqBoth(Box<String> b) { boolean x = b.get() == b.get(); }
    static void op_eqUnbox(Box<Integer> b) { boolean x = b.get() == 1; }
    static void op_instanceof(Box<String> b) { boolean x = b.get() instanceof String; }
    static void op_instanceofSubtype(Box<A> b) { boolean x = b.get() instanceof B; }
    static void op_instanceofPattern(Box<A> b) { boolean x = b.get() instanceof B c && c.f == 1; }
    static void op_unboxAdd(Box<Integer> b) { int x = b.get() + 1; }
    static void op_unboxAssign(Box<Integer> b) { int x = b.get(); }
    static void op_unboxWiden(Box<Integer> b) { long x = b.get(); }
    static void op_unboxCondition(Box<Boolean> b) { if (b.get()) {} }
    static void op_explicitUpcast(Box<String> b) { Object o = (Object) b.get(); }
    static void op_explicitSameCast(Box<String> b) { Object o = (String) b.get(); }
    static void op_explicitSameCastOnString(String s) { Object o = (String) s; }
    static void op_explicitUpcastOnString(String s) { Object o = (CharSequence) s; }
    static void op_explicitDowncast(Object s) { String o = (String) s; }
    static void op_castToTypeVar(Object s) { String o = Casts.<String>unchecked(s); }
    static <T> T unchecked(Object o) { return (T) o; }
    static <T extends Number> T uncheckedBounded(Object o) { return (T) o; }
    static <T> T[] uncheckedArray(Object o) { return (T[]) o; }
    static <T extends Number> T[] uncheckedBoundedArray(Object o) { return (T[]) o; }
    static List<String> uncheckedList(Object o) { return (List<String>) o; }
    static List<String> uncheckedSameClass(List<?> o) { return (List<String>) o; }
    static void op_intersectionCast(Object o) { var r = (Runnable & Serializable) o; r.run(); }
    static void op_intersectionCastThree(Object o) { var r = (Runnable & Comparable<String> & Serializable) o; r.run(); }
    static void op_intersectionCastClass(Object o) { var r = (A & Runnable) o; r.m(); r.run(); }
    static void op_ternaryObject(boolean c, Box<String> b) { Object o = c ? b.get() : null; }
    static void op_ternaryString(boolean c, Box<String> b) { String o = c ? b.get() : "x"; }
    static void op_ternaryStandaloneObject(boolean c, Box<String> b, Integer i) { Object o = c ? b.get() : i; }
    static void op_switchExprObject(int c, Box<String> b) { Object o = switch (c) { case 1 -> b.get(); default -> "x"; }; }
    static void op_switchExprString(int c, Box<String> b) { String o = switch (c) { case 1 -> b.get(); default -> "x"; }; }
    static void op_switchOnString(Box<String> b) { switch (b.get()) { case "a": break; } }
    static void op_switchOnEnum(Box<Thread.State> b) { switch (b.get()) { case NEW: break; default: } }
    static void op_throw(Box<RuntimeException> b) { throw b.get(); }
    static void op_synchronized(Box<String> b) { synchronized (b.get()) {} }
    static void op_assert(Box<Boolean> b) { assert b.get(); }
    static void op_assignExprResult(Box<String> b) { String s; Object o = s = b.get(); }

    // --- arrays
    static void arr_genericArrayReturn(Box<String> b) { String[] s = b.arr(); }
    static void arr_genericArrayToObject(Box<String> b) { Object s = b.arr(); }
    static void arr_genericArrayToObjectArray(Box<String> b) { Object[] s = b.arr(); }
    static void arr_genericArrayIndex(Box<String> b) { Object s = b.arr()[0]; }
    static void arr_genericArrayIndexString(Box<String> b) { String s = b.arr()[0]; }
    static void arr_genericArrayLength(Box<String> b) { int s = b.arr().length; }
    static void arr_genericArrayStore(Box<String> b) { b.arr()[0] = "x"; }
    static <T> void arr_insideGeneric(T[] a) { T t = a[0]; a[1] = t; int n = a.length; }
    static <T> T[] arr_newErased() { return (T[]) new Object[3]; }
    static void arr_varargsT(String s) { va(s, s); }
    static <T> void arr_varargsTInner(T s) { va(s, s); }
    static <T extends Number> void arr_varargsTBounded(T s) { va(s, s); }
    static void arr_mkResult(String s) { String[] a = mk(s, s); }
    static void arr_mkResultObject(String s) { Object a = mk(s, s); }
    static void arr_clone(String[] s) { String[] a = s.clone(); }
    static void arr_cloneObject(String[] s) { Object a = s.clone(); }
    static void arr_boxOfArray(Box<int[]> b) { int x = b.get()[0]; }
    static void arr_elementOfGenericStored(String[] a, Box<String> b) { a[0] = b.get(); }
    static void arr_objectArrayStored(Object[] a, Box<String> b) { a[0] = b.get(); }
    static void arr_initializerString(Box<String> b) { String[] a = {b.get()}; }
    static void arr_initializerObject(Box<String> b) { Object[] a = {b.get()}; }

    // --- loops
    static void for_string(List<String> l) { for (String s : l) {} }
    static void for_object(List<String> l) { for (Object s : l) {} }
    static void for_var(List<String> l) { for (var s : l) {} }
    static void for_charSequence(List<String> l) { for (CharSequence s : l) {} }
    static void for_int(List<Integer> l) { for (int s : l) {} }
    static void for_wildcard(List<? extends A> l) { for (A s : l) {} }
    static void for_wildcardUnbounded(List<?> l) { for (Object s : l) {} }
    static <T> void for_T(List<T> l) { for (T s : l) {} }
    static <T extends A> void for_TboundedToObject(List<T> l) { for (Object s : l) {} }
    static void for_genericArray(Box<String> b) { for (String s : b.arr()) {} }
    static void for_entry(Map<String, Integer> m) { for (Map.Entry<String, Integer> e : m.entrySet()) { String k = e.getKey(); int v = e.getValue(); } }
    static <L extends List<String>> void for_overTypeVar(L l) { for (String s : l) {} }

    // --- bounds and intersections
    static void bound_number(NumBox<Integer> b) { Number n = b.get(); }
    static void bound_integer(NumBox<Integer> b) { Integer n = b.get(); }
    static void bound_object(NumBox<Integer> b) { Object n = b.get(); }
    static void bound_wild(NumBox<?> b) { b.get().intValue(); }
    static void bound_wildSuper(Box<? super String> b) { Object o = b.get(); }
    static void bound_wildExtends(Box<? extends A> b) { b.get().m(); }
    static void bound_raw(NumBox b) { Number n = b.get(); }
    static <T extends Number & Comparable<T>> void inter_firstBound(T t) { t.intValue(); }
    static <T extends Number & Comparable<T>> void inter_secondBound(T t) { t.compareTo(t); }
    static <T extends Number & Comparable<T>> void inter_assignSecond(T t) { Comparable<T> c = t; }
    static <T extends Object & Comparable<T>> void inter_objectFirst(T t) { t.compareTo(t); }
    static <T extends Number & Comparable<T>> void inter_viaBoxField(Both<T> b) { b.v.compareTo(null); }
    static <T extends Runnable & Comparable<T>> void inter_interfaces(BothI<T> b) { b.v.compareTo(null); b.v.run(); }
    static void inter_lubVar(boolean c) { var x = c ? 1 : "s"; Comparable<?> y = x; Serializable z = x; }
    static void inter_pickArg() { takesObject(pick(1, "s")); Serializable s = pick(1, "s"); }

    // --- lambdas and method references
    static void lam_param(Function<String, Integer> f) { lam_param(s -> s.length()); }
    static void lam_paramUnused() { Function<String, String> f = s -> "k"; }
    static void lam_result() { Function<String, String> f = s -> s; String r = f.apply("a"); }
    static void lam_resultDiscarded(Supplier<String> f) { f.get(); }
    static void ref_static() { Function<String, Integer> f = Integer::parseInt; }
    static void ref_unbound() { Function<String, Integer> f = String::length; }
    static void ref_generic(Box<String> b) { Supplier<String> f = b::get; }
    static void ref_genericUnbound() { Function<Box<String>, String> f = Box::get; }
    static void ref_boundReceiverGeneric(Box<A> b) { Runnable f = b.get()::m; }
    static void ref_varargs() { Function<String, List<String>> f = Arrays::asList; }
    static void ref_ctor() { Function<String, StringBuilder> f = StringBuilder::new; }
    static void ref_arrayCtor() { IntFunction<String[]> f = String[]::new; }
    static <T extends Number & Runnable> void ref_intersection(List<T> l) { l.forEach(Runnable::run); }
    static void ref_supplierUnbox(Box<Integer> b) { IntSupplier f = b::get; }

    // --- records and patterns
    record P<T>(T t) {}
    static void pat_record(P<String> p) { if (p instanceof P<String>(String s)) {} }
    static void pat_recordVar(P<String> p) { if (p instanceof P<String>(var s)) {} }
    static void pat_recordObject(P<String> p) { if (p instanceof P<String>(Object s)) {} }
    static void pat_unusedRecordVar(P<String> p) { if (p instanceof P<String>(var _)) {} }
    static void rec_accessor(P<String> p) { String s = p.t(); }

    // --- inner class generic, try resources, etc.
    static <R extends AutoCloseable> void try_resource(Box<R> b) throws Exception { try (var r = b.get()) {} }
    static void try_resourceConcrete(Box<java.io.StringReader> b) { try (var r = b.get()) {} }
    static void captured(Box<String> b) { String s = b.get(); Runnable r = () -> s.length(); }
}
