package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.dom.AST;
import org.eclipse.jdt.core.dom.ASTParser;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.junit.JUnitCore;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

import net.netzgut.eclipse.qol.internal.core.TestElements;
import net.netzgut.eclipse.qol.internal.core.TestElements.TestMethod;

/// Finding tests in a real Java project with JUnit on its classpath, where annotation types resolve.
@NullMarked
class TestElementsInProjectTest {

    private static final String INTEGRATION_TEST = """
        package p;

        import java.lang.annotation.Retention;
        import java.lang.annotation.RetentionPolicy;
        import org.junit.jupiter.api.Test;

        @Test
        @Retention(RetentionPolicy.RUNTIME)
        @interface IntegrationTest {}
        """;

    private static final String SLOW_INTEGRATION_TEST = """
        package p;

        import java.lang.annotation.Retention;
        import java.lang.annotation.RetentionPolicy;

        @IntegrationTest
        @Retention(RetentionPolicy.RUNTIME)
        @interface SlowIntegrationTest {}
        """;

    // @Documented carries @Documented itself, so a walk over meta-annotations must end
    private static final String HELPER = """
        package p;

        import java.lang.annotation.Documented;

        @Documented
        @interface Helper {}
        """;

    private static final String FOO_TEST = """
        package p;

        import org.junit.jupiter.api.Test;

        class FooTest {

            @Test
            void plain() {}

            @IntegrationTest
            void composed() {}

            @SlowIntegrationTest
            void composedTwice() {}

            @Helper
            void helper() {}
        }
        """;

    @Test
    void findsTestsThroughComposedAnnotations() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = openFooTest("elements-composed")) {
            CompilationUnit ast = parse(fixture);

            // ACT
            List<TestMethod> methods = TestElements.find(ast, FOO_TEST).methods();

            // ASSERT
            List<String> names = methods.stream().map(TestMethod::name).toList();
            assertEquals(List.of("plain", "composed", "composedTwice"), names);
        }
    }

    @Test
    void namesTheProjectOfEachTestMethod() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = openFooTest("elements-project")) {
            CompilationUnit ast = parse(fixture);

            // ACT
            List<TestMethod> methods = TestElements.find(ast, FOO_TEST).methods();

            // ASSERT
            List<String> projects = methods.stream().map(TestMethod::project).distinct().toList();
            assertEquals(List.of("elements-project"), projects);
        }
    }

    private static JavaEditorFixture openFooTest(String projectName) throws CoreException {
        IClasspathEntry junit = JavaCore.newContainerEntry(JUnitCore.JUNIT6_CONTAINER_PATH);
        Map<String, String> annotations = Map.of("IntegrationTest.java", INTEGRATION_TEST,
                                                 "SlowIntegrationTest.java", SLOW_INTEGRATION_TEST,
                                                 "Helper.java", HELPER);
        return JavaEditorFixture.open(projectName, "FooTest.java", FOO_TEST, annotations, List.of(junit));
    }

    private static CompilationUnit parse(JavaEditorFixture fixture) {
        IFile file = fixture.project.getFile("src/p/FooTest.java");
        ICompilationUnit unit = (ICompilationUnit) JavaCore.create(file);
        ASTParser parser = ASTParser.newParser(AST.getJLSLatest());
        parser.setSource(unit);
        parser.setResolveBindings(true);
        return (CompilationUnit) parser.createAST(null);
    }
}
