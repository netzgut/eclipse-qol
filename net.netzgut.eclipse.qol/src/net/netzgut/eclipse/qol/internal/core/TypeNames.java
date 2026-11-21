package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.core.dom.ArrayType;
import org.eclipse.jdt.core.dom.IntersectionType;
import org.eclipse.jdt.core.dom.Name;
import org.eclipse.jdt.core.dom.NameQualifiedType;
import org.eclipse.jdt.core.dom.ParameterizedType;
import org.eclipse.jdt.core.dom.PrimitiveType;
import org.eclipse.jdt.core.dom.QualifiedName;
import org.eclipse.jdt.core.dom.QualifiedType;
import org.eclipse.jdt.core.dom.SimpleName;
import org.eclipse.jdt.core.dom.SimpleType;
import org.eclipse.jdt.core.dom.SingleVariableDeclaration;
import org.eclipse.jdt.core.dom.Type;
import org.eclipse.jdt.core.dom.UnionType;
import org.eclipse.jdt.core.dom.WildcardType;
import org.jspecify.annotations.NullMarked;

/// Short type names from syntax, without bindings.
@NullMarked
final class TypeNames {

    private TypeNames() {
        // static helpers only
    }

    /// The simple name of `type` without type arguments, such as `List` for `java.util.List<String>`.
    /// Arrays keep their brackets, union and intersection types their parts.
    static String simpleErasure(Type type) {
        return switch (type) {
            case PrimitiveType primitive -> primitive.getPrimitiveTypeCode().toString();
            case SimpleType simple -> lastSegment(simple.getName());
            case QualifiedType qualified -> qualified.getName().getIdentifier();
            case NameQualifiedType nameQualified -> nameQualified.getName().getIdentifier();
            case ParameterizedType parameterized -> simpleErasure(parameterized.getType());
            case ArrayType array -> simpleErasure(array.getElementType()) + "[]".repeat(array.getDimensions());
            case UnionType union -> join(union.types(), " | ");
            case IntersectionType intersection -> join(intersection.types(), " & ");
            case WildcardType _ -> "?";
            default -> type.toString();
        };
    }

    /// The parameter's type as [#simpleErasure(Type)], with extra dimensions and `...` for varargs.
    static String simpleErasure(SingleVariableDeclaration parameter) {
        String type = simpleErasure(parameter.getType()) + "[]".repeat(parameter.getExtraDimensions());
        if (parameter.isVarargs()) {
            return type + "...";
        }
        return type;
    }

    private static String lastSegment(Name name) {
        if (name instanceof QualifiedName qualified) {
            return qualified.getName().getIdentifier();
        }
        return ((SimpleName) name).getIdentifier();
    }

    private static String join(List<?> types, String separator) {
        List<String> names = new ArrayList<>();
        for (Object each : types) {
            if (each instanceof Type type) {
                names.add(simpleErasure(type));
            }
        }
        return String.join(separator, names);
    }
}
