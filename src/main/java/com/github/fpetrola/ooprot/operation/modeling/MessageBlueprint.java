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
    private final ParsedBody body;

    private MessageBlueprint(Modifier.Keyword visibility, boolean classLevel, Selector selector,
            List<MessageParameter> parameters, ParsedType returnType, ParsedBody body) {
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
                parser.body(request.pathOf("body"), request.requiredText("body")));
    }

    /** Una fábrica estática y pública de {@code product}: su tipo de retorno es el del value object. */
    static MessageBlueprint factory(OperationRequest request, SnippetParser parser, String product) {
        return new MessageBlueprint(Modifier.Keyword.PUBLIC, true, parser.selector(request.pathOf("selector"),
                request.requiredText("selector")), parameters(request, parser),
                parser.type(request.pathOf("selector"), product),
                parser.body(request.pathOf("body"), request.requiredText("body")));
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

    /** Una declaración nueva del método, lista para agregar a un tipo. */
    public MethodDeclaration declaration() {
        MethodDeclaration method = new MethodDeclaration();
        method.setName(selector.toString());
        method.addModifier(visibility);
        if (classLevel) {
            method.addModifier(Modifier.Keyword.STATIC);
        }
        returnType.installAsTypeOf(method);
        parameters.forEach(parameter -> method.addParameter(parameter.declaration()));
        body.installAsBodyOf(method);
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
        Accessor accessor = new Accessor(declaration(), owner);
        boolean reordered = accessor.exposesReorderedState();
        return accessor.describe().map(kind -> Rejection.of(RuleId.PRECONDITION_FAILED,
                        "El mensaje '" + selector + "' de " + owner.getNameAsString() + " sería un " + kind
                                + (reordered ? ": devuelve la colección entera, solo que en otro orden; ordenar no descarta"
                                        + " ningún elemento, así que quien lo llama recibe todo el estado."
                                        : ": solo expone estado, no hace nada con él."))
                .withSubcode("ACCESSOR")
                .withEvidence(reordered
                        ? java.util.Map.of("class", owner.getNameAsString(), "member", selector.toString(),
                                "accessor", kind, "ordered", true)
                        : java.util.Map.of("class", owner.getNameAsString(), "member", selector.toString(),
                                "accessor", kind))
                .requiring("Pedirle al objeto que haga el trabajo con su estado (defineMessage con el comportamiento"
                        + " que necesita quien iba a leer el dato); si el dato tiene que salir por la frontera, escalate"
                        + " (exposeForBoundary (planificada)).")
                .notValid("Devolver el campo envuelto (copia, Optional, cast, variable intermedia).",
                        "Renombrar el accesor para que no empiece con get o set.",
                        "Devolver la colección ordenada, al revés o en un tramo que no descarta elementos (subList(0,"
                                + " size()), limit(size()), skip(0))."));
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
