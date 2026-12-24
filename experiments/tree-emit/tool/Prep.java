import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.Deflater;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.*;

/** Copy of library-size/tool/Measure.java that also writes the tables the Rust emitter needs (see README). Throwaway: javac's checked tree (public com.sun.source API) to WebAssembly with holes, and to a compact tree. */
public class Prep {
    record Hole(String sym) {}
    static Map<Tree, TypeMirror> types = new IdentityHashMap<>();
    static Map<Tree, Element> elems = new IdentityHashMap<>();
    static javax.lang.model.util.Types ty;
    static boolean trustArrays;

    // ---- module-wide tables
    static LinkedHashMap<String, String> imports = new LinkedHashMap<>();   // name -> function type key
    static LinkedHashSet<String> funcTypes = new LinkedHashSet<>();
    static LinkedHashMap<String, List<String>> structs = new LinkedHashMap<>();
    static LinkedHashSet<String> refArrays = new LinkedHashSet<>();
    static class Fn { ExecutableElement x; String name, shortName; int lines; List<Object> code; String type; List<Integer> tree; List<String> treeSyms; int[] checks = new int[3]; }
    static List<Fn> fns = new ArrayList<>();

    static boolean ours(Element c) { return c.toString().startsWith("lib."); }
    static String wt(TypeMirror t) {            // wasm type of a Java type
        t = ty.erasure(t);
        return switch (t.getKind()) {
            case VOID -> "v"; case LONG -> "l"; case BOOLEAN, INT, CHAR, SHORT, BYTE -> "i";
            case ARRAY -> switch (((ArrayType) t).getComponentType().getKind()) { case CHAR -> "A16"; default -> "Aref"; };
            case NULL -> "Object";
            case DECLARED -> { Element e = ((DeclaredType) t).asElement();
                yield e.toString().equals("java.lang.String") ? "String" : ours(e) ? e.toString() : "Object"; }
            default -> throw new Error(t.getKind() + " " + t); };
    }
    static String sig(ExecutableElement m) {
        StringBuilder b = new StringBuilder();
        if (!m.getModifiers().contains(Modifier.STATIC)) b.append(wt(m.getEnclosingElement().asType())).append(',');
        for (var p : m.getParameters()) b.append(wt(p.asType())).append(',');
        return b + ">" + wt(m.getReturnType());
    }

    // ---- code buffer
    static List<Object> out; static Fn fn; static int depth; static LinkedHashMap<Object, Integer> slots; static List<String> slotTypes;
    static List<String[]> cold; static int tmp;
    static void b(int... xs) { for (int x : xs) out.add((byte) x); }
    static void leb(long v) { while (true) { int x = (int) (v & 127); v >>= 7; if (v == 0 && (x & 64) == 0 || v == -1 && (x & 64) != 0) { b(x); return; } b(x | 128); } }
    static void uleb(int v) { while (v > 127) { b(v & 127 | 128); v >>>= 7; } b(v); }
    static void hole(String s) { out.add(new Hole(s)); }
    static void iconst(int v) { b(0x41); leb(v); }
    static void call(String f, String type) { imports.putIfAbsent(f, type); funcTypes.add(type); b(0x10); hole("f:" + f); }
    static int slot(Object key, String t) { Integer s = slots.get(key); if (s == null) { s = slotTypes.size(); slots.put(key, s); slotTypes.add(t); } return s; }
    static int temp(String t) { return slot("tmp" + tmp++ + t, t); }
    static void get(int s) { b(0x20); uleb(s); } static void set(int s) { b(0x21); uleb(s); } static void tee(int s) { b(0x22); uleb(s); }
    static int coldExit(String... x) { cold.add(x); return cold.size() - 1; }
    // Cold blocks are opened outermost, before the body; number them from the end once the count is known.
    record Cold(int k, int depth) {}
    static void toCold(int op, int k) { b(op); out.add(new Cold(k, depth)); }
    static void nullCheck() { fn.checks[0]++; toCold(0xD5, coldExit("null")); }

    static List<int[]> loops = new ArrayList<>();
    static void conv(TypeMirror from, TypeMirror to) { if (wt(from).equals("i") && wt(to).equals("l")) b(0xAC); }
    static void castIf(TypeMirror stored, TypeMirror used) {
        String a = wt(stored), z = wt(used);
        if (!a.equals(z) && a.equals("Object") && z.length() > 1) { b(0xFB, 23); hole("t:" + z); fn.checks[2]++; }
    }
    static TypeMirror T(Tree t) { return types.get(t); }
    static boolean isThis(ExpressionTree e) { return e instanceof IdentifierTree i && i.getName().contentEquals("this"); }
    static void recv(ExpressionTree e) { expr(e); if (!isThis(e) && !(e instanceof NewClassTree)) nullCheck(); }
    static int fieldIndex(Element f) {
        int i = 2; for (Element x : f.getEnclosingElement().getEnclosedElements()) if (x.getKind() == ElementKind.FIELD) { if (x == f) return i; i++; } throw new Error(); }
    static void field(int op, Element f) {
        b(0xFB, op == 2 ? switch (f.asType().getKind()) { default -> 2; } : 5); hole("t:" + f.getEnclosingElement()); uleb(fieldIndex(f)); }
    static void thisOr(ExpressionTree e) { if (e instanceof MemberSelectTree m) recv(m.getExpression()); else get(0); }

    /** Leaves data reference and checked index on the stack. */
    static String element(ArrayAccessTree a) {
        String arr = wt(T(a.getExpression())), data = "D" + arr;
        expr(a.getExpression());
        boolean own = trustArrays && elems.get(a.getExpression()) != null && elems.get(a.getExpression()).getKind() == ElementKind.FIELD;
        if (!own) nullCheck();
        b(0xFB, 2); hole("t:" + arr); uleb(3);
        int d = temp(data), i = temp("i"); tee(d); expr(a.getIndex()); tee(i); get(i); get(d); b(0xFB, 15, 0x4F); fn.checks[1]++;
        toCold(0x0D, coldExit("index", "" + i, "" + d));
        return data;
    }
    static void load(String data, TypeMirror comp) { b(0xFB, data.equals("DA16") ? 13 : 11); hole("t:" + data); castIf(data.equals("DA16") ? comp : objectType, comp); }
    static TypeMirror objectType;

    static void assign(ExpressionTree target, Runnable value) {
        if (target instanceof ArrayAccessTree a) { String d = element(a); value.run(); b(0xFB, 14); hole("t:" + d); return; }
        Element e = elems.get(target);
        if (e.getKind() == ElementKind.FIELD) { thisOr(target); value.run(); field(5, e); }
        else { value.run(); set(slots.get(e)); }
    }
    static void compound(ExpressionTree target, Tree.Kind op, ExpressionTree rhs) {
        assign(target, () -> { expr(target); if (rhs == null) iconst(1); else { expr(rhs); if (!isShift(op)) conv(T(rhs), T(target)); }
            arith(op, wt(T(target)), rhs); });
    }
    static boolean isShift(Tree.Kind k) { return k.name().contains("SHIFT"); }
    static void arith(Tree.Kind k, String t, ExpressionTree rhs) {
        boolean l = t.equals("l"); String n = k.name().replace("_ASSIGNMENT", "");
        if (n.equals("DIVIDE") || n.equals("REMAINDER")) {
            boolean safe = rhs instanceof LiteralTree || rhs instanceof ParenthesizedTree;
            if (!safe) { int d = temp(t); tee(d); get(d); b(l ? 0x50 : 0x45); toCold(0x0D, coldExit("div"));
                get(d); iconst(-1); b(0x46, 0x04, 0x7F + 0); throw new Error("general division: use helper"); }
        }
        b(switch (n) { case "PLUS", "POSTFIX_INCREMENT" -> l ? 0x7C : 0x6A; case "MINUS", "POSTFIX_DECREMENT" -> l ? 0x7D : 0x6B; case "MULTIPLY" -> l ? 0x7E : 0x6C;
            case "DIVIDE" -> l ? 0x7F : 0x6D; case "REMAINDER" -> l ? 0x81 : 0x6F; case "AND" -> l ? 0x83 : 0x71; case "OR" -> l ? 0x84 : 0x72; case "XOR" -> l ? 0x85 : 0x73;
            case "LEFT_SHIFT" -> 0x74; case "RIGHT_SHIFT" -> 0x75; case "UNSIGNED_RIGHT_SHIFT" -> 0x76; default -> throw new Error(n); });
    }
    static void blockType(String t) { if (t.equals("i")) b(0x7F); else if (t.equals("l")) b(0x7E); else { b(0x63); hole("t:" + t); } }
    static void args(ExecutableElement m, List<? extends ExpressionTree> as) { for (int i = 0; i < as.size(); i++) { expr(as.get(i)); conv(T(as.get(i)), m.getParameters().get(i).asType()); } }

    static void expr(ExpressionTree e) {
        switch (e) {
            case ParenthesizedTree p -> expr(p.getExpression());
            case LiteralTree l -> { Object v = l.getValue();
                switch (v) { case null -> { b(0xD0, 0x71); }
                    case Integer i -> iconst(i); case Character c -> iconst(c); case Boolean q -> iconst(q ? 1 : 0); case Long q -> { b(0x42); leb(q); }
                    case String s -> { b(0x23); hole("g:" + s); } default -> throw new Error(); } }
            case IdentifierTree i -> { Element x = elems.get(i);
                if (isThis(i)) get(0); else if (x.getKind() == ElementKind.FIELD) { get(0); field(2, x); castIf(x.asType(), T(i)); }
                else get(slots.get(x)); }
            case MemberSelectTree s -> { recv(s.getExpression()); Element x = elems.get(s);
                if (s.getIdentifier().contentEquals("length") && T(s.getExpression()).getKind() == TypeKind.ARRAY) { String a = wt(T(s.getExpression())); b(0xFB, 2); hole("t:" + a); uleb(3); b(0xFB, 15); }
                else { field(2, x); castIf(x.asType(), T(s)); } }
            case ArrayAccessTree a -> load(element(a), T(a));
            case TypeCastTree c -> { expr(c.getExpression()); String f = wt(T(c.getExpression())), t = wt(T(c));
                if (f.equals("l") && t.equals("i")) b(0xA7); if (T(c).getKind() == TypeKind.CHAR) { iconst(0xFFFF); b(0x71); } conv(T(c.getExpression()), T(c)); castIf(T(c.getExpression()), T(c)); }
            case UnaryTree u -> { switch (u.getKind()) { case LOGICAL_COMPLEMENT -> { expr(u.getExpression()); b(0x45); }
                case UNARY_MINUS -> { boolean l = wt(T(u)).equals("l"); if (u.getExpression() instanceof LiteralTree q) { if (l) { b(0x42); leb(-(Long) q.getValue()); } else iconst(-(Integer) q.getValue()); }
                    else { if (l) b(0x42, 0); else iconst(0); expr(u.getExpression()); b(l ? 0x7D : 0x6B); } }
                default -> throw new Error("" + u); } }
            case ConditionalExpressionTree c -> { expr(c.getCondition()); b(4); depth++; blockType(wt(T(c))); expr(c.getTrueExpression()); b(5); expr(c.getFalseExpression()); b(11); depth--; }
            case BinaryTree x -> binary(x);
            case NewArrayTree n -> { expr(n.getDimensions().get(0)); String a = wt(T(n)); if (a.equals("Aref")) { b(0x41); hole("c:" + T(n)); call("new[]ref", "i,i,>Aref"); } else call("new[]char", "i,>A16"); }
            case NewClassTree n -> { ExecutableElement m = (ExecutableElement) elems.get(n); String c = wt(T(n));
                if (!ours(m.getEnclosingElement())) { args(m, n.getArguments()); call("new " + m.getEnclosingElement() + m, sig(m).substring(sig(m).indexOf(',') + 1).replace(">v", ">" + c)); return; }
                call("alloc " + c, ">" + c); int t = temp(c); tee(t); b(0xD4); args(m, n.getArguments()); call(name(m), sig(m)); get(t); }
            case MethodInvocationTree m -> { ExecutableElement x = (ExecutableElement) elems.get(m);
                if (!x.getModifiers().contains(Modifier.STATIC)) { if (m.getMethodSelect() instanceof MemberSelectTree s) recv(s.getExpression()); else get(0); }
                args(x, m.getArguments()); call(name(x), sig(x)); castIf(x.getReturnType(), T(m)); }
            default -> throw new Error(e.getKind() + " " + e);
        }
    }
    static String name(ExecutableElement m) { return m.getEnclosingElement() + "." + m.getSimpleName() + sig(m); }
    static void binary(BinaryTree x) {
        ExpressionTree l = x.getLeftOperand(), r = x.getRightOperand();
        switch (x.getKind()) {
            case CONDITIONAL_AND -> { expr(l); b(4, 0x7F); depth++; expr(r); b(5, 0x41, 0, 11); depth--; return; }
            case CONDITIONAL_OR -> { expr(l); b(4, 0x7F, 0x41, 1, 5); depth++; expr(r); b(11); depth--; return; }
            default -> {} }
        String t = wt(T(x));
        if (t.equals("String")) { for (ExpressionTree s : List.of(l, r)) { expr(s); if (wt(T(s)).equals("i")) call("lib.Numbers.toStringi,>String", "i,>String"); } call("concat", "String,String,>String"); return; }
        if (r instanceof LiteralTree q && q.getValue() == null) { expr(l); b(0xD1); if (x.getKind() == Tree.Kind.NOT_EQUAL_TO) b(0x45); return; }
        String o = wt(T(l)).equals("l") || wt(T(r)).equals("l") ? "l" : "i"; boolean w = o.equals("l");
        expr(l); if (w && !isShift(x.getKind())) conv(T(l), T(r).getKind() == TypeKind.LONG ? T(r) : T(l));
        if (r instanceof LiteralTree q && w && q.getValue() instanceof Integer i) { b(0x42); leb(i); }
        else { expr(r); if (w) conv(T(r), T(l).getKind() == TypeKind.LONG ? T(l) : T(r)); }
        boolean ref = !T(l).getKind().isPrimitive();
        switch (x.getKind()) {
            case EQUAL_TO -> b(ref ? 0xD3 : w ? 0x51 : 0x46); case NOT_EQUAL_TO -> { if (ref) b(0xD3, 0x45); else b(w ? 0x52 : 0x47); }
            case LESS_THAN -> b(w ? 0x53 : 0x48); case GREATER_THAN -> b(w ? 0x55 : 0x4A); case LESS_THAN_EQUAL -> b(w ? 0x57 : 0x4C); case GREATER_THAN_EQUAL -> b(w ? 0x59 : 0x4E);
            case REMAINDER -> { if (r instanceof LiteralTree) arith(x.getKind(), o, r); else call("irem", "i,i,>i"); }
            default -> arith(x.getKind(), t, r); }
    }
    static void discard(ExpressionTree e) { expr(e); if (!wt(T(e)).equals("v")) b(0x1A); }
    static void cond(ExpressionTree e) { expr(e); }

    static void stmt(StatementTree s) {
        switch (s) {
            case null -> {}
            case BlockTree k -> k.getStatements().forEach(Prep::stmt);
            case VariableTree v -> { int i = slot(elems.get(v), wt(T(v))); if (v.getInitializer() != null) { expr(v.getInitializer()); conv(T(v.getInitializer()), T(v)); set(i); } }
            case ExpressionStatementTree x -> { switch (x.getExpression()) {
                case AssignmentTree a -> assign(a.getVariable(), () -> { expr(a.getExpression()); conv(T(a.getExpression()), T(a.getVariable())); });
                case CompoundAssignmentTree a -> compound0(a);
                case UnaryTree u -> compound(u.getExpression(), u.getKind(), null);
                case MethodInvocationTree m when m.getMethodSelect().toString().equals("super") -> {}
                default -> discard(x.getExpression()); } }
            case IfTree f -> { cond(f.getCondition()); b(4, 0x40); depth++; stmt(f.getThenStatement()); if (f.getElseStatement() != null) { b(5); stmt(f.getElseStatement()); } b(11); depth--; }
            case WhileLoopTree w -> loop(w.getCondition(), w.getStatement(), List.of(), false);
            case DoWhileLoopTree w -> loop(w.getCondition(), w.getStatement(), List.of(), true);
            case ForLoopTree f -> { f.getInitializer().forEach(Prep::stmt); loop(f.getCondition(), f.getStatement(), f.getUpdate(), false); }
            case ReturnTree r -> { if (r.getExpression() != null) { expr(r.getExpression()); conv(T(r.getExpression()), ret); } b(15); }
            case ThrowTree t -> { expr(t.getExpression()); call("throw", "Object,>v"); b(0); }
            default -> throw new Error(s.getKind() + ""); }
    }
    static TypeMirror ret;
    static void compound0(CompoundAssignmentTree a) {
        if (a.getKind() == Tree.Kind.DIVIDE_ASSIGNMENT && !(a.getExpression() instanceof LiteralTree)) assign(a.getVariable(), () -> { expr(a.getVariable()); expr(a.getExpression()); call("idiv", "i,i,>i"); });
        else compound(a.getVariable(), a.getKind(), a.getExpression()); }
    static void loop(ExpressionTree c, StatementTree body, List<? extends StatementTree> update, boolean post) {
        if (post) { b(3, 0x40); depth++; stmt(body); expr(c); b(0x0D, 0, 11); depth--; return; }
        b(2, 0x40, 3, 0x40); depth += 2; expr(c); b(0x45, 0x0D, 1); stmt(body); update.forEach(Prep::stmt); b(0x0C, 0, 11, 11); depth -= 2;
    }

    static void method(MethodTree m, CompilationUnitTree unit, SourcePositions pos) {
        ExecutableElement x = (ExecutableElement) elems.get(m);
        if (x == null) return;
        var lm = unit.getLineMap(); long p = pos.getStartPosition(unit, m);
        fn = new Fn(); fn.name = name(x); fn.shortName = x.getEnclosingElement() + "." + x.getSimpleName() + "/" + x.getParameters().size(); fn.type = sig(x); if (p < 0) return;
        fn.lines = (int) (lm.getLineNumber(pos.getEndPosition(unit, m)) - lm.getLineNumber(p) + 1);
        out = new ArrayList<>(); slots = new LinkedHashMap<>(); slotTypes = new ArrayList<>(); cold = new ArrayList<>(); tmp = 0; depth = 0; ret = x.getReturnType();
        if (!x.getModifiers().contains(Modifier.STATIC)) slot("this", wt(x.getEnclosingElement().asType()));
        for (var v : m.getParameters()) slot(elems.get(v), wt(T(v)));
        int params = slotTypes.size();
        stmt(m.getBody());
        List<Object> body = out; out = new ArrayList<>(); int n = cold.size();
        // local declarations, grouped by runs
        List<Object[]> runs = new ArrayList<>();
        for (String t : slotTypes.subList(params, slotTypes.size())) { if (!runs.isEmpty() && runs.getLast()[0].equals(t)) runs.getLast()[1] = (int) runs.getLast()[1] + 1; else runs.add(new Object[]{t, 1}); }
        uleb(runs.size()); for (Object[] r : runs) { uleb((int) r[1]); blockType((String) r[0]); }
        for (int i = 0; i < n; i++) b(2, 0x40);
        for (Object o : body) if (o instanceof Cold c) uleb(c.depth + c.k); else out.add(o);
        if (ret.getKind() == TypeKind.VOID) b(15); else b(0);
        for (int k = 0; k < n; k++) { b(11); String[] c = cold.get(k);
            if (c[0].equals("index")) { get(Integer.parseInt(c[1])); get(Integer.parseInt(c[2])); b(0xFB, 15); call("throwIndex", "i,i,>v"); } else call("throwNull", ">v");
            b(0); }
        b(11);
        fn.code = out; fn.x = x; TreeForm.encode(m, x); fns.add(fn);
    }

    /** Compact tree: preorder, one byte per node, locals and small numbers folded into the byte; types are derived again from children and signatures. */
    static class TreeForm {
        static List<Integer> o; static List<String> syms; static Map<Element, Integer> loc;
        static void op(int k) { o.add(k); }
        static void sym(String s) { syms.add(s); o.add(-1); }        // the number is written later, by frequency
        static void encode(MethodTree m, ExecutableElement x) {
            o = new ArrayList<>(); syms = new ArrayList<>(); loc = new HashMap<>();
            for (var v : m.getParameters()) loc.put(elems.get(v), loc.size());
            walk(m.getBody()); fn.tree = o; fn.treeSyms = syms;
        }
        static void all(Iterable<? extends Tree> ts) { for (Tree t : ts) walk(t); }
        static final Map<String, ExecutableElement> fsym = new HashMap<>(); static final Map<String, String> newRet = new HashMap<>(); static int extraCasts, condTypes;
        static void implicit(TypeMirror stored, TypeMirror used) { String a = wt(stored), z = wt(used); if (!a.equals(z) && a.equals("Object") && z.length() > 1) { op(21); sym("t:" + z); extraCasts++; } }
        static void walk(Tree t) {
            switch (t) {
                case IdentifierTree i when !isThis(i) && elems.get(i).getKind() == ElementKind.FIELD -> implicit(elems.get(i).asType(), T(i));
                case MemberSelectTree s when T(s.getExpression()).getKind() != TypeKind.ARRAY -> implicit(elems.get(s).asType(), T(s));
                case ArrayAccessTree a when wt(T(a.getExpression())).equals("Aref") -> implicit(objectType, T(a));
                case MethodInvocationTree m when !m.getMethodSelect().toString().equals("super") -> implicit(((ExecutableElement) elems.get(m)).getReturnType(), T(m));
                case null, default -> {} }
            node(t); }
        static void node(Tree t) {
            switch (t) {
                case null -> op(0);
                case ParenthesizedTree p -> walk(p.getExpression());
                case BlockTree k -> { op(1); all(k.getStatements()); op(2); }
                case ExpressionStatementTree s -> walk(s.getExpression());
                case VariableTree v -> { op(3); sym("t:" + wt(T(v))); loc.put(elems.get(v), loc.size()); walk(v.getInitializer()); }
                case IfTree f -> { op(f.getElseStatement() == null ? 4 : 5); walk(f.getCondition()); walk(f.getThenStatement()); if (f.getElseStatement() != null) walk(f.getElseStatement()); }
                case WhileLoopTree w -> { op(6); walk(w.getCondition()); walk(w.getStatement()); }
                case DoWhileLoopTree w -> { op(7); walk(w.getStatement()); walk(w.getCondition()); }
                case ForLoopTree f -> { op(8); all(f.getInitializer()); op(2); walk(f.getCondition()); walk(f.getStatement()); all(f.getUpdate()); op(2); }
                case ReturnTree r -> { op(r.getExpression() == null ? 9 : 10); if (r.getExpression() != null) walk(r.getExpression()); }
                case ThrowTree r -> { op(11); walk(r.getExpression()); }
                case LiteralTree l -> { Object v = l.getValue(); if (v instanceof Character c) v = (int) c; if (v instanceof Boolean q) v = q ? 1 : 0;
                    if (v == null) op(12); else if (v instanceof String s) { op(13); sym("g:" + s); }
                    else { long n = v instanceof Integer w ? w & 0xFFFFFFFFL : ((Number) v).longValue(); if (v instanceof Integer && n >= 0 && n < 16) op(128 + (int) n); else { op(v instanceof Long ? 14 : 15); do { op((int) (n & 127 | ((n >>> 7) != 0 ? 128 : 0))); n >>>= 7; } while (n != 0); } } }
                case IdentifierTree i -> { Element x = elems.get(i);
                    if (isThis(i)) op(16); else if (x.getKind() == ElementKind.FIELD) op(160 + fieldIndex(x)); else { int k = loc.get(x); if (k < 16) op(144 + k); else { op(17); op(k); } } }
                case MemberSelectTree s -> { if (T(s.getExpression()).getKind() == TypeKind.ARRAY) op(18); else op(176 + fieldIndex(elems.get(s))); walk(s.getExpression()); }
                case ArrayAccessTree a -> { op(19); walk(a.getExpression()); walk(a.getIndex()); }
                case AssignmentTree a -> { op(20); node(a.getVariable()); walk(a.getExpression()); }
                case TypeCastTree c -> { op(21); sym(T(c).getKind() == TypeKind.CHAR ? "t:char" : "t:" + wt(T(c))); walk(c.getExpression()); }
                case ConditionalExpressionTree c -> { op(22); sym("t:" + wt(T(c))); condTypes++; walk(c.getCondition()); walk(c.getTrueExpression()); walk(c.getFalseExpression()); }
                case NewArrayTree n -> { op(23); sym("t:" + wt(T(n))); walk(n.getDimensions().get(0)); }
                case NewClassTree n -> { op(24); String fs = "f:" + elems.get(n).getEnclosingElement() + elems.get(n); fsym.put(fs, (ExecutableElement) elems.get(n)); newRet.put(fs, wt(T(n))); sym(fs); all(n.getArguments()); }
                case MethodInvocationTree m -> { ExecutableElement x = (ExecutableElement) elems.get(m); if (m.getMethodSelect().toString().equals("super")) return;
                    boolean self = !(m.getMethodSelect() instanceof MemberSelectTree) && !x.getModifiers().contains(Modifier.STATIC);
                    op(self ? 25 : 26); fsym.put("f:" + name(x), x); sym("f:" + name(x)); if (!self && !x.getModifiers().contains(Modifier.STATIC)) walk(((MemberSelectTree) m.getMethodSelect()).getExpression()); all(m.getArguments()); }
                case UnaryTree u -> { op(27 + u.getKind().ordinal() % 90); walk(u.getExpression()); }
                case CompoundAssignmentTree a -> { op(27 + a.getKind().ordinal() % 90); node(a.getVariable()); walk(a.getExpression()); }
                case BinaryTree a -> { op(27 + a.getKind().ordinal() % 90); walk(a.getLeftOperand()); walk(a.getRightOperand()); }
                default -> throw new Error(t.getKind() + ""); }
        }
    }

    // ---- writing the module
    static void u(ByteArrayOutputStream o, int v) { while (v > 127) { o.write(v & 127 | 128); v >>>= 7; } o.write(v); }
    static int len(int v) { int n = 1; while (v > 127) { v >>>= 7; n++; } return n; }
    static void sleb(ByteArrayOutputStream o, int v) { while (v > 63) { o.write(v & 127 | 128); v >>= 7; } o.write(v); }
    static void section(ByteArrayOutputStream o, int id, ByteArrayOutputStream s) throws IOException { o.write(id); u(o, s.size()); s.writeTo(o); }
    static int deflate(byte[] x) { Deflater d = new Deflater(9, true); d.setInput(x); d.finish(); byte[] z = new byte[x.length + 100]; return d.deflate(z); }

    public static void main(String[] a) throws Exception {
        trustArrays = a.length > 2; Path dir = Path.of(a[0]);
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler(); var fm = jc.getStandardFileManager(null, null, null);
        JavacTask task = (JavacTask) jc.getTask(null, fm, null, List.of("-proc:none", "-Xlint:none"), null, fm.getJavaFileObjects(dir.resolve("Text.java"), dir.resolve("Numbers.java"), dir.resolve("Items.java"), dir.resolve("Table.java")));
        var units = new ArrayList<CompilationUnitTree>(); task.parse().forEach(units::add); task.analyze();
        Trees trees = Trees.instance(task); ty = task.getTypes(); objectType = task.getElements().getTypeElement("java.lang.Object").asType();
        for (var cu : units) new TreePathScanner<Void, Void>() { public Void scan(Tree t, Void v) { if (t != null) { TreePath p = new TreePath(getCurrentPath() == null ? new TreePath(cu) : getCurrentPath(), t);
            Element e = trees.getElement(p); if (e != null) elems.put(t, e); try { TypeMirror m = trees.getTypeMirror(p); if (m != null) types.put(t, m); } catch (RuntimeException x) {} } return super.scan(t, v); } }.scan(new TreePath(cu), null);
        for (var cu : units) new TreeScanner<Void, Void>() {
            public Void visitClass(ClassTree c, Void v) { Element e = elems.get(c); List<String> f = new ArrayList<>(); for (Element x : e.getEnclosedElements()) if (x.getKind() == ElementKind.FIELD) f.add(wt(x.asType())); structs.put(e.toString(), f); return super.visitClass(c, v); }
            public Void visitMethod(MethodTree m, Void v) { method(m, cu, trees.getSourcePositions()); return null; } }.scan(cu, null);
        // type numbers: 0 Object, 1..2 data arrays, 3..4 array objects, 5 String, classes, function types
        Map<String, Integer> tn = new HashMap<>(Map.of("Object", 0, "DA16", 1, "DAref", 2, "A16", 3, "Aref", 4, "String", 5)); for (String s : structs.keySet()) tn.put(s, tn.size());
        for (Fn f : fns) { funcTypes.add(f.type); imports.remove(f.name); }
        int ft = tn.size(); List<String> fts = new ArrayList<>(funcTypes);
        var T = new ByteArrayOutputStream(); T.write(1); T.write(0x4E); u(T, ft + fts.size());
        T.writeBytes(new byte[]{0x50, 0, 0x5F, 2, 0x7F, 0, 0x7F, 1}); T.writeBytes(new byte[]{0x5E, 0x77, 1}); T.writeBytes(new byte[]{0x5E, 0x63, 0, 1});
        for (int k = 1; k <= 2; k++) T.writeBytes(new byte[]{0x50, 1, 0, 0x5F, 4, 0x7F, 0, 0x7F, 1, 0x7F, 0, 0x64, (byte) k, 0});
        T.writeBytes(new byte[]{0x50, 1, 0, 0x5F, 3, 0x7F, 0, 0x7F, 1, 0x63, 3, 1});
        for (var f : structs.values()) { T.writeBytes(new byte[]{0x50, 1, 0, 0x5F, (byte) (2 + f.size()), 0x7F, 0, 0x7F, 1}); for (String s : f) { val(T, s, tn); T.write(1); } }
        for (String s : fts) { T.write(0x60); String[] p = s.substring(0, s.indexOf('>')).split(","); int n = p[0].isEmpty() ? 0 : p.length; u(T, n); for (int i = 0; i < n; i++) val(T, p[i], tn); String r = s.substring(s.indexOf('>') + 1); if (r.equals("v")) T.write(0); else { T.write(1); val(T, r, tn); } }
        Map<String, Integer> num = new HashMap<>(); tn.forEach((k, v) -> num.put("t:" + k, v));
        var I = new ByteArrayOutputStream(); var globals = new LinkedHashSet<String>(); for (Fn f : fns) for (Object o : f.code) if (o instanceof Hole h && h.sym.startsWith("g:")) globals.add(h.sym);
        u(I, imports.size() + globals.size()); int k = 0;
        for (var e : imports.entrySet()) { num.put("f:" + e.getKey(), k); imp(I, "f" + k++); I.write(0); u(I, ft + fts.indexOf(e.getValue())); }
        int g = 0; for (String s : globals) { num.put(s, g); imp(I, "g" + g++); I.write(3); I.write(0x64); I.write(5); I.write(0); }
        var F = new ByteArrayOutputStream(); u(F, fns.size()); for (Fn f : fns) { num.put("f:" + f.name, k++); u(F, ft + fts.indexOf(f.type)); }
        // symbol numbers by frequency, for the stored forms
        Map<String, Integer> freq = new HashMap<>(), tfreq = new HashMap<>(); for (Fn f : fns) { for (Object o : f.code) if (o instanceof Hole h) freq.merge(h.sym, 1, Integer::sum); for (String s : f.treeSyms) tfreq.merge(s, 1, Integer::sum); }
        Map<String, Integer> hid = rank(freq), tid = rank(tfreq);
        var C = new ByteArrayOutputStream(); u(C, fns.size()); var allCode = new ByteArrayOutputStream(); var stored = new ByteArrayOutputStream(); var trees2 = new ByteArrayOutputStream();
        int[] tot = new int[9]; TreeMap<String, int[]> per = new TreeMap<>(); StringBuilder csv = new StringBuilder("method,lines,wasm,holes,stored,tree,treesyms\n");
        for (Fn f : fns) {
            var code = new ByteArrayOutputStream(); var fixed = new ByteArrayOutputStream(); var hs = new ByteArrayOutputStream(); int holes = 0, holeBytes = 0, last = 0;
            for (Object o : f.code) if (o instanceof Hole h) { Integer v = h.sym.startsWith("c:") ? (Integer) 7 : num.get(h.sym); if (v == null) throw new Error(h.sym); int before = code.size(); if (h.sym.startsWith("f:") || h.sym.startsWith("g:")) u(code, v); else sleb(code, v); holeBytes += code.size() - before; holes++; u(hs, fixed.size() - last); last = fixed.size(); u(hs, hid.get(h.sym)); } else { code.write((Byte) o); fixed.write((Byte) o); }
            u(C, code.size()); code.writeTo(C); code.writeTo(allCode);
            int st = fixed.size() + hs.size() + len(fixed.size()) + len(holes); u(stored, fixed.size()); fixed.writeTo(stored); u(stored, holes); hs.writeTo(stored);
            var tr = new ByteArrayOutputStream(); int si = 0; var it = f.treeSyms.iterator(); // -1 marks a symbol
            for (int x : f.tree) if (x == -1) u(tr, tid.get(it.next())); else tr.write(x); if (it.hasNext()) throw new Error("tree"); u(trees2, tr.size()); tr.writeTo(trees2); int tl = tr.size() + len(tr.size());
            int[] row = {1, f.lines, code.size(), holes, holeBytes, st, tl, f.checks[0], f.checks[1]}; for (int i = 0; i < 9; i++) tot[i] += row[i];
            String cls = f.name.substring(0, f.name.lastIndexOf('.', f.name.indexOf(',') < 0 ? f.name.length() : f.name.indexOf(','))); cls = f.name.replaceAll("^lib\\.(\\w+).*", "$1"); int[] q = per.computeIfAbsent(cls, z -> new int[9]); for (int i = 0; i < 9; i++) q[i] += row[i];
            csv.append(f.shortName.substring(4)).append(',').append(f.lines).append(',').append(code.size()).append(',').append(holes).append(',').append(st).append(',').append(tl).append(',').append(f.treeSyms.size()).append('\n');
        }
        var M = new ByteArrayOutputStream(); M.writeBytes(new byte[]{0, 'a', 's', 'm', 1, 0, 0, 0}); section(M, 1, T); section(M, 2, I); section(M, 3, F); section(M, 10, C); Files.write(Path.of(a[1]), M.toByteArray());
        Files.writeString(Path.of(a[1] + ".csv"), csv);
        per.put("TOTAL", tot); System.out.println("null checks on own array fields " + (trustArrays ? "removed" : "kept"));
        System.out.printf("%-9s %7s %6s %6s %6s %9s %7s %6s %6s %6s %7s %7s%n", "class", "methods", "lines", "wasm", "holes", "holebytes", "stored", "tree", "nulls", "bounds", "st/meth", "tr/meth");
        for (var e : per.entrySet()) { int[] t = e.getValue(); System.out.printf("%-9s %7d %6d %6d %6d %9d %7d %6d %6d %6d %7.1f %7.1f%n", e.getKey(), t[0], t[1], t[2], t[3], t[4], t[5], t[6], t[7], t[8], (double) t[5] / t[0], (double) t[6] / t[0]); }
        System.out.printf("per line: stored %.1f, tree %.1f; symbols: wasm %d, tree %d%n", (double) tot[5] / tot[1], (double) tot[6] / tot[1], freq.size(), tfreq.size());
        System.out.printf("deflate -9: wasm code %d, stored %d, tree %d%n", deflate(allCode.toByteArray()), deflate(stored.toByteArray()), deflate(trees2.toByteArray()));
        Files.write(Path.of(a[1] + ".tree"), trees2.toByteArray()); Files.write(Path.of(a[1] + ".stored"), stored.toByteArray()); Files.write(Path.of(a[1] + ".code"), C.toByteArray());
        System.out.println("extra implicit casts " + TreeForm.extraCasts + ", conditional types " + TreeForm.condTypes);
        List<String> jt = new ArrayList<>(List.of("v", "i", "l", "Object", "String", "A16", "Aref", "DA16", "DAref", "char")); jt.addAll(structs.keySet());
        var R = new StringBuilder("// generated by tool/Prep.java\npub static WASM_TYPE: &[u8] = &["); for (String s : jt) R.append(tn.getOrDefault(s, 0)).append(',');
        R.append("];\npub static FIELDS: &[&[u8]] = &["); for (var f : structs.values()) { R.append("&["); for (String s : f) R.append(jt.indexOf(s)).append(','); R.append("],"); }
        R.append("];\npub static METHODS: &[Sig] = &["); for (Fn f : fns) R.append(sigR(f.x, 0, 0, jt, null)).append(',');
        List<String> fl = new ArrayList<>(TreeForm.fsym.keySet()); Collections.sort(fl);
        R.append("];\npub static FUNCS: &[Sig] = &["); for (String s : fl) { ExecutableElement x = TreeForm.fsym.get(s); boolean nw = TreeForm.newRet.containsKey(s), our = ours(x.getEnclosingElement());
            int n = nw && !our ? num.get("f:new " + x.getEnclosingElement() + x) : num.get("f:" + name(x)); int al = nw && our ? num.get("f:alloc " + TreeForm.newRet.get(s)) : 0;
            R.append(sigR(x, n, al, jt, nw ? (our ? "2:" : "3:") + TreeForm.newRet.get(s) : null)).append(','); }
        String[] ts = new String[tid.size()]; tid.forEach((x, y) -> ts[y] = x);
        R.append("];\npub static SYMS: &[u16] = &["); for (String s : ts) { int v = s.startsWith("t:") ? jt.indexOf(s.substring(2)) : s.startsWith("f:") ? fl.indexOf(s) : num.get(s); if (v < 0) throw new Error(s); R.append(v).append(','); }
        String[] hsy = new String[hid.size()]; hid.forEach((x, y) -> hsy[y] = x);
        R.append("];\npub static HOLES: &[(u16, bool)] = &["); for (String s : hsy) R.append("(" + (s.startsWith("c:") ? 7 : num.get(s)) + "," + (s.startsWith("t:") || s.startsWith("c:")) + "),");
        R.append("];\n"); String[][] h = {{"THROW", "throw"}, {"THROW_NULL", "throwNull"}, {"THROW_INDEX", "throwIndex"}, {"IREM", "irem"}, {"IDIV", "idiv"}, {"CONCAT", "concat"}, {"TO_STR", "lib.Numbers.toStringi,>String"}, {"NEW_REF", "new[]ref"}, {"NEW_CHAR", "new[]char"}};
        for (var q : h) R.append("pub const " + q[0] + ": u32 = " + num.getOrDefault("f:" + q[1], 0) + ";\n");
        for (Tree.Kind q : Tree.Kind.values()) if (q.name().matches(".*(INCREMENT|DECREMENT|MINUS|PLUS|COMPLEMENT|MULTIPLY|DIVIDE|REMAINDER|SHIFT|THAN|EQUAL|EQUAL_TO|AND|OR|ASSIGNMENT)")) R.append("pub const K_" + q + ": u8 = " + (27 + q.ordinal() % 90) + ";\n");
        Files.writeString(Path.of(a[1] + ".rs"), R);
    }
    static String sigR(ExecutableElement x, int n, int alloc, List<String> jt, String nw) {
        int kind = nw != null ? nw.charAt(0) - '0' : x.getModifiers().contains(Modifier.STATIC) ? 0 : 1; StringBuilder p = new StringBuilder(); for (var v : x.getParameters()) p.append(jt.indexOf(wt(v.asType()))).append(',');
        return "Sig{num:" + n + ",alloc:" + alloc + ",kind:" + kind + ",class:" + Math.max(0, jt.indexOf(x.getEnclosingElement().toString())) + ",ret:" + jt.indexOf(nw != null ? nw.substring(2) : wt(x.getReturnType())) + ",params:&[" + p + "]}"; }
    static Map<String, Integer> rank(Map<String, Integer> f) { var l = new ArrayList<>(f.keySet()); l.sort(Comparator.comparing((String s) -> -f.get(s)).thenComparing(s -> s)); Map<String, Integer> r = new HashMap<>(); for (String s : l) r.put(s, r.size()); return r; }
    static void imp(ByteArrayOutputStream o, String n) { o.write(1); o.write('h'); o.write(n.length()); o.writeBytes(n.getBytes()); }
    static void val(ByteArrayOutputStream o, String t, Map<String, Integer> tn) { if (t.equals("i")) o.write(0x7F); else if (t.equals("l")) o.write(0x7E); else { o.write(0x63); sleb(o, tn.get(t)); } }
}
