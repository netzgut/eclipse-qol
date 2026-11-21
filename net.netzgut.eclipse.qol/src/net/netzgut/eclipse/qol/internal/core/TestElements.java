package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.Annotation;
import org.eclipse.jdt.core.dom.BodyDeclaration;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.IAnnotationBinding;
import org.eclipse.jdt.core.dom.IBinding;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.MethodDeclaration;
import org.eclipse.jdt.core.dom.Modifier;
import org.eclipse.jdt.core.dom.TypeDeclaration;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// The JUnit tests in a compilation unit: test methods, and the classes that hold them.
@NullMarked
public final class TestElements {

    /// JUnit 5 and later annotations that make a method a test. JUnit 4 is not supported.
    private static final Set<String> TEST_ANNOTATIONS = Set.of("org.junit.jupiter.api.Test",
                                                               "org.junit.jupiter.params.ParameterizedTest",
                                                               "org.junit.jupiter.api.RepeatedTest",
                                                               "org.junit.jupiter.api.TestFactory",
                                                               "org.junit.jupiter.api.TestTemplate");

    /// One test method.
    ///
    /// @param header     offset the Run line goes above: the first annotation or modifier
    /// @param project    name of the Java project, or `""` when the AST has none
    /// @param className  binary name of the declaring class, such as `p.FooTest$Nested`
    /// @param name       the method name
    /// @param handle     the method's Java element handle, or `null` without one
    /// @param sourceHash [TestResults#hash(String)] of the method's current source
    public record TestMethod(int header,
                             String project,
                             String className,
                             String name,
                             @Nullable String handle,
                             int sourceHash) {}

    /// One class that holds tests, itself or in its member classes.
    ///
    /// @param header    offset the Run line goes above
    /// @param className binary name
    /// @param handle    the type's Java element handle, or `null` without one
    /// @param methods   its own test methods and those of its member classes, which a run of it includes
    public record TestClass(int header, String className, @Nullable String handle, List<TestMethod> methods) {}

    /// The test classes and test methods of `ast`, classes first in each type, in source order.
    public record Tests(List<TestClass> classes, List<TestMethod> methods) {}

    private TestElements() {
        // static helpers only
    }

    public static Tests find(CompilationUnit ast, String source) {
        String project = projectName(ast);
        List<TestClass> classes = new ArrayList<>();
        List<TestMethod> methods = new ArrayList<>();
        for (Object each : ast.types()) {
            if (each instanceof TypeDeclaration type) {
                collect(type, project, source, classes, methods);
            }
        }
        return new Tests(List.copyOf(classes), List.copyOf(methods));
    }

    /// Adds `type` and its member types to `classes` and `methods`, each class before its members.
    /// Returns the test methods of `type` and its members, which a run of `type` includes.
    private static List<TestMethod> collect(TypeDeclaration type,
                                            String project,
                                            String source,
                                            List<TestClass> classes,
                                            List<TestMethod> methods) {
        ITypeBinding binding = type.resolveBinding();
        String className = binaryName(type, binding);
        // an abstract class or an interface cannot be launched, nor can its methods on their own
        boolean launchable = type.isInterface() == false && Modifier.isAbstract(type.getModifiers()) == false;

        List<TestMethod> own = new ArrayList<>();
        for (MethodDeclaration method : type.getMethods()) {
            if (isTest(method)) {
                own.add(testMethod(method, project, className, source));
            }
        }
        int classPosition = classes.size();
        if (launchable) {
            methods.addAll(own);
        }

        List<TestMethod> all = new ArrayList<>(own);
        for (TypeDeclaration member : type.getTypes()) {
            all.addAll(collect(member, project, source, classes, methods));
        }
        if (launchable && all.isEmpty() == false) {
            classes.add(classPosition, new TestClass(header(type), className, handle(binding), List.copyOf(all)));
        }
        return all;
    }

    /// The name of the Java project `ast` belongs to, or `""` when it was parsed from a string.
    private static String projectName(CompilationUnit ast) {
        IJavaElement element = ast.getJavaElement();
        if (element == null) {
            return "";
        }
        IJavaProject project = element.getJavaProject();
        if (project == null) {
            return "";
        }
        return project.getElementName();
    }

    private static TestMethod testMethod(MethodDeclaration method, String project, String className, String source) {
        int start = method.getStartPosition();
        String text = source.substring(start, start + method.getLength());
        String handle = handle(method.resolveBinding());
        return new TestMethod(header(method),
                              project,
                              className,
                              method.getName().getIdentifier(),
                              handle,
                              TestResults.hash(text));
    }

    private static boolean isTest(MethodDeclaration method) {
        for (Object each : method.modifiers()) {
            if (each instanceof Annotation annotation && isTestAnnotation(annotation)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTestAnnotation(Annotation annotation) {
        IAnnotationBinding binding = annotation.resolveAnnotationBinding();
        if (binding != null && binding.getAnnotationType() != null) {
            ITypeBinding annotationType = binding.getAnnotationType();
            return isTestAnnotationType(annotationType, new HashSet<>());
        }
        // unresolved: compare by name
        String name = annotation.getTypeName().getFullyQualifiedName();
        for (String testAnnotation : TEST_ANNOTATIONS) {
            if (testAnnotation.equals(name) || testAnnotation.endsWith("." + name)) {
                return true;
            }
        }
        return false;
    }

    /// Whether `type` is a test annotation, or carries one through its own annotations, at any depth.
    /// JUnit counts such a composed annotation, such as `@IntegrationTest` carrying `@Test`, as the test annotation.
    /// `visited` ends the walk at annotations that carry themselves, such as `@Documented`.
    private static boolean isTestAnnotationType(ITypeBinding type, Set<String> visited) {
        String name = type.getQualifiedName();
        if (TEST_ANNOTATIONS.contains(name)) {
            return true;
        }
        if (visited.add(name) == false) {
            return false;
        }
        for (IAnnotationBinding meta : type.getAnnotations()) {
            ITypeBinding metaType = meta.getAnnotationType();
            if (metaType != null && isTestAnnotationType(metaType, visited)) {
                return true;
            }
        }
        return false;
    }

    /// The first annotation or modifier, so the Run line sits above `@Test` and below the Javadoc.
    private static int header(BodyDeclaration declaration) {
        List<?> modifiers = declaration.modifiers();
        if (modifiers.isEmpty() == false && modifiers.getFirst() instanceof ASTNode first) {
            return first.getStartPosition();
        }
        if (declaration instanceof MethodDeclaration method) {
            return method.getName().getStartPosition();
        }
        if (declaration instanceof TypeDeclaration type) {
            return type.getName().getStartPosition();
        }
        return declaration.getStartPosition();
    }

    private static String binaryName(TypeDeclaration type, @Nullable ITypeBinding binding) {
        if (binding != null && binding.getBinaryName() != null) {
            return binding.getBinaryName();
        }
        String name = type.getName().getIdentifier();
        if (type.getParent() instanceof TypeDeclaration outer) {
            return binaryName(outer, outer.resolveBinding()) + "$" + name;
        }
        if (type.getRoot() instanceof CompilationUnit unit && unit.getPackage() != null) {
            return unit.getPackage().getName().getFullyQualifiedName() + "." + name;
        }
        return name;
    }

    private static @Nullable String handle(@Nullable IBinding binding) {
        if (binding == null) {
            return null;
        }
        IJavaElement element = binding.getJavaElement();
        if (element == null) {
            return null;
        }
        return element.getHandleIdentifier();
    }
}
