package com.github.fpetrola.ooprot.rules.identity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * {@code INTERNAL_LOOKUP_AS_COLLABORATION} (Fase 7, plan §8.6): adentro del dominio no se busca al receptor por un
 * valor que lo identifica; se lo conoce por referencia. Tres formas, con cualquier nombre y cualquier tipo del valor
 * (un {@code String}, un entero, un value object que lo envuelve, también uno legítimo como {@code Isbn}: P-7):
 * <ul>
 * <li>{@code MAP_BY_KEY} (C1): un {@code Map} hacia un concepto o un rol (o hacia colecciones de ellos) cuya clave no
 *     es un objeto del dominio por referencia, en un campo, un parámetro, un retorno o una variable local;</li>
 * <li>{@code SELECTION_BY_VALUE} y {@code SELECTION_BY_POSITION} (C2, {@link LookupPattern}): filtrar o recorrer una
 *     colección de conceptos comparando por igualdad con un valor recibido, o elegir por un índice recibido, y hablarle
 *     al elegido o devolverlo;</li>
 * <li>{@code RETURNS_TOKEN} (C5): un mensaje que crea un concepto, lo guarda en una colección propia y devuelve otra
 *     cosa (un id, una posición) en lugar del objeto.</li>
 * </ul>
 * Casos legítimos vecinos: {@code Map<Libro, Dinero>} (L-004: el valor no es un concepto), {@code Map<Repartidor,
 * Pedido>} (clave por referencia), una clave enum del dominio (una categoría, no una identidad: zona gris), el filtro
 * por comportamiento (L-006), la selección que no depende de un parámetro (L-013) y el mensaje que devuelve el objeto
 * que crea (L-010). Determinística; si el solver no tipa una expresión, sobre esa expresión no decide.
 *
 * <p>Si los elementos son estado propio de la clase (ningún mensaje ni constructor recibe uno), el {@code required} pide
 * guardar ese estado por el valor que lo distingue, no conservar una referencia que nadie tiene (D-135).
 *
 * <p><b>Evasión más barata</b> (E-148, abierta): buscar sin un valor recibido que se compare, con listas paralelas
 * ({@code clientes.get(legajos.indexOf(legajo))}) o con el id guardado en un campo. Las formas de E-129, E-130 y de la
 * revisión de la Fase 7 (encontrado en una local, valor por una local, otros terminales, predicados fuera de forma,
 * delegación con varios {@code return} o sobre un rol, {@code while}, ternario) están cerradas (D-127, D-130, D-134).
 */
public final class InternalLookupAsCollaboration implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("INTERNAL_LOOKUP_AS_COLLABORATION"),
            "Adentro del dominio no se busca al receptor por un valor que lo identifica (un mapa por clave, un filtro o un"
                    + " recorrido por igualdad, un índice recibido, un id devuelto en lugar del objeto creado).",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-148: buscar sin un valor recibido que se compare (listas paralelas con indexOf, el id en un campo),"
                    + " abierta; las formas de E-129, E-130 y E-131 a E-141 están cerradas (D-130).");

    static final String REQUIRED = "Conservar la referencia. Declarar el colaborador como el objeto (addCollaborator con"
            + " su tipo, por ejemplo Cliente) y enviarle el mensaje directamente; el mensaje que crea el objeto devuelve el"
            + " objeto. La traducción de un identificador externo a objeto se hace fuera del dominio, en el adaptador.";
    static final String[] NOT_VALID = {"renombrar el tipo o el campo", "agregarle una operación trivial al wrapper",
        "cambiar el Map por una lista con búsqueda", "buscar por posición o por nombre", "mover la búsqueda a otra clase",
        "usar String directamente"};

    private static final Set<String> STORING_CALLS = Set.of("add", "put", "offer", "push", "addLast", "addFirst",
            "putIfAbsent", "set");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            String prefix = type.isMain(declared) ? "" : declared.getNameAsString() + ".";
            for (FieldDeclaration field : declared.getFields()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    mapByKey(type, variable.getType(), prefix + variable.getNameAsString(), "campo").ifPresent(violations::add);
                }
            }
            for (CallableDeclaration<?> callable : callables(declared)) {
                String member = prefix + callable.getNameAsString() + "/" + callable.getParameters().size();
                for (Parameter parameter : callable.getParameters()) {
                    mapByKey(type, parameter.getType(), member, "parámetro " + parameter.getNameAsString())
                            .ifPresent(violations::add);
                }
                if (callable instanceof MethodDeclaration method) {
                    mapByKey(type, method.getType(), member, "retorno").ifPresent(violations::add);
                    returnsToken(type, method, member).ifPresent(violations::add);
                }
                for (VariableDeclarator local : callable.findAll(VariableDeclarator.class)) {
                    mapByKey(type, local.getType(), member, "variable " + local.getNameAsString()).ifPresent(violations::add);
                }
                for (LookupPattern.Lookup lookup : new LookupPattern(callable).lookups()) {
                    violations.add(selection(type, declared, member, lookup));
                }
            }
        }
        return violations;
    }

    private static List<CallableDeclaration<?>> callables(TypeDeclaration<?> declared) {
        List<CallableDeclaration<?>> callables = new ArrayList<>(declared.getMethods());
        callables.addAll(declared.getConstructors());
        return callables;
    }

    /** C1: {@code Map<K, V>} con {@code V} un concepto o rol (o colecciones de ellos) y {@code K} que no lo es. */
    private static Optional<Violation> mapByKey(InspectedType type, Type written, String member, String place) {
        Optional<ResolvedType> resolved = DomainTypes.of(written);
        Optional<List<ResolvedType>> arguments = resolved.flatMap(DomainTypes::mapArguments);
        if (arguments.isEmpty()) {
            return Optional.empty();
        }
        ResolvedType key = arguments.get().get(0);
        ResolvedType value = arguments.get().get(1);
        boolean keyByReference = key.isTypeVariable() || key.isWildcard() || DomainTypes.isReferenceObject(key)
                || DomainTypes.isDomainEnum(key);
        if (keyByReference || !DomainTypes.leadsToReferenceObject(value)) {
            return Optional.empty();
        }
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", type.toString());
        evidence.put("member", member);
        evidence.put("place", place);
        evidence.put("type", written.asString());
        evidence.put("key", key.describe());
        evidence.put("line", DomainTypes.lineOf(written));
        return Optional.of(type.violation(DESCRIPTION, "El " + place + " de tipo " + written.asString() + " guarda objetos"
                        + " del dominio por una clave (" + simple(key) + "): para hablarle a uno hay que buscarlo por un"
                        + " valor que lo identifica, un id aunque no se llame así.", evidence)
                .withSubcode("MAP_BY_KEY").inMember(member)
                .requiring(REQUIRED)
                .notValid(NOT_VALID)
                .suggesting("addCollaborator", member, "Quien necesita al objeto lo recibe por referencia; quien lo crea"
                        + " lo devuelve."));
    }

    private static Violation selection(InspectedType type, TypeDeclaration<?> declared, String member,
            LookupPattern.Lookup lookup) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", type.toString());
        evidence.put("member", member);
        evidence.put("line", DomainTypes.lineOf(lookup.node()));
        evidence.put("expression", firstLine(lookup.node()));
        evidence.put("element", lookup.elementType());
        lookup.valueType().ifPresent(value -> evidence.put("value", value));
        boolean byPosition = lookup.subcode().equals("SELECTION_BY_POSITION");
        String element = simple(lookup.elementType());
        String required = ownState(declared, element)
                ? ownStateRequired(declared.getNameAsString(), element, lookup.valueType().map(InternalLookupAsCollaboration::simple))
                : REQUIRED + " Si quien llama tiene el valor, que tenga el objeto.";
        return type.violation(DESCRIPTION, "'" + member + "' busca un " + element
                        + (byPosition ? " por una posición que recibe" : " comparándolo con un valor que recibe")
                        + " y le habla al que encuentra: valor recibido → búsqueda del objeto → mensaje al objeto"
                        + " encontrado. Es usar un id, aunque esté envuelto o se llame de otra forma.", evidence)
                .withSubcode(lookup.subcode()).inMember(member)
                .requiring(required)
                .notValid(NOT_VALID)
                .suggesting("addCollaborator", member, "El emisor recibe y guarda la referencia al objeto, no su id.");
    }

    /**
     * Los elementos son estado propio de la clase si ningún mensaje ni constructor recibe uno (ni una colección de ellos):
     * nadie de afuera tiene la referencia, así que no hay un emisor que la pueda conservar (D-135).
     */
    private static boolean ownState(TypeDeclaration<?> declared, String element) {
        return callables(declared).stream().flatMap(callable -> callable.getParameters().stream())
                .noneMatch(parameter -> parameter.getType().findAll(com.github.javaparser.ast.type.ClassOrInterfaceType.class)
                        .stream().anyMatch(named -> named.getNameAsString().equals(element))
                        || parameter.getType() instanceof com.github.javaparser.ast.type.ClassOrInterfaceType named
                                && named.getNameAsString().equals(element));
    }

    private static String ownStateRequired(String owner, String element, Optional<String> value) {
        String key = value.orElse("el valor");
        return "Los " + element + " son estado propio de " + owner + ": nadie de afuera tiene la referencia. Guardar ese"
                + " estado por el valor que lo distingue, un Map<" + key + ", ...> con lo que hoy guarda cada " + element
                + " como valor (como Map<Libro, Cantidad> en el carrito de L-005), en lugar de una colección de " + element
                + " que se recorre comparando con " + (value.isPresent() ? "un " + key : key) + ".";
    }

    /**
     * C5: el método crea un concepto, lo guarda en una colección o un mapa propio y devuelve un valor de identidad que
     * no es el objeto creado.
     */
    private static Optional<Violation> returnsToken(InspectedType type, MethodDeclaration method, String member) {
        if (method.getType().isVoidType() || method.getBody().isEmpty()) {
            return Optional.empty();
        }
        Optional<ResolvedType> returnType = DomainTypes.of(method.getType());
        if (returnType.filter(DomainTypes::isIdentityValue).isEmpty()) {
            return Optional.empty();
        }
        Set<String> fields = new HashSet<>();
        method.findAncestor(TypeDeclaration.class).ifPresent(owner -> ((TypeDeclaration<?>) owner).getFields()
                .forEach(field -> field.getVariables().forEach(variable -> fields.add(variable.getNameAsString()))));
        for (ObjectCreationExpr creation : method.findAll(ObjectCreationExpr.class)) {
            if (DomainTypes.of(creation).filter(DomainTypes::isReferenceObject).isEmpty()) {
                continue;
            }
            Set<String> carriers = carriersOf(creation);
            if (storedInOwnCollection(method, creation, carriers, fields) && !returnsCreated(method, creation, carriers)) {
                Map<String, Object> evidence = new LinkedHashMap<>();
                evidence.put("class", type.toString());
                evidence.put("member", member);
                evidence.put("line", DomainTypes.lineOf(creation));
                evidence.put("created", creation.getType().asString());
                evidence.put("returns", method.getType().asString());
                return Optional.of(type.violation(DESCRIPTION, "'" + member + "' crea un " + creation.getType().asString()
                                + ", lo guarda adentro y devuelve un " + method.getType().asString() + " en lugar del objeto:"
                                + " quien lo llame va a tener que volver con ese valor para que lo busquen.", evidence)
                        .withSubcode("RETURNS_TOKEN").inMember(member)
                        .requiring(REQUIRED)
                        .notValid(NOT_VALID)
                        .suggesting("defineMessage", member, "El mensaje que crea el objeto devuelve el objeto."));
            }
        }
        return Optional.empty();
    }

    /** Los nombres locales que guardan el objeto creado ({@code Carrito c = new Carrito();}, {@code c = new Carrito();}). */
    private static Set<String> carriersOf(ObjectCreationExpr creation) {
        Set<String> carriers = new HashSet<>();
        Node parent = creation.getParentNode().orElse(null);
        if (parent instanceof VariableDeclarator variable) {
            carriers.add(variable.getNameAsString());
        } else if (parent instanceof AssignExpr assignment && assignment.getTarget() instanceof NameExpr name) {
            carriers.add(name.getNameAsString());
        }
        return carriers;
    }

    private static boolean storedInOwnCollection(MethodDeclaration method, ObjectCreationExpr creation, Set<String> carriers,
            Set<String> fields) {
        for (MethodCallExpr call : method.findAll(MethodCallExpr.class)) {
            boolean onField = call.getScope().filter(scope -> scope instanceof NameExpr name
                    && fields.contains(name.getNameAsString())
                    || scope instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr).isPresent();
            if (onField && STORING_CALLS.contains(call.getNameAsString()) && call.getArguments().stream()
                    .anyMatch(argument -> argument == creation || argument instanceof NameExpr name
                            && carriers.contains(name.getNameAsString()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean returnsCreated(MethodDeclaration method, ObjectCreationExpr creation, Set<String> carriers) {
        return method.findAll(ReturnStmt.class).stream().anyMatch(returned -> returned.getExpression().filter(expression ->
                expression == creation || expression.isAncestorOf(creation)
                        || expression.findAll(NameExpr.class).stream().anyMatch(name -> carriers.contains(name.getNameAsString())))
                .isPresent());
    }

    private static String simple(ResolvedType type) {
        return simple(type.describe());
    }

    private static String simple(String described) {
        String raw = described.replaceAll("<.*", "");
        return raw.substring(raw.lastIndexOf('.') + 1) + (described.contains("<") ? described.substring(described.indexOf('<')) : "");
    }

    private static String firstLine(Node node) {
        String text = node.toString();
        int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end) + " ...";
    }

    @Override
    public String toString() {
        return DESCRIPTION.toString();
    }
}
