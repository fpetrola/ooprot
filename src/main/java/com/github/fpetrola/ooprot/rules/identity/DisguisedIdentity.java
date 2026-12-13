package com.github.fpetrola.ooprot.rules.identity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.ModelRule;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;

/**
 * {@code DISGUISED_IDENTITY} (Fase 7, plan §8.6): un value object que es un id encubierto, y quien lo guarda en lugar
 * de la referencia al objeto. Regla de modelo (necesita ver todos los tipos) y heurística: suma la evidencia en un
 * {@link IdentityScore} con los pesos y umbrales de la config protegida. Tres hallazgos:
 * <ul>
 * <li>{@code IDENTITY_TOKEN}, sobre el value object: es una ficha opaca ({@link OpaqueToken}) y además su nombre tiene
 *     una palabra de identificador (B1), es el de otro tipo más un afijo (B2: {@code ClienteId} con {@code Cliente}) o
 *     se acuña con una sucesión o un contador (C4, solo sobre una ficha: una escala como {@code Piso} también tiene
 *     sucesor, L-019). Con B2 y sin la forma de ficha también hay hallazgo (D-129): rechazo si el dueño es un concepto
 *     o un rol y el value object no guarda más que el id ({@code ClienteId(long numero)} con un umbral), señal si no.
 *     Sin ficha ni B2 no hay hallazgo sobre el tipo: un {@code NumeroDeTarjeta} con Luhn tiene nombre de id pero
 *     comportamiento propio (L-007).</li>
 * <li>{@code REFERENCE_BY_VALUE}, sobre el campo de quien lo guarda (C3): el tipo identifica a otro (por B2, porque un
 *     único concepto lo guarda como dato propio, o porque otro lo guarda en un campo con el nombre de ese concepto,
 *     D-131) y el que lo guarda no es ese otro. Se rechaza en la operación que introduce el campo; un concepto que
 *     guarda su propio identificador no es una referencia por valor, y un {@code Telefono} que guardan dos conceptos
 *     sin correlación de nombre es un dato de los dos (L-023).</li>
 * <li>{@code RAW_REFERENCE}, sobre el campo crudo de un value object (C3 con un texto o un entero, E-090): el campo
 *     nombra a un concepto ({@code Reserva.cliente}) o es un identificador específico que otro tipo también tiene
 *     ({@code Item.isbn} y {@code Libro.isbn}). Los conceptos con campos crudos ya los rechaza
 *     {@code PRIMITIVE_COLLABORATOR}. Con dos value objects que comparten el identificador no hay forma estructural de
 *     saber cuál es el dueño: el hallazgo sale en los dos (D-125), y bloquea en la escritura que introduce el segundo.
 *     El texto que solo se llama como un concepto, sin afijo ({@code Direccion.ciudad}), es una señal, y con dueño
 *     concepto el {@code required} no pide un campo de ese tipo, que un value object no puede guardar (D-132).</li>
 * </ul>
 * Desde el umbral de rechazo es {@code error}; entre el de señal y el de rechazo, {@code human_review}.
 *
 * <p><b>Evasión más barata</b> (E-128): darle al value object una operación que calcule algo con su dato (deja de ser
 * ficha) sin cambiar el uso y sin un nombre del léxico; si se lo usa para buscar, lo ve
 * {@code INTERNAL_LOOKUP_AS_COLLABORATION}, y si otro concepto lo guarda en un campo con el nombre del dueño, B2 con C3
 * rechaza igual (D-131). Guardado en un campo que no nombra al dueño, no llega ni a señal.
 */
public final class DisguisedIdentity implements ModelRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("DISGUISED_IDENTITY"),
            "Un value object no es un id encubierto (ficha opaca con nombre o uso de identificador) y nadie guarda un"
                    + " valor así en lugar de la referencia al objeto.",
            Scope.MODEL, Severity.ERROR, RuleKind.HEURISTIC,
            "E-128: darle al value object una operación que calcule con su dato para que deje de ser ficha opaca y no"
                    + " usar un nombre del léxico; si se lo usa para buscar lo ve INTERNAL_LOOKUP_AS_COLLABORATION, y si"
                    + " otro lo guarda en un campo con el nombre del dueño, B2 con C3 rechaza igual.");

    private static final Set<String> RAW_IDENTITY = Set.of("String", "CharSequence", "int", "long", "short", "byte",
            "char", "Integer", "Long", "Short", "Byte", "Character", "BigInteger", "UUID");

    private final RuleSettings settings;
    private final IdentityLexicon lexicon;

    public DisguisedIdentity(RuleSettings settings) {
        this.settings = settings;
        this.lexicon = new IdentityLexicon(settings);
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    /** Un tipo del dominio (principal o anidado) con la clase del archivo que lo declara. */
    private record Declared(InspectedType file, TypeDeclaration<?> type) {

        String name() {
            return type.getNameAsString();
        }

        Stereotype stereotype() {
            return new DeclaredStereotype(type).stereotype();
        }

        boolean isValueObject() {
            return !type.isEnumDeclaration() && stereotype() == Stereotype.VALUE_OBJECT;
        }

        boolean isConcept() {
            return stereotype() == Stereotype.CONCEPT;
        }

        String member(String field) {
            return (file.isMain(type) ? "" : name() + ".") + field;
        }
    }

    @Override
    public List<Violation> check(List<InspectedType> model) {
        List<Declared> declared = new ArrayList<>();
        model.forEach(file -> file.declaredTypes().forEach(type -> declared.add(new Declared(file, type))));
        Set<String> opaque = opaqueTokens(declared);
        List<String> names = declared.stream().filter(each -> !each.type().isEnumDeclaration()).map(Declared::name).toList();
        List<Violation> violations = new ArrayList<>();
        for (Declared token : declared) {
            if (!token.isValueObject()) {
                continue;
            }
            Optional<String> owner = lexicon.correlatedWith(token.name(), names.stream()
                    .filter(name -> !name.equals(token.name())).toList());
            IdentityScore score = typeScore(token, opaque, owner, declared);
            if (score.has("A") && score.reviews()) {
                violations.add(identityToken(token, score, score.rejects()));
            } else if (owner.isPresent()) {
                boolean rejects = isReferenceObject(owner.get(), declared)
                        && new OpaqueToken(token.type(), opaque::contains).holdsOnlyIdentity();
                violations.add(identityToken(token, score, rejects));
            }
            violations.addAll(referencesByValue(token, score, owner, declared));
            violations.addAll(rawReferences(token, declared));
        }
        return violations;
    }

    /** Las fichas opacas del dominio, hasta un punto fijo (una envoltura de una ficha también lo es). */
    private static Set<String> opaqueTokens(List<Declared> declared) {
        Set<String> opaque = new HashSet<>();
        boolean grew = true;
        while (grew) {
            grew = false;
            for (Declared each : declared) {
                if (!opaque.contains(each.name()) && new OpaqueToken(each.type(), opaque::contains).isOpaque()) {
                    opaque.add(each.name());
                    grew = true;
                }
            }
        }
        return opaque;
    }

    private IdentityScore typeScore(Declared token, Set<String> opaque, Optional<String> owner, List<Declared> declared) {
        IdentityScore score = new IdentityScore(settings);
        OpaqueToken shape = new OpaqueToken(token.type(), opaque::contains);
        if (opaque.contains(token.name())) {
            score = score.opaque("ficha opaca (solo se compara, se valida o se devuelve: " + shape.operations() + ")");
        }
        Optional<String> affix = lexicon.affixIn(token.name())
                .or(() -> shape.fieldNames().stream().map(lexicon::affixIn).flatMap(Optional::stream).findFirst());
        if (affix.isPresent()) {
            score = score.affix("palabra de identificador '" + affix.get() + "'");
        }
        if (owner.isPresent()) {
            score = score.correlation("el nombre es el de " + owner.get() + " con un afijo de identificador");
        }
        if (opaque.contains(token.name()) && (shape.mints() || mintedElsewhere(token, declared))) {
            score = score.minting("se acuña con una sucesión o un contador (C4)");
        }
        return score;
    }

    /**
     * B2 sin A (D-129): el nombre es el de otro tipo con un afijo, pero tiene una operación real. Rechaza si el dueño es
     * un concepto o un rol y el value object no tiene más estado que el id; si no, es una señal.
     */
    private static boolean isReferenceObject(String name, List<Declared> declared) {
        return declared.stream().anyMatch(each -> each.name().equals(name)
                && (each.isConcept() || each.stereotype() == Stereotype.ROLE));
    }

    private Violation identityToken(Declared token, IdentityScore score, boolean rejects) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", token.file().toString());
        evidence.put("valueObject", token.name());
        evidence.putAll(score.asEvidence());
        Violation violation = token.file().violation(DESCRIPTION, "El value object '" + token.name() + "' parece un id"
                        + " encubierto (puntaje " + score.total() + ": " + score.inWords() + "): " + (score.has("A")
                                ? "su estado solo sirve para decir \"soy el mismo\"."
                                : "aunque tenga una operación propia, se llama como otro tipo del dominio con un afijo de"
                                        + " identificador" + (rejects ? " y no guarda más que el id." : "."))
                        + " Encapsular un id en una clase no cambia que se lo use para identificar a un objeto.", evidence)
                .withSubcode("IDENTITY_TOKEN").inMember(token.file().isMain(token.type()) ? "" : token.name())
                .requiring(required("el objeto que identifica"))
                .notValid(InternalLookupAsCollaboration.NOT_VALID)
                .suggesting("addCollaborator", token.name(), "Quien guarda o recibe este valor guarda o recibe el objeto.");
        return rejects ? violation : violation.withSeverity(Severity.HUMAN_REVIEW);
    }

    /**
     * C3: los campos de otros tipos que guardan la ficha cuando identifica a un tercero. El dueño sale de la correlación
     * del nombre del tipo (B2) o, sin ella, del único concepto que lo guarda directamente. Si lo guardan directamente dos
     * o más conceptos, el dueño es el que otro nombra en su campo ({@code Licencia.empleado} de tipo {@code Legajo} con
     * {@code Empleado.legajo}); sin esa correlación no se infiere ninguno: un {@code Telefono} en {@code Persona} y en
     * {@code Sucursal} es un dato de los dos (D-131).
     */
    private List<Violation> referencesByValue(Declared token, IdentityScore typeScore, Optional<String> correlated,
            List<Declared> declared) {
        Set<String> owners = new LinkedHashSet<>();
        if (correlated.isPresent()) {
            owners.add(correlated.get());
        } else {
            List<Declared> direct = declared.stream().filter(Declared::isConcept).filter(each -> fieldsOf(each.type())
                    .values().stream().anyMatch(type -> isDirectly(type, token.name()))).toList();
            if (direct.size() == 1) {
                owners.add(direct.getFirst().name());
            } else {
                for (Declared holder : declared) {
                    fieldsOf(holder.type()).forEach((field, type) -> direct.stream()
                            .filter(candidate -> !candidate.name().equals(holder.name()) && mentions(type, token.name())
                                    && lexicon.namesType(field, candidate.name()))
                            .forEach(candidate -> owners.add(candidate.name())));
                }
            }
        }
        List<Violation> violations = new ArrayList<>();
        for (Declared holder : declared) {
            if (holder.name().equals(token.name()) || holder.type().isEnumDeclaration()) {
                continue;
            }
            Optional<String> other = owners.stream().filter(owner -> !owner.equals(holder.name())).findFirst();
            if (other.isEmpty()) {
                continue;
            }
            fieldsOf(holder.type()).forEach((field, type) -> {
                if (mentions(type, token.name())) {
                    IdentityScore score = typeScore.referenceByValue(holder.name() + " guarda un " + token.name()
                            + " que identifica a " + other.get());
                    if (!score.has("B2") && lexicon.namesType(field, other.get())) {
                        score = score.correlation("el campo '" + field + "' se llama como " + other.get());
                    }
                    if (score.reviews()) {
                        violations.add(referenceByValue(holder, field, type, token, other.get(),
                                isReferenceObject(other.get(), declared), score));
                    }
                }
            });
        }
        return violations;
    }

    private Violation referenceByValue(Declared holder, String field, Type type, Declared token, String owner,
            boolean ownerIsReference, IdentityScore score) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", holder.file().toString());
        evidence.put("field", holder.member(field));
        evidence.put("type", type.asString());
        evidence.put("identifies", owner);
        evidence.putAll(score.asEvidence());
        Violation violation = holder.file().violation(DESCRIPTION, "'" + holder.name() + "' guarda en '" + field + "' un "
                        + token.name() + " (puntaje " + score.total() + ": " + score.inWords() + "): conoce a " + owner
                        + " por un valor en lugar de por referencia.", evidence)
                .withSubcode("REFERENCE_BY_VALUE").inMember(holder.member(field))
                .notValid(InternalLookupAsCollaboration.NOT_VALID);
        if (holder.isValueObject() && ownerIsReference) {
            violation = violation.requiring(requiredInValueObject(holder.name(), owner))
                    .suggesting("defineConcept", holder.name(), holder.name() + " como concepto con un colaborador de tipo "
                            + owner + ".");
        } else {
            violation = violation.requiring(required(owner))
                    .suggesting("addCollaborator", holder.name(), "Un colaborador de tipo " + owner + " en lugar del "
                            + token.name() + ".");
        }
        return score.rejects() ? violation : violation.withSeverity(Severity.HUMAN_REVIEW);
    }

    /** C3 con un texto o un entero dentro de un value object (E-090). */
    private List<Violation> rawReferences(Declared holder, List<Declared> declared) {
        List<Violation> violations = new ArrayList<>();
        for (Map.Entry<String, Type> field : fieldsOf(holder.type()).entrySet()) {
            String name = field.getKey();
            String written = OpaqueToken.simpleName(field.getValue());
            if (!RAW_IDENTITY.contains(written)) {
                continue;
            }
            Optional<String> affix = lexicon.affixIn(name);
            for (Declared other : declared) {
                if (other.name().equals(holder.name()) || other.type().isEnumDeclaration()) {
                    continue;
                }
                boolean namesIt = lexicon.namesType(name, other.name()) && (other.isConcept()
                        || other.stereotype() == Stereotype.ROLE || affix.isPresent());
                boolean sameIdentifier = lexicon.isIdentifierName(name) && fieldsOf(other.type()).entrySet().stream()
                        .anyMatch(theirs -> theirs.getKey().equals(name)
                                && OpaqueToken.simpleName(theirs.getValue()).equals(written));
                if (namesIt || sameIdentifier) {
                    IdentityScore score = new IdentityScore(settings).opaque("dato crudo " + written);
                    if (affix.isPresent()) {
                        score = score.affix("palabra de identificador '" + affix.get() + "'");
                    }
                    score = score.referenceByValue(namesIt ? "el campo nombra a " + other.name()
                            : other.name() + " tiene el mismo identificador '" + name + "'");
                    boolean ownerIsReference = other.isConcept() || other.stereotype() == Stereotype.ROLE;
                    boolean onlyNamesIt = namesIt && !sameIdentifier && affix.isEmpty() && ownerIsReference;
                    if (score.reviews()) {
                        violations.add(rawReference(holder, name, written, other.name(), ownerIsReference,
                                score.rejects() && !onlyNamesIt, score));
                    }
                    break;
                }
            }
        }
        return violations;
    }

    /**
     * @param ownerIsReference el dueño es un concepto o un rol: un value object no lo puede guardar (MUTABLE_VO_FIELD),
     *                         así que la salida no es un campo de ese tipo sino un concepto (D-132)
     * @param rejects          sin afijo ni identificador específico, el texto que solo se llama como un concepto
     *                         ({@code Direccion.ciudad}) es una señal: puede ser un dato descriptivo (D-132)
     */
    private Violation rawReference(Declared holder, String field, String written, String owner, boolean ownerIsReference,
            boolean rejects, IdentityScore score) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", holder.file().toString());
        evidence.put("field", holder.member(field));
        evidence.put("type", written);
        evidence.put("identifies", owner);
        evidence.putAll(score.asEvidence());
        Violation violation = holder.file().violation(DESCRIPTION, "El value object '" + holder.name() + "' guarda en '"
                        + field + "' el identificador crudo (" + written + ") de " + owner + " en lugar de " + owner
                        + ": es la referencia por valor escondida en un value object.", evidence)
                .withSubcode("RAW_REFERENCE").inMember(holder.member(field))
                .notValid(InternalLookupAsCollaboration.NOT_VALID)
                .notValid("convertir el value object a texto para guardarlo");
        violation = ownerIsReference
                ? violation.requiring(requiredInValueObject(holder.name(), owner) + (rejects ? "" : " Si '" + field
                        + "' es solo un dato descriptivo (el nombre de una ciudad en una dirección) y no identifica a "
                        + owner + ", no hace falta cambiarlo: por eso es una señal para revisión humana."))
                        .suggesting("defineConcept", holder.name(), holder.name() + " como concepto con un colaborador"
                                + " de tipo " + owner + ".")
                : violation.requiring(required(owner))
                        .suggesting("defineValueObject", holder.name(), "Que el campo sea de tipo " + owner + ".");
        return rejects ? violation : violation.withSeverity(Severity.HUMAN_REVIEW);
    }

    /** La salida cuando quien guarda la referencia por valor es un value object y el dueño es un concepto o un rol. */
    private static String requiredInValueObject(String holder, String owner) {
        return "Un value object no guarda conceptos (MUTABLE_VO_FIELD): si " + holder + " tiene que conocer a " + owner
                + ", " + holder + " es un concepto (defineConcept con un colaborador de tipo " + owner + "), o el concepto"
                + " que usa el " + holder + " es el que guarda la referencia a " + owner + " y le envía el mensaje"
                + " directamente. La traducción de un identificador externo a objeto se hace fuera del dominio.";
    }

    private static String required(String owner) {
        return "Conservar la referencia. Declarar el colaborador como " + owner + " (addCollaborator) y enviarle el mensaje"
                + " directamente; el mensaje que crea el objeto devuelve el objeto. La traducción de un identificador"
                + " externo a objeto se hace fuera del dominio, en el adaptador.";
    }

    /** C4 fuera del propio tipo: {@code new T(contador++)}, {@code new T(ultimo + 1)} con {@code ultimo} un campo. */
    private static boolean mintedElsewhere(Declared token, List<Declared> declared) {
        for (Declared each : declared) {
            Set<String> fields = fieldsOf(each.type()).keySet();
            for (ObjectCreationExpr creation : each.type().findAll(ObjectCreationExpr.class)) {
                if (!creation.getType().getNameAsString().equals(token.name())) {
                    continue;
                }
                for (Expression argument : creation.getArguments()) {
                    boolean counts = !argument.findAll(UnaryExpr.class, unary -> unary.getOperator().isPostfix()
                            || unary.getOperator() == UnaryExpr.Operator.PREFIX_INCREMENT
                            || unary.getOperator() == UnaryExpr.Operator.PREFIX_DECREMENT).isEmpty();
                    boolean steps = argument instanceof BinaryExpr binary
                            && binary.getOperator() == BinaryExpr.Operator.PLUS && binary.getRight() instanceof LiteralExpr
                            && binary.getLeft() instanceof NameExpr name && fields.contains(name.getNameAsString())
                            && !each.name().equals(token.name());
                    if (counts || steps) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Los campos de instancia (y componentes de record) con su tipo escrito. */
    private static Map<String, Type> fieldsOf(TypeDeclaration<?> type) {
        Map<String, Type> fields = new LinkedHashMap<>();
        if (type instanceof com.github.javaparser.ast.body.RecordDeclaration record) {
            record.getParameters().forEach(parameter -> fields.put(parameter.getNameAsString(), parameter.getType()));
        }
        for (FieldDeclaration field : type.getFields()) {
            if (!field.isStatic()) {
                field.getVariables().forEach(variable -> fields.put(variable.getNameAsString(), variable.getType()));
            }
        }
        return fields;
    }

    private static boolean isDirectly(Type type, String name) {
        return type instanceof ClassOrInterfaceType named && named.getNameAsString().equals(name);
    }

    private static boolean mentions(Type type, String name) {
        return type.findAll(ClassOrInterfaceType.class).stream().anyMatch(named -> named.getNameAsString().equals(name));
    }

    @Override
    public String toString() {
        return DESCRIPTION.toString();
    }
}
