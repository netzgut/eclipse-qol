package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.AnnotationTypeDeclaration;
import org.eclipse.jdt.core.dom.AnonymousClassDeclaration;
import org.eclipse.jdt.core.dom.Block;
import org.eclipse.jdt.core.dom.CatchClause;
import org.eclipse.jdt.core.dom.ClassInstanceCreation;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.DoStatement;
import org.eclipse.jdt.core.dom.EnhancedForStatement;
import org.eclipse.jdt.core.dom.EnumDeclaration;
import org.eclipse.jdt.core.dom.ForStatement;
import org.eclipse.jdt.core.dom.IfStatement;
import org.eclipse.jdt.core.dom.Initializer;
import org.eclipse.jdt.core.dom.LambdaExpression;
import org.eclipse.jdt.core.dom.MethodDeclaration;
import org.eclipse.jdt.core.dom.MethodInvocation;
import org.eclipse.jdt.core.dom.Modifier;
import org.eclipse.jdt.core.dom.RecordDeclaration;
import org.eclipse.jdt.core.dom.SingleVariableDeclaration;
import org.eclipse.jdt.core.dom.Statement;
import org.eclipse.jdt.core.dom.SuperMethodInvocation;
import org.eclipse.jdt.core.dom.SwitchCase;
import org.eclipse.jdt.core.dom.SwitchExpression;
import org.eclipse.jdt.core.dom.SwitchStatement;
import org.eclipse.jdt.core.dom.SynchronizedStatement;
import org.eclipse.jdt.core.dom.TryStatement;
import org.eclipse.jdt.core.dom.TypeDeclaration;
import org.eclipse.jdt.core.dom.WhileStatement;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// Closing brace hints: a long block's `}` names the block it closes.
///
/// ```
/// void parse(String text, int start) {
///     ...
/// } parse(String, int)
/// ```
///
/// Works on syntax alone, so it needs no bindings.
@NullMarked
public final class BraceHints implements HintSource {

    /// May follow a `}` on its line, besides whitespace and a comment.
    private static final String CLOSERS = ");,";

    private static final String ELSE = " ... else";

    private static final String CHAIN = " ... ";

    private static final Comparator<Candidate> BY_BRACE = Comparator.comparingInt(Candidate::closingBrace);

    @Override
    public boolean isEnabled(Settings settings) {
        return settings.braceHints();
    }

    @Override
    public List<Hint> hints(CompilationUnit ast, String source, Settings settings) {
        Collector collector = new Collector(source);
        ast.accept(collector);
        Map<Integer, Candidate> lastPerLine = collector.candidates.stream() //
                                                                  .filter(c -> settings.blockKinds().contains(c.kind())) //
                                                                  .filter(c -> isLongEnough(ast, c, settings.minBlockLines())) //
                                                                  .filter(c -> onlyClosersFollow(source, c.closingBrace())) //
                                                                  .collect(Collectors.toMap(c -> ast.getLineNumber(c.closingBrace()),
                                                                                            c -> c,
                                                                                            later(),
                                                                                            LinkedHashMap::new));
        return lastPerLine.values() //
                          .stream() //
                          .sorted(BY_BRACE) //
                          .map(c -> toHint(c, settings.maxLabelLength())) //
                          .toList();
    }

    /// One block that may get a hint.
    ///
    /// @param closingBrace offset of its `}`
    /// @param start        offset of its head, where the line count starts and a click goes
    /// @param kind         its kind, for the switch per kind
    /// @param label        the full label, before it is cut
    record Candidate(int closingBrace, int start, BlockKind kind, String label) {}

    private static BinaryOperator<Candidate> later() {
        return (first, second) -> {
            if (second.closingBrace() > first.closingBrace()) {
                return second;
            }
            return first;
        };
    }

    private static boolean isLongEnough(CompilationUnit ast, Candidate candidate, int minLines) {
        int firstLine = ast.getLineNumber(candidate.start());
        int lastLine = ast.getLineNumber(candidate.closingBrace());
        return lastLine - firstLine + 1 >= minLines;
    }

    private static Hint toHint(Candidate candidate, int maxLength) {
        String label = Strings.truncate(candidate.label(), maxLength);
        String tooltip = null;
        if (label.equals(candidate.label()) == false) {
            tooltip = candidate.label();
        }
        return new Hint(candidate.closingBrace(),
                        Placement.LINE_END,
                        label,
                        tooltip,
                        new Click.GoTo(candidate.start()));
    }

    /// Whether only `)`, `;`, `,`, whitespace and comments follow the `}` at `brace` on its line.
    static boolean onlyClosersFollow(String source, int brace) {
        int i = brace + 1;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '\n' || c == '\r') {
                return true;
            }
            if (source.startsWith("//", i)) {
                return true;
            }
            if (source.startsWith("/*", i)) {
                int end = source.indexOf("*/", i + 2);
                if (end < 0) {
                    return true;
                }
                i = end + 2;
                continue;
            }
            if (Character.isWhitespace(c) == false && CLOSERS.indexOf(c) < 0) {
                return false;
            }
            i++;
        }
        return true;
    }

    /// Collects the candidates. The filters run afterwards, on the plain list.
    private static final class Collector extends ASTVisitor {

        private final String          source;
        private final List<Candidate> candidates = new ArrayList<>();

        Collector(String source) {
            this.source = source;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(TypeDeclaration node) {
            String keyword = "class";
            if (node.isInterface()) {
                keyword = "interface";
            }
            addType(node, keyword);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(EnumDeclaration node) {
            addType(node, "enum");
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(RecordDeclaration node) {
            addType(node, "record");
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(AnnotationTypeDeclaration node) {
            addType(node, "@interface");
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(MethodDeclaration node) {
            addMethod(node);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(LambdaExpression node) {
            addLambda(node);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(AnonymousClassDeclaration node) {
            addAnonymousClass(node);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(IfStatement node) {
            addIfChain(node);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(ForStatement node) {
            addWithHeader(node, node.getBody(), BlockKind.LOOP);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(EnhancedForStatement node) {
            addWithHeader(node, node.getBody(), BlockKind.LOOP);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(WhileStatement node) {
            addWithHeader(node, node.getBody(), BlockKind.LOOP);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(DoStatement node) {
            addBlock(node.getBody(), node.getStartPosition(), BlockKind.LOOP, "do");
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(SwitchStatement node) {
            addSwitch(node, node.getExpression().getStartPosition(), node.statements());
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(SwitchExpression node) {
            addSwitch(node, node.getExpression().getStartPosition(), node.statements());
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(SynchronizedStatement node) {
            addWithHeader(node, node.getBody(), BlockKind.SYNCHRONIZED);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(TryStatement node) {
            addTryChain(node);
            return true;
        }

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public boolean visit(Initializer node) {
            String label = "{}";
            if (Modifier.isStatic(node.getModifiers())) {
                label = "static {}";
            }
            addBlock(node.getBody(), node.getStartPosition(), BlockKind.INITIALIZER, label);
            return true;
        }

        private void addType(AbstractTypeDeclaration node, String keyword) {
            int closingBrace = end(node);
            int start = node.getName().getStartPosition();
            String label = keyword + " " + node.getName().getIdentifier();
            add(new Candidate(closingBrace, start, BlockKind.TYPE, label));
        }

        private void addMethod(MethodDeclaration node) {
            Block body = node.getBody();
            if (body == null) {
                return;
            }
            List<String> types = new ArrayList<>();
            for (Object each : node.parameters()) {
                SingleVariableDeclaration parameter = (SingleVariableDeclaration) each;
                types.add(TypeNames.simpleErasure(parameter));
            }
            String name = node.getName().getIdentifier();
            String label = name + "(" + String.join(", ", types) + ")";
            if (node.isCompactConstructor()) {
                label = name;
            }
            addBlock(body, node.getName().getStartPosition(), BlockKind.METHOD, label);
        }

        private void addLambda(LambdaExpression node) {
            if (node.getBody() instanceof Block body) {
                addBlock(body, node.getStartPosition(), BlockKind.LAMBDA, "->" + lambdaContext(node));
            }
        }

        private static String lambdaContext(LambdaExpression node) {
            ASTNode parent = node.getParent();
            if (parent instanceof MethodInvocation invocation) {
                return " in " + invocation.getName().getIdentifier() + "(...)";
            }
            if (parent instanceof SuperMethodInvocation invocation) {
                return " in " + invocation.getName().getIdentifier() + "(...)";
            }
            if (parent instanceof ClassInstanceCreation creation) {
                return " in new " + TypeNames.simpleErasure(creation.getType()) + "(...)";
            }
            return "";
        }

        private void addAnonymousClass(AnonymousClassDeclaration node) {
            String label = "new {}";
            int start = node.getStartPosition();
            if (node.getParent() instanceof ClassInstanceCreation creation) {
                label = "new " + TypeNames.simpleErasure(creation.getType()) + "()";
                start = creation.getStartPosition();
            }
            add(new Candidate(end(node), start, BlockKind.ANONYMOUS_CLASS, label));
        }

        /// Only the head of a chain gets a candidate, at the chain's last `}`.
        private void addIfChain(IfStatement node) {
            boolean isElseIf = node.getParent() instanceof IfStatement parent && parent.getElseStatement() == node;
            if (isElseIf) {
                return;
            }
            IfStatement last = node;
            while (last.getElseStatement() instanceof IfStatement elseIf) {
                last = elseIf;
            }
            Statement lastBody = last.getElseStatement();
            if (lastBody == null) {
                lastBody = last.getThenStatement();
            }
            String label = header(node, node.getThenStatement());
            if (last.getElseStatement() != null) {
                label = label + ELSE;
            }
            else if (last != node) {
                label = label + CHAIN + header(last, last.getThenStatement());
            }
            addBlock(lastBody, node.getStartPosition(), BlockKind.IF, label);
        }

        private void addTryChain(TryStatement node) {
            String label = "try";
            Block last = node.getBody();
            List<?> catches = node.catchClauses();
            if (catches.isEmpty() == false && catches.getLast() instanceof CatchClause lastCatch) {
                last = lastCatch.getBody();
                label = label + CHAIN + header(lastCatch, lastCatch.getBody());
            }
            Block finallyBlock = node.getFinally();
            if (finallyBlock != null) {
                last = finallyBlock;
                label = "try" + CHAIN + "finally";
            }
            addBlock(last, node.getStartPosition(), BlockKind.TRY, label);
        }

        private void addSwitch(ASTNode node, int expressionStart, List<?> statements) {
            String label = "switch (" + collapse(this.source.substring(expressionStart, expressionEnd(node))) + ")";
            add(new Candidate(end(node), node.getStartPosition(), BlockKind.SWITCH, label));
            addArrowCaseBlocks(statements);
        }

        /// The source of the switch expression ends before the `)` that precedes the `{`.
        private int expressionEnd(ASTNode node) {
            int brace = this.source.indexOf('{', node.getStartPosition());
            return this.source.lastIndexOf(')', brace);
        }

        private void addArrowCaseBlocks(List<?> statements) {
            SwitchCase current = null;
            for (Object each : statements) {
                if (each instanceof SwitchCase switchCase) {
                    current = switchCase;
                }
                else if (each instanceof Block block && current != null && current.isSwitchLabeledRule()) {
                    String label = collapse(this.source.substring(current.getStartPosition(), arrow(current)));
                    addBlock(block, current.getStartPosition(), BlockKind.SWITCH, label);
                }
            }
        }

        private int arrow(SwitchCase switchCase) {
            int end = switchCase.getStartPosition() + switchCase.getLength();
            int arrow = this.source.lastIndexOf("->", end);
            if (arrow < switchCase.getStartPosition()) {
                return end;
            }
            return arrow;
        }

        private void addWithHeader(Statement node, @Nullable Statement body, BlockKind kind) {
            if (body instanceof Block block) {
                addBlock(block, node.getStartPosition(), kind, header(node, block));
            }
        }

        private void addBlock(@Nullable Statement body, int start, BlockKind kind, String label) {
            if (body instanceof Block block) {
                add(new Candidate(end(block), start, kind, label));
            }
        }

        /// A statement's head: its source up to the body, on one line.
        private String header(ASTNode node, ASTNode body) {
            String head = this.source.substring(node.getStartPosition(), body.getStartPosition());
            return collapse(head);
        }

        private void add(Candidate candidate) {
            int brace = candidate.closingBrace();
            if (brace >= 0 && brace < this.source.length() && this.source.charAt(brace) == '}') {
                this.candidates.add(candidate);
            }
        }

        /// The offset of the last character of `node`, its `}`.
        private static int end(ASTNode node) {
            return node.getStartPosition() + node.getLength() - 1;
        }

        private static String collapse(String text) {
            return Strings.collapseWhitespace(text).strip();
        }
    }
}
