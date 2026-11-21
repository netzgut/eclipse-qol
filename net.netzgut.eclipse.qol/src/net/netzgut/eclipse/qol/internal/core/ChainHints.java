package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.Expression;
import org.eclipse.jdt.core.dom.FieldDeclaration;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.MethodInvocation;
import org.eclipse.jdt.core.dom.VariableDeclarationExpression;
import org.eclipse.jdt.core.dom.VariableDeclarationFragment;
import org.eclipse.jdt.core.dom.VariableDeclarationStatement;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// Type hints in call chains over several lines: each line ends in the type its call returns.
///
/// ```
/// List<String> names = people.stream()      Stream<Person>
///         .filter(Person::isActive)         Stream<Person>
///         .map(Person::name)                Stream<String>
///         .toList();
/// ```
@NullMarked
public final class ChainHints implements HintSource {

    @Override
    public boolean isEnabled(Settings settings) {
        return settings.chainHints();
    }

    @Override
    public List<Hint> hints(CompilationUnit ast, String source, Settings settings) {
        Collector collector = new Collector();
        ast.accept(collector);
        List<Hint> hints = new ArrayList<>();
        for (MethodInvocation chain : collector.chains) {
            hints.addAll(chainHints(ast, chain, settings));
        }
        return hints;
    }

    /// The hints of one chain, given its outermost call.
    private static List<Hint> chainHints(CompilationUnit ast, MethodInvocation outermost, Settings settings) {
        List<Expression> elements = elements(outermost);
        // the receiver and at least two calls; one call with long arguments is no chain
        if (elements.size() < 3) {
            return List.of();
        }
        Expression receiver = elements.getFirst();
        int firstLine = ast.getLineNumber(receiver.getStartPosition());
        int lastLine = ast.getLineNumber(end(outermost));
        if (lastLine - firstLine + 1 < settings.minChainLines()) {
            return List.of();
        }

        // per line, the last element that ends on it
        Map<Integer, Expression> lastPerLine = new LinkedHashMap<>();
        for (Expression element : elements) {
            lastPerLine.put(ast.getLineNumber(end(element)), element);
        }
        if (isAssignedToDeclaredType(outermost)) {
            lastPerLine.remove(lastLine);
        }

        List<Hint> hints = new ArrayList<>();
        Set<String> distinctTypes = new HashSet<>();
        for (Expression element : lastPerLine.values()) {
            ITypeBinding type = element.resolveTypeBinding();
            if (type != null && type.isRecovered() == false) {
                String label = TypeLabels.label(type, settings.maxLabelLength());
                distinctTypes.add(label);
                hints.add(new Hint(end(element),
                                   Placement.LINE_END,
                                   label,
                                   TypeLabels.qualified(type),
                                   TypeLabels.open(type)));
            }
        }
        if (distinctTypes.size() < 2) {
            return List.of();
        }
        return hints;
    }

    /// The receiver first, then every call from the innermost out.
    private static List<Expression> elements(MethodInvocation outermost) {
        List<Expression> elements = new ArrayList<>();
        Expression current = outermost;
        while (current instanceof MethodInvocation invocation) {
            elements.addFirst(invocation);
            current = invocation.getExpression();
        }
        if (current != null) {
            elements.addFirst(current);
        }
        return elements;
    }

    /// `List<String> names = ...` for a local, a field or a `for` variable: the declared type is on the line already.
    private static boolean isAssignedToDeclaredType(MethodInvocation outermost) {
        if (outermost.getParent() instanceof VariableDeclarationFragment fragment) {
            ASTNode declaration = fragment.getParent();
            return switch (declaration) {
                case VariableDeclarationStatement statement -> statement.getType().isVar() == false;
                case VariableDeclarationExpression expression -> expression.getType().isVar() == false;
                case FieldDeclaration _ -> true;
                default -> false;
            };
        }
        return false;
    }

    private static int end(ASTNode node) {
        return node.getStartPosition() + node.getLength() - 1;
    }

    /// Collects the outermost call of every chain.
    private static final class Collector extends ASTVisitor {

        private final List<MethodInvocation> chains = new ArrayList<>();

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(MethodInvocation node) {
            if (isReceiverOfAnotherCall(node) == false && node.getExpression() != null) {
                this.chains.add(node);
            }
            return true;
        }

        private static boolean isReceiverOfAnotherCall(MethodInvocation node) {
            @Nullable ASTNode parent = node.getParent();
            return parent instanceof MethodInvocation invocation && invocation.getExpression() == node;
        }
    }
}
