package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// Labels for the type hints: simple names with their type arguments.
///
/// A label longer than the maximum loses its innermost type arguments first:
/// `Map<String, List<Map.Entry<Person, Integer>>>` becomes `Map<String, List<…>>`.
@NullMarked
public final class TypeLabels {

    static final String COLLAPSED = "…";

    private TypeLabels() {
        // static helpers only
    }

    /// The label for `type`, at most `maxLength` characters long.
    public static String label(ITypeBinding type, int maxLength) {
        int depth = depth(type);
        while (depth >= 0) {
            String label = format(type, depth);
            if (label.length() <= maxLength) {
                return label;
            }
            depth--;
        }
        return Strings.truncate(format(type, 0), maxLength);
    }

    /// The fully qualified name, for the tooltip.
    public static String qualified(ITypeBinding type) {
        if (type.isAnonymous()) {
            return format(type, Integer.MAX_VALUE);
        }
        return type.getQualifiedName();
    }

    /// The click that opens `type`, or `null` when it has no element, such as a primitive.
    public static Click.@Nullable OpenType open(ITypeBinding type) {
        ITypeBinding target = type;
        while (target.isArray()) {
            target = target.getElementType();
        }
        if (target.isPrimitive() || target.isTypeVariable() || target.isWildcardType() || target.isCapture()) {
            return null;
        }
        IJavaElement element = target.getErasure().getJavaElement();
        if (element == null) {
            return null;
        }
        return new Click.OpenType(element.getHandleIdentifier());
    }

    /// The nesting depth of type arguments: 0 for `String`, 1 for `List<String>`.
    private static int depth(ITypeBinding type) {
        int deepest = 0;
        for (ITypeBinding argument : arguments(type)) {
            deepest = Math.max(deepest, depth(argument) + 1);
        }
        return deepest;
    }

    /// The type arguments and bounds that [#format(ITypeBinding, int)] shows inside `<>` or after `extends`.
    private static List<ITypeBinding> arguments(ITypeBinding type) {
        List<ITypeBinding> arguments = new ArrayList<>();
        if (type.isCapture() || type.isWildcardType()) {
            ITypeBinding bound = wildcardBound(type);
            if (bound != null) {
                arguments.addAll(arguments(bound));
            }
            return arguments;
        }
        if (type.isArray()) {
            return arguments(type.getElementType());
        }
        for (ITypeBinding argument : type.getTypeArguments()) {
            arguments.add(argument);
        }
        return arguments;
    }

    /// Formats `type` with type arguments down to `depth` levels; deeper ones become [#COLLAPSED].
    private static String format(ITypeBinding type, int depth) {
        if (type.isCapture()) {
            return format(type.getWildcard(), depth);
        }
        if (type.isWildcardType()) {
            return wildcard(type, depth);
        }
        if (type.isArray()) {
            return format(type.getElementType(), depth) + "[]".repeat(type.getDimensions());
        }
        if (type.isIntersectionType()) {
            return join(type.getTypeBounds(), " & ", depth);
        }
        if (type.isAnonymous()) {
            return "new " + format(anonymousSuper(type), depth) + "() {...}";
        }
        String name = simpleName(type);
        ITypeBinding[] arguments = type.getTypeArguments();
        if (arguments.length == 0) {
            return name;
        }
        if (depth <= 0) {
            return name + "<" + COLLAPSED + ">";
        }
        return name + "<" + join(arguments, ", ", depth - 1) + ">";
    }

    private static String wildcard(ITypeBinding wildcard, int depth) {
        ITypeBinding bound = wildcardBound(wildcard);
        if (bound == null) {
            return "?";
        }
        String keyword = " super ";
        if (wildcard.isUpperbound()) {
            keyword = " extends ";
        }
        return "?" + keyword + format(bound, depth);
    }

    private static @Nullable ITypeBinding wildcardBound(ITypeBinding type) {
        ITypeBinding wildcard = type;
        if (type.isCapture()) {
            wildcard = type.getWildcard();
        }
        return wildcard.getBound();
    }

    private static ITypeBinding anonymousSuper(ITypeBinding anonymous) {
        ITypeBinding[] interfaces = anonymous.getInterfaces();
        if (interfaces.length > 0) {
            return interfaces[0];
        }
        return anonymous.getSuperclass();
    }

    /// The name with its enclosing types, such as `Map.Entry`, without type arguments.
    private static String simpleName(ITypeBinding type) {
        ITypeBinding erasure = type.getErasure();
        String name = erasure.getName();
        ITypeBinding declaring = erasure.getDeclaringClass();
        if (erasure.isMember() && declaring != null) {
            return simpleName(declaring) + "." + name;
        }
        return name;
    }

    private static String join(ITypeBinding[] types, String separator, int depth) {
        List<String> parts = new ArrayList<>();
        for (ITypeBinding each : types) {
            parts.add(format(each, depth));
        }
        return String.join(separator, parts);
    }
}
