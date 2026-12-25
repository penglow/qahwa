import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.util.*;
import java.util.stream.*;
import javax.lang.model.type.*;
import javax.tools.*;

/**
 * Prints for each file given what javac says about types: `== path`, then a line `line type` for every `var`
 * and a line `line:column key` for every error. Nothing is run. `qahwac types` prints the same.
 */
class Types {
    public static void main(String[] paths) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        for (var path : paths) {
            System.out.println("== " + path);
            var problems = new DiagnosticCollector<JavaFileObject>();
            try (var files = compiler.getStandardFileManager(null, null, null)) {
                var options = List.of("-XDrawDiagnostics", "-proc:none", "-Xlint:none", "-Xmaxerrs", "100000");
                var task = (JavacTask) compiler.getTask(new StringWriter(), files, problems, options, null, files.getJavaFileObjects(path));
                var units = task.parse();
                task.analyze();
                for (var unit : units) new Printer(Trees.instance(task), unit).scan(unit, null);
            } catch (RuntimeException | StackOverflowError e) {
                System.out.println("crash");
                continue;
            }
            for (var d : problems.getDiagnostics())
                if (d.getKind() == Diagnostic.Kind.ERROR)
                    System.out.println(d.getLineNumber() + ":" + d.getColumnNumber() + " " + d.getCode().replace("compiler.err.", ""));
        }
    }

    static String show(TypeMirror type) {
        return switch (type) {
            case IntersectionType t -> t.getBounds().stream().map(Types::show).filter(s -> !s.equals("Object")).collect(Collectors.joining("&"));
            case DeclaredType t -> {
                var outer = t.getEnclosingType() instanceof DeclaredType o ? show(o) : "";
                var args = t.getTypeArguments().isEmpty() ? "" : t.getTypeArguments().stream().map(Types::show).collect(Collectors.joining(",", "<", ">"));
                yield (outer.contains("<") ? outer + "." : "") + t.asElement().getSimpleName() + args;
            }
            case ArrayType t -> show(t.getComponentType()) + "[]";
            case WildcardType t when t.getExtendsBound() != null -> "? extends " + show(t.getExtendsBound());
            case WildcardType t when t.getSuperBound() != null -> "? super " + show(t.getSuperBound());
            case WildcardType t -> "?";
            default -> type.toString();
        };
    }

    static class Printer extends TreePathScanner<Void, Void> {
        final Trees trees;
        final CompilationUnitTree unit;
        final CharSequence source;

        Printer(Trees trees, CompilationUnitTree unit) throws IOException {
            this.trees = trees;
            this.unit = unit;
            source = unit.getSourceFile().getCharContent(true);
        }

        @Override public Void visitVariable(VariableTree tree, Void v) {
            int start = (int) trees.getSourcePositions().getStartPosition(unit, tree);
            if (start >= 0 && source.toString().startsWith("var ", start)) {
                var type = trees.getTypeMirror(getCurrentPath());
                System.out.println(unit.getLineMap().getLineNumber(start) + " " + (type.getKind() == TypeKind.ERROR ? "error" : show(type)));
            }
            return super.visitVariable(tree, v);
        }
    }
}
