import java.nio.file.*;
import java.util.*;
import org.jetbrains.kotlin.cli.jvm.compiler.*;
import org.jetbrains.kotlin.config.CompilerConfiguration;
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer;
import org.jetbrains.kotlin.com.intellij.psi.*;
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.kotlin.psi.*;
import org.jetbrains.kotlin.lexer.KtTokens;

public class SourceMetrics {
    static final List<String> rows = new ArrayList<>();
    static boolean failed;

    static void report(String kind, int value, int warning, int limit, String location) {
        String level = value > limit ? "ERROR" : value >= warning ? "WARNING" : "OK";
        String row = String.join("\t", level, kind, Integer.toString(value), location);
        rows.add(row);
        if (!location.startsWith("fixture") && !level.equals("OK")) System.out.println(row);
        if (value > limit) failed = true;
    }

    static int decisions(PsiElement node) {
        if (node instanceof KtIfExpression || node instanceof KtLoopExpression ||
            node instanceof KtCatchClause || node instanceof KtContinueExpression ||
            node instanceof KtBreakExpression) return 1;
        if (node instanceof KtWhenEntry entry) return entry.isElse() ? 0 : 1;
        if (node instanceof KtBinaryExpression expr) {
            var op = expr.getOperationToken();
            if (op == KtTokens.ANDAND || op == KtTokens.OROR || op == KtTokens.ELVIS) return 1;
        }
        if (node instanceof KtCallExpression call && call.getCalleeExpression() != null &&
            Set.of("let","run","apply","also","with","forEach","use").contains(
                call.getCalleeExpression().getText())) return 1;
        return 0;
    }

    static void inspect(PsiElement node, String path) {
        int lines = node.getText().split("\n", -1).length;
        if (node instanceof KtFile) report("file", lines, 400, 500, path);
        if (node instanceof KtClassOrObject type)
            report("class", lines, 240, 300, path + ":" + type.getName());
        if (node instanceof KtNamedFunction || node instanceof KtSecondaryConstructor ||
            node instanceof KtPropertyAccessor || node instanceof KtClassInitializer) {
            String name = node instanceof KtNamedFunction fn ? fn.getName() : node.getClass().getSimpleName();
            String where = path + ":" + name + "@" + node.getTextOffset();
            if ("main".equals(name)) report("main", lines, 24, 30, where);
            else report("method", lines, 40, 50, where);
            int complexity = 1;
            for (var child : PsiTreeUtil.collectElements(node, e -> decisions(e) > 0))
                complexity += decisions(child);
            report("complexity", complexity, 12, 15, where);
        }
        for (var child : node.getChildren()) inspect(child, path);
    }

    static void boundary(KtPsiFactory factory, String kind, int warning, int limit,
                         java.util.function.IntFunction<String> source) {
        for (int n : new int[]{warning-1, warning, warning+1, limit-1, limit, limit+1}) {
            var file = factory.createFile("Fixture.kt", source.apply(n));
            if (PsiTreeUtil.findChildOfType(file, PsiErrorElement.class) != null)
                throw new AssertionError(kind);
            inspect(file, "fixture");
            String expected = (n > limit ? "ERROR" : n >= warning ? "WARNING" : "OK")
                + "\t" + kind + "\t" + n + "\t";
            if (failed != (n > limit) || rows.stream().noneMatch(r -> r.startsWith(expected)))
                throw new AssertionError(expected + rows);
            rows.clear();
            failed = false;
        }
    }

    static void fixtures(KtPsiFactory factory) {
        boundary(factory, "file", 400, 500, n -> "val a = 1\n".repeat(n-1) + "val b = 2");
        boundary(factory, "class", 240, 300, n -> "class A {\n" + "init {}\n".repeat(n-2) + "}");
        boundary(factory, "method", 40, 50, n -> "fun f() {\n" + "println(1)\n".repeat(n-2) + "}");
        boundary(factory, "main", 24, 30, n -> "fun main() {\n" + "println(1)\n".repeat(n-2) + "}");
        boundary(factory, "complexity", 12, 15, n -> "fun f() {\n" + "if(true) return\n".repeat(n-1) + "}");
    }

    public static void main(String[] args) throws Exception {
        var disposable = Disposer.newDisposable();
        try {
            var env = KotlinCoreEnvironment.createForProduction(disposable,
                new CompilerConfiguration(), EnvironmentConfigFiles.JVM_CONFIG_FILES);
            var factory = new KtPsiFactory(env.getProject(), false);
            fixtures(factory);
            for (String module : args) {
                try (var files = Files.walk(Path.of(module, "src/main"))) {
                    for (var path : files.filter(p -> p.toString().endsWith(".kt")).sorted().toList()) {
                        var file = factory.createFile(path.getFileName().toString(), Files.readString(path));
                        if (PsiTreeUtil.findChildOfType(file, PsiErrorElement.class) != null)
                            throw new IllegalArgumentException("Invalid Kotlin: " + path);
                        inspect(file, path.toString());
                    }
                }
            }
            Files.createDirectories(Path.of("build/reports"));
            Files.write(Path.of("build/reports/metrics.tsv"), rows);
            if (failed || rows.isEmpty()) throw new IllegalStateException("Source metrics failed");
        } finally {
            Disposer.dispose(disposable);
        }
    }
}
