package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.ArrayCreation;
import org.eclipse.jdt.core.dom.BooleanLiteral;
import org.eclipse.jdt.core.dom.CastExpression;
import org.eclipse.jdt.core.dom.CharacterLiteral;
import org.eclipse.jdt.core.dom.ClassInstanceCreation;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.EnhancedForStatement;
import org.eclipse.jdt.core.dom.Expression;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.IVariableBinding;
import org.eclipse.jdt.core.dom.NumberLiteral;
import org.eclipse.jdt.core.dom.ParenthesizedExpression;
import org.eclipse.jdt.core.dom.SimpleName;
import org.eclipse.jdt.core.dom.SingleVariableDeclaration;
import org.eclipse.jdt.core.dom.StringLiteral;
import org.eclipse.jdt.core.dom.TextBlock;
import org.eclipse.jdt.core.dom.Type;
import org.eclipse.jdt.core.dom.VariableDeclarationExpression;
import org.eclipse.jdt.core.dom.VariableDeclarationFragment;
import org.eclipse.jdt.core.dom.VariableDeclarationStatement;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// Type hints after `var`: the inferred type follows the variable's name.
///
/// ```
/// var people: List<Person> = loadPeople();
/// ```
@NullMarked
public final class VarHints implements HintSource {

    private static final String SEPARATOR = ": ";

    @Override
    public boolean isEnabled(Settings settings) {
        return settings.varHints();
    }

    @Override
    public List<Hint> hints(CompilationUnit ast, String source, Settings settings) {
        Collector collector = new Collector(settings);
        ast.accept(collector);
        return List.copyOf(collector.hints);
    }

    /// Whether the line shows the type already: a constructor call, an array creation, a cast or a literal.
    static boolean showsType(@Nullable Expression initializer) {
        Expression expression = initializer;
        while (expression instanceof ParenthesizedExpression parenthesized) {
            expression = parenthesized.getExpression();
        }
        return expression instanceof ClassInstanceCreation
               || expression instanceof ArrayCreation
               || expression instanceof CastExpression
               || expression instanceof StringLiteral
               || expression instanceof TextBlock
               || expression instanceof NumberLiteral
               || expression instanceof CharacterLiteral
               || expression instanceof BooleanLiteral;
    }

    private static final class Collector extends ASTVisitor {

        private final Settings   settings;
        private final List<Hint> hints = new ArrayList<>();

        Collector(Settings settings) {
            this.settings = settings;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(VariableDeclarationStatement node) {
            addFragments(node.getType(), node.fragments());
            return true;
        }

        /// `for (var i = 0; ...)` and the resources of `try`.
        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(VariableDeclarationExpression node) {
            addFragments(node.getType(), node.fragments());
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(EnhancedForStatement node) {
            SingleVariableDeclaration parameter = node.getParameter();
            if (parameter.getType().isVar()) {
                add(parameter.getName(), parameter.resolveBinding());
            }
            return true;
        }

        private void addFragments(Type type, List<?> fragments) {
            if (type.isVar() == false) {
                return;
            }
            for (Object each : fragments) {
                if (each instanceof VariableDeclarationFragment fragment) {
                    boolean obvious = this.settings.hideObviousVar() && showsType(fragment.getInitializer());
                    if (obvious == false) {
                        add(fragment.getName(), fragment.resolveBinding());
                    }
                }
            }
        }

        private void add(SimpleName name, @Nullable IVariableBinding variable) {
            if (variable == null) {
                return;
            }
            ITypeBinding type = variable.getType();
            if (type == null || type.isRecovered()) {
                return;
            }
            int afterName = name.getStartPosition() + name.getLength();
            String label = SEPARATOR + TypeLabels.label(type, this.settings.maxLabelLength());
            this.hints.add(new Hint(afterName, Placement.INLINE, label, TypeLabels.qualified(type), TypeLabels.open(type)));
        }
    }
}
