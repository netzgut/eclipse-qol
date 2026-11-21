package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.FieldDeclaration;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.TypeDeclaration;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@NullMarked
class TypeLabelsTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # declared type                                                           | max | label
        String                                                                    | 40  | String
        int[][]                                                                   | 40  | int[][]
        java.util.List<String>                                                    | 40  | List<String>
        java.util.Map.Entry<String, Integer>                                      | 40  | Map.Entry<String, Integer>
        java.util.List<? extends Number>                                          | 40  | List<? extends Number>
        java.util.List<? super Integer>                                           | 40  | List<? super Integer>
        java.util.Map<String, java.util.List<java.util.Map.Entry<Integer, Long>>> | 40  | Map<String, List<Map.Entry<…>>>
        java.util.Map<String, java.util.List<java.util.Map.Entry<Integer, Long>>> | 25  | Map<String, List<…>>
        java.util.Map<String, java.util.List<java.util.Map.Entry<Integer, Long>>> | 12  | Map<…>
        java.util.Map<String, java.util.List<java.util.Map.Entry<Integer, Long>>> | 5   | Ma...
        """)
    void labelsWithSimpleNamesAndCollapsesTheInnermostArguments(String declared, int max, String expected) {
        // ARRANGE
        ITypeBinding type = fieldType(declared);

        // ACT
        String label = TypeLabels.label(type, max);

        // ASSERT
        assertEquals(expected, label);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # declared type         | qualified
        java.util.List<String>  | java.util.List<java.lang.String>
        """)
    void qualifiesTheTooltip(String declared, String expected) {
        // ARRANGE
        ITypeBinding type = fieldType(declared);

        // ACT
        String qualified = TypeLabels.qualified(type);

        // ASSERT
        assertEquals(expected, qualified);
    }

    private static ITypeBinding fieldType(String declared) {
        CompilationUnit ast = Parsing.parseWithBindings("class Foo { " + declared + " field; }");
        AbstractTypeDeclaration foo = (AbstractTypeDeclaration) ast.types().getFirst();
        FieldDeclaration field = ((TypeDeclaration) foo).getFields()[0];
        return field.getType().resolveBinding();
    }
}
