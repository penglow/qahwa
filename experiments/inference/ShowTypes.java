import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.file.*;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.*;

/**
 * Asks the real javac for the type it gave to every call, lambda, method reference, conditional
 * and `var`, through the public compiler API (jdk.compiler: com.sun.source.*).
 *
 *   java ShowTypes.java File.java...
 *
 * Each line is: line:column  kind  type  |  source text
 * For a call, the method type after inference is printed too.
 */
class ShowTypes {
    public static void main(String[] args) throws Exception {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        for (String name : args) {
            var problems = new DiagnosticCollector<JavaFileObject>();
            try (var files = javac.getStandardFileManager(null, null, null)) {
                var task = (JavacTask) javac.getTask(null, files, problems,
                        List.of("-XDrawDiagnostics", "-proc:none", "-Xlint:unchecked", "-implicit:none"),
                        null, files.getJavaFileObjects(Path.of(name)));
                var units = task.parse();
                task.analyze();
                System.out.println("== " + Path.of(name).getFileName());
                for (var unit : units) new Printer(Trees.instance(task), unit).scan(unit, null);
            }
            for (var d : problems.getDiagnostics())
                System.out.println("  " + d.getLineNumber() + ":" + d.getColumnNumber() + "  "
                        + d.getKind() + "  " + d.getCode() + "  "
                        + d.getMessage(Locale.ROOT).replaceAll("\\s+", " "));
        }
    }

    static class Printer extends TreePathScanner<Void, Void> {
        final Trees trees;
        final CompilationUnitTree unit;
        final Map<String, Integer> numbers = new HashMap<>();
        final String source;

        Printer(Trees trees, CompilationUnitTree unit) throws java.io.IOException {
            this.source = unit.getSourceFile().getCharContent(true).toString();
            this.trees = trees;
            this.unit = unit;
        }

        /** javac numbers captures by hash code; number them by first appearance instead. */
        String shorten(Object type) {
            var m = java.util.regex.Pattern.compile("capture#(\\d+)").matcher(String.valueOf(type));
            return m.replaceAll(r -> "capture#" + numbers.computeIfAbsent(r.group(1), k -> numbers.size() + 1))
                    .replaceAll("\\b(java\\.lang|java\\.util\\.function|java\\.util\\.stream|java\\.util|java\\.io)\\.(?=[A-Z])", "");
        }

        void show(Tree tree, String kind, String extra) {
            long pos = trees.getSourcePositions().getStartPosition(unit, tree);
            if (pos < 0) return;
            var lines = unit.getLineMap();
            TypeMirror type = trees.getTypeMirror(getCurrentPath());
            String text = tree.toString().replaceAll("\\s+", " ");
            if (text.length() > 70) text = text.substring(0, 67) + "...";
            System.out.printf("  %d:%d  %-7s %s%s  |  %s%n", lines.getLineNumber(pos), lines.getColumnNumber(pos),
                    kind, shorten(type), extra, text);
            bounds(type, new HashSet<>());
        }

        /** Captured variables print as "capture#1 of ? extends X"; also show their bounds. */
        void bounds(TypeMirror type, Set<String> seen) {
            if (type instanceof DeclaredType d) for (var a : d.getTypeArguments()) bounds(a, seen);
            if (type instanceof TypeVariable v && v.toString().startsWith("capture#") && seen.add(v.toString()))
                System.out.printf("         where %s: lower %s, upper %s%n", shorten(v), shorten(v.getLowerBound()),
                        shorten(v.getUpperBound()));
        }

        @Override public Void visitMethodInvocation(MethodInvocationTree t, Void v) {
            var select = new TreePath(getCurrentPath(), t.getMethodSelect());
            if (t.toString().equals("super()")) return null;
            show(t, "call", "   via " + shorten(trees.getTypeMirror(select)) + " of " + declared(select));
            return super.visitMethodInvocation(t, v);
        }

        String declared(TreePath path) {
            Element e = trees.getElement(path);
            return e == null ? "?" : shorten(e);
        }

        @Override public Void visitNewClass(NewClassTree t, Void v) {
            show(t, "new", "");
            return super.visitNewClass(t, v);
        }

        @Override public Void visitLambdaExpression(LambdaExpressionTree t, Void v) {
            show(t, "lambda", "");
            return super.visitLambdaExpression(t, v);
        }

        @Override public Void visitMemberReference(MemberReferenceTree t, Void v) {
            show(t, "mref", "   to " + declared(getCurrentPath()));
            return super.visitMemberReference(t, v);
        }

        @Override public Void visitConditionalExpression(ConditionalExpressionTree t, Void v) {
            show(t, "?:", "");
            return super.visitConditionalExpression(t, v);
        }

        @Override public Void visitVariable(VariableTree t, Void v) {
            int start = (int) trees.getSourcePositions().getStartPosition(unit, t);
            boolean inferred = start >= 0 && source.startsWith("var ", start)
                    || getCurrentPath().getParentPath().getLeaf() instanceof LambdaExpressionTree;
            if (inferred) show(t, "var", "");
            return super.visitVariable(t, v);
        }
    }
}
