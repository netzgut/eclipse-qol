package net.netzgut.eclipse.qol.internal.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaModel;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IMember;
import org.eclipse.jdt.core.IMethod;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.ITypeRoot;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.JavaModelException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.core.TestLocator;

/// Finds where Go to test leads: from a class to its tests, from a test to the class under test.
@NullMarked
final class GoToTest {

    /// Where the command starts.
    ///
    /// @param type   the top-level type around the caret
    /// @param member the method, or else the member class, around the caret; `null` outside of both
    record Origin(IType type, @Nullable IMember member) {

        /// The name of the class under test when `type` is a test by name, else `null`.
        @Nullable
        String classUnderTest() {
            String typeName = this.type.getElementName();
            return TestLocator.classUnderTest(typeName);
        }
    }

    /// Present from JUnit 5 on.
    private static final String JUNIT_TEST_ANNOTATION = "org.junit.jupiter.api.Test";

    private GoToTest() {
        // static helpers only
    }

    /// The origin at `offset` in `root`, or `null` when `root` holds no type.
    static @Nullable Origin origin(ITypeRoot root, int offset) throws JavaModelException {
        IJavaElement element = root.getElementAt(offset);
        IType top = null;
        if (element != null) {
            top = topLevelType(element);
        }
        if (top == null) {
            // outside every type, such as in the imports
            top = root.findPrimaryType();
        }
        if (top == null) {
            return null;
        }
        IMember member = null;
        if (element != null) {
            member = member(element, top);
        }
        return new Origin(top, member);
    }

    /// The targets of `origin`, in suffix order, then project order. Each is a member when one matches, else the type.
    /// Empty when there is nothing to go to.
    static List<IMember> targets(Origin origin) throws JavaModelException {
        IType type = origin.type();
        String classUnderTest = origin.classUnderTest();
        boolean fromTest = classUnderTest != null;
        String typeName = type.getElementName();
        List<String> names;
        if (fromTest) {
            names = List.of(classUnderTest);
        }
        else {
            names = TestLocator.testNames(typeName);
        }
        String packageName = type.getPackageFragment().getElementName();
        IJavaProject project = type.getJavaProject();
        List<IType> types = findTypes(project, packageName, names);

        List<IMember> targets = new ArrayList<>(types.size());
        for (IType found : types) {
            IMember target = memberOf(found, origin.member(), fromTest);
            targets.add(target);
        }
        return targets;
    }

    /// Whether JUnit 5 or later is on the classpath of `type`'s project or of a project that depends on it.
    static boolean hasJUnit(IType type) throws JavaModelException {
        IJavaProject project = type.getJavaProject();
        List<IJavaProject> projects = new ArrayList<>();
        projects.add(project);
        projects.addAll(dependents(project));
        for (IJavaProject each : projects) {
            if (each.findType(JUNIT_TEST_ANNOTATION) != null) {
                return true;
            }
        }
        return false;
    }

    /// The source types named `names` in package `packageName`, found from `project` and from every project that has
    /// `project` on its classpath. A Maven or Gradle test folder is in `project`; a Tycho test fragment is a dependent.
    private static List<IType> findTypes(IJavaProject project, String packageName, List<String> names)
        throws JavaModelException {
        List<IJavaProject> projects = new ArrayList<>();
        projects.add(project);
        projects.addAll(dependents(project));

        Map<String, IType> found = new LinkedHashMap<>();
        for (String name : names) {
            for (IJavaProject each : projects) {
                IType type = each.findType(packageName, name);
                if (type != null && type.isBinary() == false) {
                    String handle = type.getHandleIdentifier();
                    found.putIfAbsent(handle, type);
                }
            }
        }
        return List.copyOf(found.values());
    }

    /// The open Java projects whose resolved classpath holds `project`.
    private static List<IJavaProject> dependents(IJavaProject project) throws JavaModelException {
        IJavaModel model = JavaCore.create(ResourcesPlugin.getWorkspace().getRoot());
        IPath path = project.getPath();
        List<IJavaProject> dependents = new ArrayList<>();
        for (IJavaProject candidate : model.getJavaProjects()) {
            boolean isOther = candidate.equals(project) == false;
            if (isOther && candidate.getProject().isOpen() && requires(candidate, path)) {
                dependents.add(candidate);
            }
        }
        return dependents;
    }

    private static boolean requires(IJavaProject candidate, IPath projectPath) throws JavaModelException {
        for (IClasspathEntry entry : candidate.getResolvedClasspath(true)) {
            boolean isProject = entry.getEntryKind() == IClasspathEntry.CPE_PROJECT;
            if (isProject && entry.getPath().equals(projectPath)) {
                return true;
            }
        }
        return false;
    }

    /// The member of `target` that matches `origin`, or `target` itself.
    /// Towards a test, the first method or member class whose name contains the origin's name.
    /// Back from a test, the longest method name the origin's name contains.
    private static IMember memberOf(IType target, @Nullable IMember origin, boolean fromTest)
        throws JavaModelException {
        if (origin == null) {
            return target;
        }
        String originName = origin.getElementName();
        List<IMember> candidates;
        int index;
        if (fromTest) {
            candidates = methods(target);
            List<String> names = names(candidates);
            index = TestLocator.methodUnderTest(originName, names);
        }
        else {
            candidates = new ArrayList<>();
            collectMembers(target, candidates);
            List<String> names = names(candidates);
            index = TestLocator.testMemberFor(originName, names);
        }
        if (index < 0) {
            return target;
        }
        return candidates.get(index);
    }

    /// The methods of `type` itself, constructors left out.
    private static List<IMember> methods(IType type) throws JavaModelException {
        List<IMember> methods = new ArrayList<>();
        for (IMethod method : type.getMethods()) {
            if (method.isConstructor() == false) {
                methods.add(method);
            }
        }
        return methods;
    }

    /// The methods and member classes of `type` and of its member classes, depth first, in source order.
    private static void collectMembers(IType type, List<IMember> members) throws JavaModelException {
        for (IJavaElement child : type.getChildren()) {
            if (child instanceof IMethod method) {
                members.add(method);
            }
            else if (child instanceof IType memberType) {
                members.add(memberType);
                collectMembers(memberType, members);
            }
        }
    }

    private static List<String> names(List<IMember> members) {
        List<String> names = new ArrayList<>(members.size());
        for (IMember member : members) {
            names.add(member.getElementName());
        }
        return names;
    }

    private static @Nullable IType topLevelType(IJavaElement element) {
        IType top = null;
        IJavaElement current = element;
        while (current != null) {
            if (current instanceof IType type) {
                top = type;
            }
            current = current.getParent();
        }
        return top;
    }

    /// The innermost method of a named class around `element`, or else the innermost named member class.
    /// Methods of anonymous and local classes are skipped, because their names say nothing about the test.
    private static @Nullable IMember member(IJavaElement element, IType top) throws JavaModelException {
        IMember memberType = null;
        IJavaElement current = element;
        while (current != null && current.equals(top) == false) {
            if (current instanceof IMethod method && isNamed(method.getDeclaringType())) {
                return method;
            }
            if (memberType == null && current instanceof IType type && isNamed(type)) {
                memberType = type;
            }
            current = current.getParent();
        }
        return memberType;
    }

    private static boolean isNamed(IType type) throws JavaModelException {
        return type.isAnonymous() == false && type.isLocal() == false;
    }
}
