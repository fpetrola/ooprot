package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * Los casos de un código de tipo ordinal (forma A de 9b.3): cada constante con su código. Da los oráculos de la
 * especialización: dentro del código de tipo ({@code etapa} y {@code this.etapa} valen el código del receptor,
 * {@code this} es el receptor) y en el dueño (el campo de estado es el caso). En los dos, {@code Tipo.CONSTANTE} es esa
 * constante, {@code x.etapa} de una constante vale su código, {@code new Tipo(k)} es la constante de código {@code k},
 * {@code ==}, {@code !=}, {@code equals} y {@code Objects.equals} entre dos objetos conocidos se pliegan, y un envío a un
 * método que lee el código de un parámetro ({@code estado.avanzarA(EstadoEnvio.RETIRADO)}) se evalúa en el lugar cuando
 * el receptor y los argumentos son conocidos (9b.3, tercera fuente): queda la expresión que devuelve, o un
 * {@code switch (0) { default -> throw ... }} que la poda convierte en el {@code throw} si el envío está en una de las
 * tres posiciones admitidas.
 */
public final class OrdinalCases {

    private final String typeName;
    private final String codeField;
    private final Map<String, Long> codes;
    private final Map<String, MethodDeclaration> argumentReaders;

    /**
     * @param codes            el código de cada constante
     * @param argumentReaders  los métodos del código de tipo que leen el código de un parámetro, por selector
     */
    public OrdinalCases(String typeName, String codeField, Map<String, Long> codes,
            Map<String, MethodDeclaration> argumentReaders) {
        this.typeName = typeName;
        this.codeField = codeField;
        Map<String, Long> ordered = new LinkedHashMap<>();
        codes.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
        this.codes = Collections.unmodifiableMap(ordered);
        this.argumentReaders = Map.copyOf(argumentReaders);
    }

    public String typeName() {
        return typeName;
    }

    public String codeField() {
        return codeField;
    }

    /** Las constantes, por orden de código. */
    public List<String> cases() {
        return List.copyOf(codes.keySet());
    }

    /** Si el selector es el de un método que lee el código de un parámetro (no pasa al rol). */
    /** Los selectores de los métodos que leen el código de un parámetro. */
    public Set<String> argumentReaderSelectors() {
        return argumentReaders.keySet();
    }

    public boolean readsArgumentCode(String selector) {
        return argumentReaders.containsKey(selector);
    }

    /** El oráculo dentro del código de tipo, con el receptor en el caso dado. */
    public CaseOracle insideType(String caseName, Set<String> shadowed) {
        return new Oracle(caseName, Map.of(), Optional.empty(), shadowed, 0);
    }

    /** El oráculo en un método del dueño, con el campo de estado en el caso dado. */
    public CaseOracle inOwner(String caseName, String stateField, Set<String> shadowed) {
        return new Oracle(null, Map.of(), Optional.of(new StateField(stateField, caseName)), shadowed, 0);
    }

    /**
     * Reemplaza cada expresión marcada por el objeto de su caso: {@code this} si es el caso propio, o
     * {@code new Implementador()}.
     */
    public static void materialize(BlockStmt body, String ownCase, Function<String, String> implementorOf) {
        for (Expression marked : body.findAll(Expression.class, CaseMark::isMarked)) {
            if (marked.getParentNode().isEmpty()) {
                continue;
            }
            String caseName = CaseMark.of(marked).orElseThrow();
            marked.replace(caseName.equals(ownCase) ? new ThisExpr()
                    : new ObjectCreationExpr(null, new ClassOrInterfaceType(null, implementorOf.apply(caseName)),
                            new NodeList<>()));
        }
    }

    private Optional<String> constantWithCode(long code) {
        return codes.entrySet().stream().filter(entry -> entry.getValue() == code).map(Map.Entry::getKey).findFirst();
    }

    private record StateField(String name, String caseName) {
    }

    /** Cuántos envíos anidados se evalúan en el lugar como máximo (un método recursivo queda como residuo). */
    private static final int MAX_INLINING_DEPTH = 8;

    private final class Oracle implements CaseOracle {

        private final String receiver;
        private final Map<String, Expression> bindings;
        private final Optional<StateField> state;
        private final Set<String> shadowed;
        private final int depth;

        Oracle(String receiver, Map<String, Expression> bindings, Optional<StateField> state, Set<String> shadowed,
                int depth) {
            this.receiver = receiver;
            this.bindings = bindings;
            this.state = state;
            this.shadowed = shadowed;
            this.depth = depth;
        }

        @Override
        public Optional<Expression> answer(Expression expression) {
            if (CaseMark.isMarked(expression)) {
                return Optional.empty();
            }
            return switch (expression) {
                case NameExpr name -> name(name.getNameAsString());
                case ThisExpr ignored when receiver != null -> Optional.of(known(receiver));
                case EnclosedExpr enclosed when CaseMark.isMarked(enclosed.getInner()) -> Optional.of(enclosed.getInner());
                case FieldAccessExpr access -> fieldAccess(access);
                case ObjectCreationExpr creation -> creation(creation);
                case BinaryExpr binary -> comparison(binary);
                case MethodCallExpr call -> call(call);
                default -> Optional.empty();
            };
        }

        private Optional<Expression> name(String name) {
            if (bindings.containsKey(name)) {
                Expression bound = bindings.get(name);
                return Optional.of(CaseMark.of(bound).map(OrdinalCases::known).orElseGet(bound::clone));
            }
            if (shadowed.contains(name)) {
                return Optional.empty();
            }
            if (receiver != null && name.equals(codeField)) {
                return Optional.of(ConstantFolding.integralLiteral(codes.get(receiver)));
            }
            if (receiver != null && codes.containsKey(name)) {
                return Optional.of(known(name));
            }
            return state.filter(field -> field.name().equals(name)).map(field -> known(field.caseName()));
        }

        private Optional<Expression> fieldAccess(FieldAccessExpr access) {
            Expression scope = access.getScope();
            String member = access.getNameAsString();
            if (scope instanceof NameExpr type && type.getNameAsString().equals(typeName) && codes.containsKey(member)
                    && !shadowed.contains(typeName)) {
                return Optional.of(known(member));
            }
            if (member.equals(codeField) && CaseMark.isMarked(scope)) {
                return Optional.of(ConstantFolding.integralLiteral(codes.get(CaseMark.of(scope).orElseThrow())));
            }
            if (scope instanceof ThisExpr) {
                return state.filter(field -> field.name().equals(member)).map(field -> known(field.caseName()));
            }
            return Optional.empty();
        }

        private Optional<Expression> creation(ObjectCreationExpr creation) {
            if (!creation.getType().getNameAsString().equals(typeName) || creation.getAnonymousClassBody().isPresent()
                    || creation.getArguments().size() != 1) {
                return Optional.empty();
            }
            return ConstantFolding.integralValue(creation.getArgument(0)).flatMap(OrdinalCases.this::constantWithCode)
                    .map(OrdinalCases::known);
        }

        private Optional<Expression> comparison(BinaryExpr binary) {
            boolean equality = binary.getOperator() == BinaryExpr.Operator.EQUALS;
            if (!equality && binary.getOperator() != BinaryExpr.Operator.NOT_EQUALS) {
                return Optional.empty();
            }
            return sameCase(binary.getLeft(), binary.getRight()).map(same -> new BooleanLiteralExpr(same == equality));
        }

        private Optional<Expression> call(MethodCallExpr call) {
            String selector = call.getNameAsString();
            if (selector.equals("equals") && call.getArguments().size() == 1 && call.getScope().isPresent()) {
                return sameCase(call.getScope().get(), call.getArgument(0)).map(BooleanLiteralExpr::new);
            }
            if (selector.equals("equals") && call.getArguments().size() == 2 && call.getScope()
                    .filter(scope -> scope.toString().equals("Objects") || scope.toString().equals("java.util.Objects"))
                    .isPresent()) {
                return sameCase(call.getArgument(0), call.getArgument(1)).map(BooleanLiteralExpr::new);
            }
            if (!argumentReaders.containsKey(selector) || depth >= MAX_INLINING_DEPTH) {
                return Optional.empty();
            }
            if (call.getScope().filter(CaseMark::isMarked).isPresent()) {
                return inlined(argumentReaders.get(selector), CaseMark.of(call.getScope().get()).orElseThrow(),
                        call.getArguments());
            }
            if (call.getScope().isEmpty() && receiver != null) {
                return inlined(argumentReaders.get(selector), receiver, call.getArguments());
            }
            return Optional.empty();
        }

        /**
         * El envío evaluado en el lugar: el cuerpo del método especializado con el receptor y los parámetros conocidos
         * (marcados o literales) tiene que quedar en un {@code return} o un {@code throw}.
         */
        private Optional<Expression> inlined(MethodDeclaration method, String receiverCase, NodeList<Expression> arguments) {
            if (method.getBody().isEmpty() || method.getParameters().size() != arguments.size()) {
                return Optional.empty();
            }
            Map<String, Expression> bound = new LinkedHashMap<>();
            for (int i = 0; i < arguments.size(); i++) {
                Expression argument = arguments.get(i);
                if (!CaseMark.isMarked(argument) && !(argument instanceof LiteralExpr)) {
                    return Optional.empty();
                }
                bound.put(method.getParameter(i).getNameAsString(), argument);
            }
            BlockStmt result = new CaseSpecializer(new Oracle(receiverCase, bound, Optional.empty(), Set.of(), depth + 1))
                    .specialize(method.getBody().get());
            if (result.getStatements().size() != 1) {
                return Optional.empty();
            }
            Statement only = result.getStatement(0);
            if (only instanceof ReturnStmt returned && returned.getExpression().isPresent()) {
                return returned.getExpression();
            }
            if (only instanceof ThrowStmt thrown) {
                return Optional.of(throwing(thrown));
            }
            return Optional.empty();
        }

        private Optional<Boolean> sameCase(Expression one, Expression other) {
            return CaseMark.isMarked(one) && CaseMark.isMarked(other)
                    ? Optional.of(CaseMark.of(one).equals(CaseMark.of(other))) : Optional.empty();
        }
    }

    /** {@code switch (0) { default -> throw ...; }}: la expresión que lanza, para la poda. */
    private static Expression throwing(ThrowStmt thrown) {
        SwitchEntry entry = new SwitchEntry(new NodeList<>(), SwitchEntry.Type.THROWS_STATEMENT,
                new NodeList<>(thrown), true, null);
        return new SwitchExpr(ConstantFolding.integralLiteral(0), new NodeList<>(entry));
    }

    private static Expression known(String caseName) {
        return CaseMark.mark(new NameExpr(caseName), caseName);
    }
}
