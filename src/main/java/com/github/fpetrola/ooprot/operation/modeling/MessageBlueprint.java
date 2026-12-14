package com.github.fpetrola.ooprot.operation.modeling;

import java.util.List;
import java.util.Optional;

import com.github.fpetrola.ooprot.metrics.Accessor;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.model.VariableName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedBody;
import com.github.fpetrola.ooprot.parser.ParsedType;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Un mensaje que pidió el agente (método de un concepto, operación de un value object, fábrica estática o el
 * mensaje de {@code defineMessage}): visibilidad, selector, parámetros, tipo de retorno y cuerpo, cada uno ya
 * parseado con el {@link SnippetParser}. Los parámetros llegan como objetos {@code {name, type}} o, por
 * comodidad, como el tipo solo ({@code "Libro"} → {@code Libro libro}).
 */
public final class MessageBlueprint {

    /** Los campos de un parámetro dado como objeto. */
    public static final ParameterSpec PARAMETER = ParameterSpec.none()
            .withRequiredText("name", "Nombre del parámetro (minúscula inicial).")
            .withRequiredText("type", "Tipo del parámetro.");

    private final Modifier.Keyword visibility;
    private final boolean classLevel;
    private final Selector selector;
    private final List<MessageParameter> parameters;
    private final ParsedType returnType;
    private final Optional<ParsedBody> body;

    private MessageBlueprint(Modifier.Keyword visibility, boolean classLevel, Selector selector,
            List<MessageParameter> parameters, ParsedType returnType, Optional<ParsedBody> body) {
        this.visibility = visibility;
        this.classLevel = classLevel;
        this.selector = selector;
        this.parameters = List.copyOf(parameters);
        this.returnType = returnType;
        this.body = body;
    }

    /** Los campos de un mensaje dado como objeto; {@code visibility} es opcional (por defecto {@code public}). */
    public static ParameterSpec spec(String visibilityDescription) {
        return ParameterSpec.none()
                .withRequiredText("selector", "Selector: un verbo de negocio en camelCase.")
                .withRequiredTextOrObjectList("params", "Parámetros: {name, type} o solo el tipo.", PARAMETER)
                .withRequiredText("returnType", "void o un tipo.")
                .withRequiredText("body", "Solo las sentencias del cuerpo.")
                .withOptionalText("visibility", visibilityDescription);
    }

    /** Un mensaje de instancia, con visibilidad {@code public} si no la dice. */
    public static MessageBlueprint instanceMessage(OperationRequest request, SnippetParser parser) {
        return new MessageBlueprint(visibility(request, parser), false, parser.selector(request.pathOf("selector"),
                request.requiredText("selector")), parameters(request, parser),
                parser.returnType(request.pathOf("returnType"), request.requiredText("returnType")),
                Optional.of(parser.body(request.pathOf("body"), request.requiredText("body"))));
    }

    /** Los campos de un mensaje de rol: la firma, sin cuerpo (Fase 9). */
    public static final ParameterSpec SIGNATURE = ParameterSpec.none()
            .withRequiredText("selector", "Selector: un verbo de negocio en camelCase.")
            .withRequiredTextOrObjectList("params", "Parámetros: {name, type} o solo el tipo.", PARAMETER)
            .withRequiredText("returnType", "void o un tipo.");

    /**
     * Un mensaje de rol (Fase 9): solo la firma. Se declara en la interfaz sin modificadores ni cuerpo; cada
     * implementador le pone el suyo con {@code addImplementor}.
     */
    public static MessageBlueprint roleMessage(OperationRequest request, SnippetParser parser) {
        return new MessageBlueprint(Modifier.Keyword.PUBLIC, false, parser.selector(request.pathOf("selector"),
                request.requiredText("selector")), parameters(request, parser),
                parser.returnType(request.pathOf("returnType"), request.requiredText("returnType")), Optional.empty());
    }

    /** Una fábrica estática y pública de {@code product}: su tipo de retorno es el del value object. */
    static MessageBlueprint factory(OperationRequest request, SnippetParser parser, String product) {
        return new MessageBlueprint(Modifier.Keyword.PUBLIC, true, parser.selector(request.pathOf("selector"),
                request.requiredText("selector")), parameters(request, parser),
                parser.type(request.pathOf("selector"), product),
                Optional.of(parser.body(request.pathOf("body"), request.requiredText("body"))));
    }

    private static Modifier.Keyword visibility(OperationRequest request, SnippetParser parser) {
        String text = request.text("visibility").orElse("public");
        return switch (text) {
            case "public" -> Modifier.Keyword.PUBLIC;
            case "private" -> Modifier.Keyword.PRIVATE;
            default -> throw new InvalidArgument(request.pathOf("visibility"), text, "public o private").exception();
        };
    }

    private static List<MessageParameter> parameters(OperationRequest request, SnippetParser parser) {
        List<MessageParameter> parameters = request.textsOrObjects("params",
                (path, type) -> MessageParameter.ofType(parser.type(path, type), path),
                parameter -> new MessageParameter(parser.variableName(parameter.pathOf("name"), parameter.requiredText("name")),
                        parser.type(parameter.pathOf("type"), parameter.requiredText("type"))));
        long distinct = parameters.stream().map(MessageParameter::name).distinct().count();
        if (distinct < parameters.size()) {
            throw new InvalidArgument(request.pathOf("params"), parameters.toString(),
                    "parámetros con nombres distintos").exception();
        }
        return parameters;
    }

    public Selector selector() {
        return selector;
    }

    /** El tipo de retorno tal como lo escribió el agente. */
    public String returnTypeName() {
        return returnType.typeName().toString();
    }

    public boolean hasParameters() {
        return !parameters.isEmpty();
    }

    /**
     * Una declaración nueva del método, lista para agregar a un tipo. Un mensaje de rol (sin cuerpo) se declara sin
     * modificadores: en una interfaz es público y abstracto.
     */
    public MethodDeclaration declaration() {
        MethodDeclaration method = new MethodDeclaration();
        method.setName(selector.toString());
        if (body.isPresent()) {
            method.addModifier(visibility);
        }
        if (classLevel) {
            method.addModifier(Modifier.Keyword.STATIC);
        }
        returnType.installAsTypeOf(method);
        parameters.forEach(parameter -> method.addParameter(parameter.declaration()));
        body.ifPresentOrElse(parsed -> parsed.installAsBodyOf(method), method::removeBody);
        return method;
    }

    public void addTo(TypeDeclaration<?> type) {
        type.addMember(declaration());
    }

    /**
     * Los mensajes de un mismo pedido, si no repiten selector y aridad; si los repiten, {@code INVALID_INPUT}
     * (antes de generar: la clase no compilaría).
     */
    public static List<MessageBlueprint> distinct(List<MessageBlueprint> messages, String argument) {
        for (int i = 0; i < messages.size(); i++) {
            for (int j = i + 1; j < messages.size(); j++) {
                if (messages.get(i).sameSignatureAs(messages.get(j))) {
                    throw new InvalidArgument(argument + "[" + j + "]", messages.get(j).selector + "/"
                            + messages.get(j).parameters.size(), "mensajes con selectores o aridades distintos").exception();
                }
            }
        }
        return messages;
    }

    /**
     * Los mensajes de un rol, si no repiten selector (aunque cambie la aridad); si lo repiten, {@code INVALID_INPUT}.
     * Un implementador da cada cuerpo por selector ({@code addImplementor}), así que en un rol el selector alcanza.
     */
    public static List<MessageBlueprint> distinctSelectors(List<MessageBlueprint> messages, String argument) {
        for (int i = 0; i < messages.size(); i++) {
            for (int j = i + 1; j < messages.size(); j++) {
                if (messages.get(i).selector.toString().equals(messages.get(j).selector.toString())) {
                    throw new InvalidArgument(argument + "[" + j + "]", messages.get(j).selector.toString(),
                            "mensajes de rol con selectores distintos (un rol no sobrecarga selectores)").exception();
                }
            }
        }
        return messages;
    }

    private boolean sameSignatureAs(MessageBlueprint other) {
        return selector.toString().equals(other.selector.toString()) && parameters.size() == other.parameters.size();
    }

    /** Si el tipo ya tiene un método con el mismo selector y la misma cantidad de parámetros. */
    public boolean collidesWithOneIn(TypeDeclaration<?> type) {
        return type.getMethodsByName(selector.toString()).stream()
                .anyMatch(method -> method.getParameters().size() == parameters.size());
    }

    /**
     * {@code ACCESSOR}: el mensaje, puesto en {@code owner}, sería un getter o un setter por la forma (D-036,
     * D-058). No hay operación que agregue accesores; la frontera tiene {@code exposeForBoundary}.
     */
    public Optional<Rejection> accessorIn(TypeDeclaration<?> owner) {
        return accessorRejection(declaration(), owner);
    }

    /**
     * {@code ACCESSOR}: el método, puesto en {@code owner}, sería un getter o un setter (D-058, D-069, D-093). Lo usan
     * {@code defineMessage}, {@code defineConcept} y {@code addImplementor} (Fase 9: un mensaje de rol tampoco puede
     * ser un getter de quien lo implementa, E-034).
     */
    public static Optional<Rejection> accessorRejection(MethodDeclaration method, TypeDeclaration<?> owner) {
        return accessorRejection(method, owner, java.util.Set.of());
    }

    /**
     * Como {@link #accessorRejection(MethodDeclaration, TypeDeclaration)}, y además (E-109, D-102) un mensaje que devuelve
     * tal cual un parámetro del tipo propio, de un rol que la clase cumple o de los {@code alsoOwnTypes} (el rol que
     * {@code addImplementor} le está por dar): quien lo usa como transición ({@code estado = estado.luego(nuevo)})
     * guarda lo que le pasaron, un setter lavado.
     */
    public static Optional<Rejection> accessorRejection(MethodDeclaration method, TypeDeclaration<?> owner,
            java.util.Set<String> alsoOwnTypes) {
        Optional<String> returned = returnedOwnParameter(method, owner, alsoOwnTypes);
        if (returned.isPresent()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El mensaje '" + method.getNameAsString() + "' de "
                            + owner.getNameAsString() + " devuelve tal cual su parámetro '" + returned.get() + "', del tipo"
                            + " propio: quien lo use para reemplazar su estado guarda lo que le pasaron (un setter lavado).")
                    .withSubcode("ACCESSOR")
                    .withEvidence(java.util.Map.of("class", owner.getNameAsString(), "member",
                            method.getNameAsString(), "accessor", "setter lavado", "parameter", returned.get()))
                    .requiring("Que el mensaje decida el sucesor con lo que el objeto sabe (return new Siguiente();, return"
                            + " this;) o haga algo con el parámetro; si hace falta elegir el estado desde afuera, que el"
                            + " estado actual reciba lo que pasó (el pago, el evento), no el estado nuevo.")
                    .notValid("devolver el parámetro envuelto, con un cast o a través de una variable",
                            "pasar el estado nuevo como argumento de la transición"));
        }
        String selector = method.getNameAsString();
        Accessor accessor = new Accessor(method, owner);
        boolean reordered = accessor.exposesReorderedState();
        Optional<String> receiver = accessor.handsOverTo();
        return accessor.describe().map(kind -> Rejection.of(RuleId.PRECONDITION_FAILED,
                        "El mensaje '" + selector + "' de " + owner.getNameAsString() + " sería un " + kind
                                + (reordered ? ": devuelve la colección entera, solo que en otro orden; ordenar no descarta"
                                        + " ningún elemento, así que quien lo llama recibe todo el estado."
                                        : receiver.map(name -> ": le entrega el campo tal cual a '" + name + "', una función"
                                                + " o una colección que le pasa quien llama; es leer el estado por otro"
                                                + " camino (tell, don't ask).").orElse(": solo expone estado, no hace nada"
                                                + " con él.")))
                .withSubcode("ACCESSOR")
                .withEvidence(evidence(owner, selector, kind, reordered, receiver))
                .requiring("Pedirle al objeto que haga el trabajo con su estado (defineMessage con el comportamiento"
                        + " que necesita quien iba a leer el dato); si el dato tiene que salir por la frontera, escalate"
                        + " (exposeForBoundary (planificada)).")
                .notValid("Devolver el campo envuelto (copia, Optional, cast, variable intermedia).",
                        "Renombrar el accesor para que no empiece con get o set.",
                        "Devolver la colección ordenada, al revés o en un tramo que no descarta elementos (subList(0,"
                                + " size()), limit(size()), skip(0)).",
                        "Entregar el campo a una función o a una colección que pasa quien llama (uso.apply(campo),"
                                + " destino.add(campo), destino.addAll(campo)), copiarlo en una colección local con addAll"
                                + " o con un bucle, o devolver cada elemento convertido a texto."));
    }

    private static java.util.Map<String, Object> evidence(TypeDeclaration<?> owner, String selector, String kind,
            boolean reordered, Optional<String> receiver) {
        java.util.Map<String, Object> evidence = new java.util.LinkedHashMap<>();
        evidence.put("class", owner.getNameAsString());
        evidence.put("member", selector);
        evidence.put("accessor", kind);
        if (reordered) {
            evidence.put("ordered", true);
        }
        receiver.ifPresent(name -> evidence.put("receiver", name));
        return evidence;
    }

    /** El parámetro del tipo propio (o de un rol que cumple) que el método devuelve tal cual, como única sentencia. */
    private static Optional<String> returnedOwnParameter(MethodDeclaration method, TypeDeclaration<?> owner,
            java.util.Set<String> alsoOwnTypes) {
        java.util.Set<String> own = new java.util.HashSet<>(alsoOwnTypes);
        own.add(owner.getNameAsString());
        if (owner instanceof com.github.javaparser.ast.nodeTypes.NodeWithImplements<?> implementing) {
            implementing.getImplementedTypes().forEach(implemented -> own.add(implemented.getNameAsString()));
        }
        Optional<com.github.javaparser.ast.expr.Expression> returned = method.getBody()
                .filter(body -> body.getStatements().size() == 1)
                .flatMap(body -> body.getStatement(0).toReturnStmt())
                .flatMap(com.github.javaparser.ast.stmt.ReturnStmt::getExpression);
        if (returned.isEmpty()) {
            return Optional.empty();
        }
        com.github.javaparser.ast.expr.Expression value = returned.get();
        while (value.isEnclosedExpr() || value.isCastExpr()) {
            value = value.isEnclosedExpr() ? value.asEnclosedExpr().getInner() : value.asCastExpr().getExpression();
        }
        if (!value.isNameExpr()) {
            return Optional.empty();
        }
        String name = value.asNameExpr().getNameAsString();
        return method.getParameterByName(name)
                .filter(parameter -> parameter.getType().isClassOrInterfaceType()
                        && own.contains(parameter.getType().asClassOrInterfaceType().getNameAsString()))
                .map(parameter -> name);
    }

    @Override
    public String toString() {
        return selector + "/" + parameters.size();
    }

    /** Un parámetro del mensaje. */
    private record MessageParameter(VariableName name, ParsedType type) {

        static MessageParameter ofType(ParsedType type, String path) {
            try {
                return new MessageParameter(VariableName.forType(type.typeName()), type);
            } catch (IllegalArgumentException e) {
                throw new InvalidArgument(path, type.typeName().toString(), "un objeto {name, type}").exception();
            }
        }

        Parameter declaration() {
            Parameter parameter = new Parameter();
            parameter.setName(name.toString());
            type.installAsTypeOf(parameter);
            return parameter;
        }
    }
}
