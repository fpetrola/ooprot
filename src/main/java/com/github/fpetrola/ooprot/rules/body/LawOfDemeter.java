package com.github.fpetrola.ooprot.rules.body;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.metrics.AmbiguousName;
import com.github.fpetrola.ooprot.metrics.Invocation;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.rules.BodyRule;
import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Severity;
import com.github.fpetrola.ooprot.rules.TypeList;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.SuperExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * {@code LAW_OF_DEMETER}: un método solo le envía mensajes a sus amigos ({@link ReceiverKind}): el
 * propio objeto, sus campos, sus parámetros, los objetos que crea, el resultado de un mensaje a sí mismo
 * y las constantes. Se rechaza el mensaje a un extraño (lo que devolvió otro objeto, el campo de otro
 * objeto) cuando ese extraño es un concepto o rol del dominio, o un tipo del JDK fuera de la lista
 * blanca de cadenas fluidas. No son extraños los value objects (un valor no expone la estructura de
 * nadie) ni los streams, colecciones, {@code Optional}, {@code BigDecimal}, {@code String} o
 * {@code java.time} (lista configurable), cuyos elementos heredan la procedencia de la colección. Decide
 * por tipos resueltos y por el flujo de las variables, no por la forma de la cadena: la cadena partida en
 * variables locales es la misma (E-014). Recorre todo el código del tipo. Determinística.
 *
 * <p><b>Evasión más barata</b>: partir la cadena en variables locales (E-014), bloqueada. La que queda
 * (E-049, abierta) es blanquear al extraño pasándolo como argumento a un método propio, donde es un
 * parámetro; la atacan {@code FEATURE_ENVY} (Fase 4) y el origen de los argumentos en los emisores.
 */
public final class LawOfDemeter implements BodyRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("LAW_OF_DEMETER"),
            "Un método solo envía mensajes a this, a sus campos, a sus parámetros, a los objetos que crea y a los"
                    + " resultados de mensajes a sí mismo; no a los objetos que le devuelven otros.",
            Scope.METHOD, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-014: partir la cadena en variables locales (bloqueada: la procedencia se sigue por el flujo). Queda E-049:"
                    + " pasar el extraño como argumento a un método propio (abierta; Fase 4).");

    private final TypeList fluentTypes;

    public LawOfDemeter(RuleSettings settings) {
        this.fluentTypes = new TypeList(settings.fluentTypes());
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(CodeBody body) {
        ReceiverTypes types = new ReceiverTypes(body, fluentTypes);
        MessageSend sends = new MessageSend(body, types);
        List<Violation> violations = new ArrayList<>();
        for (Node node : body.nodes()) {
            if (node instanceof MethodCallExpr call) {
                messageToStranger(body, types, sends, call).ifPresent(violations::add);
            } else if (node instanceof MethodReferenceExpr reference) {
                referenceToStrangers(body, types, sends, reference).ifPresent(violations::add);
            }
        }
        return violations;
    }

    private Optional<Violation> messageToStranger(CodeBody body, ReceiverTypes types, MessageSend sends, MethodCallExpr call) {
        Optional<Expression> scope = call.getScope();
        if (scope.isEmpty() || scope.get() instanceof ThisExpr || scope.get() instanceof SuperExpr || sends.isStatic(call)) {
            return Optional.empty();
        }
        return toStranger(body, types, sends, sends.kindOf(scope.get()), scope.get(), call, scope.get().toString(),
                call.getNameAsString());
    }

    /**
     * Una referencia a método también le manda un mensaje: {@code carrito.catalogo()::precioDe} al extraño
     * que la precede (E-052), y {@code coleccionAjena.stream().map(Libro::precio)} a cada elemento extraño.
     * Dentro de una llamada estática ({@code Comparator.comparing(Venta::fecha)}) no hay cadena que evaluar.
     */
    private Optional<Violation> referenceToStrangers(CodeBody body, ReceiverTypes types, MessageSend sends,
            MethodReferenceExpr reference) {
        Expression scope = reference.getScope();
        if ("new".equals(reference.getIdentifier()) || scope instanceof ThisExpr || scope instanceof SuperExpr) {
            return Optional.empty();
        }
        if (!(scope instanceof TypeExpr typeExpr)) {
            return toStranger(body, types, sends, sends.kindOf(scope), scope, reference, scope.toString(), reference.getIdentifier());
        }
        Optional<ResolvedValueDeclaration> variable = body.resolved(typeExpr, () -> new AmbiguousName(typeExpr).variable());
        if (variable.isPresent()) {
            return toStranger(body, types, sends, sends.kindOfVariableNamed(typeExpr, variable.get()), scope, reference,
                    scope.toString(), reference.getIdentifier());
        }
        Optional<MethodCallExpr> parent = reference.getParentNode().filter(MethodCallExpr.class::isInstance)
                .map(MethodCallExpr.class::cast);
        if (parent.isEmpty() || sends.isStatic(parent.get())) {
            return Optional.empty();
        }
        Optional<Expression> chain = parent.get().getScope()
                .filter(receiver -> !(receiver instanceof ThisExpr) && !(receiver instanceof SuperExpr));
        if (chain.isEmpty() || !types.isFluent(types.typeOf(chain.get())) || !sends.kindOf(chain.get()).isStranger()) {
            return Optional.empty();
        }
        ResolvedType element = body.resolved(typeExpr, () -> typeExpr.getType().resolve());
        boolean instanceMethod = body.resolved(reference, () -> new Invocation(reference).candidates()).stream()
                .noneMatch(ResolvedMethodDeclaration::isStatic);
        if (!instanceMethod || !types.isDomainObject(element)) {
            return Optional.empty();
        }
        return Optional.of(violation(body, reference, "cada elemento de " + chain.get(), element, reference.getIdentifier()));
    }

    private Optional<Violation> toStranger(CodeBody body, ReceiverTypes types, MessageSend sends, ReceiverKind kind,
            Expression receiver,
            Node message, String receiverText, String selector) {
        if (!kind.isStranger()) {
            return Optional.empty();
        }
        ResolvedType type = types.typeOf(receiver);
        if (types.toleratesStrangers(type)) {
            return Optional.empty();
        }
        Violation violation = violation(body, message, receiverText, type, selector);
        Optional<Node> contamination = sends.contaminationOf(receiver);
        return Optional.of(contamination.map(source -> violation.withEvidence(Map.of(
                "contaminatedBy", source.toString(),
                "line", source.getBegin().map(position -> position.line).orElse(0)))).orElse(violation));
    }

    private Violation violation(CodeBody body, Node node, String receiver, ResolvedType type, String selector) {
        String typeName = type.isReferenceType() ? simpleName(type.asReferenceType().getQualifiedName()) : type.describe();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("receiver", receiver);
        data.put("receiverType", type.describe());
        data.put("receiverKind", ReceiverKind.STRANGER.toString());
        data.put("message", selector);
        return body.violationAt(DESCRIPTION, node, "El mensaje '" + selector + "' va a " + receiver + " (" + typeName
                        + "), un objeto que devolvió otro objeto: el método conoce la estructura interna de sus"
                        + " colaboradores.")
                .withSubcode("MESSAGE_TO_STRANGER")
                .withEvidence(data)
                .requiring("Pedirle el trabajo al colaborador directo: definir en él un mensaje que haga lo que hoy se le"
                        + " pide a su " + typeName + " (defineMessage sobre el colaborador, que delegue en su " + typeName
                        + ") y enviarle ese mensaje.")
                .notValid("partir la cadena en variables locales", "guardar el " + typeName + " ajeno en un campo propio",
                        "pasar el " + typeName + " ajeno como argumento a un método propio")
                .suggesting("defineMessage", typeName, "El colaborador directo ofrece el mensaje y delega en su " + typeName
                        + ".");
    }

    private static String simpleName(String qualifiedName) {
        return qualifiedName.substring(qualifiedName.lastIndexOf('.') + 1);
    }
}
