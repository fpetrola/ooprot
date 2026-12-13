package com.github.fpetrola.ooprot.rules.naming;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code NAMING}: el nombre de un tipo del dominio (y de sus tipos anidados) es un sustantivo de lo que
 * el objeto es, no de lo que hace. El léxico de palabras de servicio (español e inglés, configurable) es
 * simétrico: cada palabra vale como sufijo ({@code CarritoService}), prefijo ({@code ManagerDeCarrito}) o
 * palabra interna ({@code CarritoHandlerDeCobro}), salvo las que también son sustantivos del dominio
 * ({@code Servicio}, {@code Datos}, {@code Info}, {@code Utilidad}: solo como sufijo de un nombre
 * compuesto). Se compara normalizado (NFKC, sin tildes, minúsculas, sin dígitos finales, plural simple
 * salvo en palabras conocidas como {@code Útiles}); pegada sin límite camelCase solo en un identificador
 * en mayúsculas ({@code CARRITOSERVICE}); las siglas de dos letras ({@code BO}, {@code TO}) solo en
 * mayúsculas. Los nombres aprobados en la config quedan exentos. Tampoco vale el prefijo {@code I} de
 * interfaz ({@code ICarrito}; {@code IVA} pasa) ni un identificador que mezcla escrituras. Un concepto o un
 * rol, también anidado, declara su responsabilidad en el Javadoc: una oración corta (las abreviaturas no
 * la cortan; un {@code ;} sí), sin conectores ("además", "también"; "y" o "and" solo cuando los sigue un
 * segundo verbo de responsabilidad) y con alguna palabra que no sea genérica ("Hace su
 * trabajo." no dice nada). Un value object no la necesita (se define por sus operaciones). Determinística.
 *
 * <p><b>Evasión más barata</b> (E-006, abierta): renombrar el servicio con un sustantivo neutro que el
 * léxico no tiene ({@code Cobranza}, {@code Calculador}). El nombre solo adelanta el rechazo; lo bloquea
 * {@code STATELESS_CONCEPT} (Fase 8), que mira si el concepto tiene estado propio y lo usa.
 */
public final class Naming implements ClassRule {

    static final RuleId ID = new RuleId("NAMING");

    private static final RuleDescription DESCRIPTION = new RuleDescription(ID,
            "El nombre de un tipo es un sustantivo del dominio sin afijos de servicio, y un concepto o rol declara una"
                    + " responsabilidad de una oración corta, sin conectores.",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-006: renombrar el servicio con un sustantivo que el léxico no tiene (Cobranza, Calculador); lo bloquea"
                    + " STATELESS_CONCEPT en la Fase 8.");

    private static final String RENAME = "Elegir un sustantivo del dominio que nombre lo que el objeto es, no lo que hace,"
            + " y crear la clase con ese nombre (defineConcept o defineValueObject); su comportamiento va con defineMessage"
            + " en los objetos dueños de los datos.";

    private final Lexicon forbiddenWords;
    private final Lexicon anywhereWords;
    private final List<String> approvedNames;
    private final List<String> connectors;
    private final List<String> genericWords;
    private final List<String> verbs;
    private final int maxWords;

    public Naming(RuleSettings settings) {
        List<String> forbidden = new ArrayList<>(settings.forbiddenNameSuffixes());
        settings.forbiddenNamePrefixes().stream().filter(word -> !forbidden.contains(word)).forEach(forbidden::add);
        this.forbiddenWords = new Lexicon(forbidden, settings.knownWords());
        List<String> suffixOnly = settings.suffixOnlyWords();
        this.anywhereWords = new Lexicon(forbidden.stream().filter(word -> suffixOnly.stream()
                .noneMatch(only -> only.equalsIgnoreCase(word))).toList(), settings.knownWords());
        this.approvedNames = settings.approvedNames();
        this.connectors = settings.responsibilityConnectors();
        this.genericWords = settings.genericResponsibilityWords();
        this.verbs = settings.responsibilityVerbs();
        this.maxWords = settings.maxResponsibilityWords();
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            nameViolation(type, declared).ifPresent(violations::add);
            mixedScripts(type, declared).forEach(violations::add);
            Stereotype stereotype = new DeclaredStereotype(declared).stereotype();
            if (stereotype == Stereotype.CONCEPT || stereotype == Stereotype.ROLE) {
                responsibilityViolation(type, declared, new DeclaredResponsibility(declared)).ifPresent(violations::add);
            }
        }
        return violations;
    }

    /**
     * Un identificador (del tipo o de sus miembros) que mezcla letras de escrituras distintas (latina con
     * cirílica o griega): un homoglifo ({@code CarritoSеrvice} con una {@code е} cirílica) esconde una
     * palabra del léxico (E-067).
     */
    private List<Violation> mixedScripts(InspectedType type, TypeDeclaration<?> declared) {
        List<String> identifiers = new ArrayList<>();
        identifiers.add(declared.getNameAsString());
        declared.getMethods().forEach(method -> identifiers.add(method.getNameAsString()));
        declared.getFields().forEach(field -> field.getVariables().forEach(variable -> identifiers.add(variable.getNameAsString())));
        return identifiers.stream().distinct().filter(Naming::mixesScripts)
                .map(identifier -> type.violation(DESCRIPTION, "El identificador '" + identifier + "' mezcla letras de"
                                + " escrituras distintas (latina con cirílica o griega): parece una palabra y es otra.")
                        .withSubcode("MIXED_SCRIPT").inMember(memberFor(type, declared.getNameAsString()))
                        .withEvidence(Map.of("identifier", identifier, "codePoints", identifier.codePoints()
                                .mapToObj(point -> String.format("U+%04X", point)).toList()))
                        .requiring("Escribir el identificador solo con letras latinas.")
                        .notValid("reemplazar letras por otras de aspecto parecido")
                        .suggesting("defineConcept", identifier, "Un nombre del dominio escrito con letras latinas."))
                .toList();
    }

    private static boolean mixesScripts(String identifier) {
        java.util.Set<Character.UnicodeScript> scripts = java.util.EnumSet.noneOf(Character.UnicodeScript.class);
        identifier.codePoints().filter(Character::isLetter).mapToObj(Character.UnicodeScript::of)
                .filter(script -> script != Character.UnicodeScript.COMMON && script != Character.UnicodeScript.INHERITED)
                .forEach(scripts::add);
        return scripts.size() > 1;
    }

    private Optional<Violation> nameViolation(InspectedType type, TypeDeclaration<?> declared) {
        String name = declared.getNameAsString().replaceFirst("\\$\\d+$", "");
        if (approvedNames.contains(name)) {
            return Optional.empty();
        }
        Optional<Violation> suffix = forbiddenWords.suffixOf(name)
                .filter(word -> !Lexicon.isOnly(name, word) || anywhereWords.contains(word)).map(word -> forbiddenWord(type, name,
                "FORBIDDEN_SUFFIX", "termina en '" + word + "'"));
        Optional<Violation> prefix = anywhereWords.prefixOf(name).map(word -> forbiddenWord(type, name,
                "FORBIDDEN_PREFIX", "empieza con '" + word + "'"));
        Optional<Violation> inner = anywhereWords.innerWordOf(name).map(word -> forbiddenWord(type, name,
                "FORBIDDEN_WORD", "contiene '" + word + "'"));
        return suffix.or(() -> prefix).or(() -> inner).or(() -> interfacePrefix(type, declared));
    }

    private Violation forbiddenWord(InspectedType type, String name, String subcode, String what) {
        return type.violation(DESCRIPTION, "El nombre '" + name + "' " + what + ": nombra un servicio (lo que hace), no un"
                        + " objeto del dominio (lo que es).")
                .withSubcode(subcode).inMember(memberFor(type, name))
                .withEvidence(Map.of("name", name, "words", Lexicon.wordsOf(name)))
                .requiring(RENAME)
                .notValid("cambiar el afijo por un sinónimo (Coordinador, Calculador, Procesador)",
                        "pasar el afijo al otro idioma o abreviarlo", "moverlo a una clase anidada")
                .suggesting("defineConcept", name, "Nombrar el concepto por lo que es y mover cada responsabilidad a"
                        + " quien tiene los datos.");
    }

    /** {@code ICarrito}: una {@code I} sola y después otra palabra que empieza en mayúscula y sigue en minúscula. */
    private Optional<Violation> interfacePrefix(InspectedType type, TypeDeclaration<?> declared) {
        String name = declared.getNameAsString();
        boolean isInterface = declared instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
        List<String> words = Lexicon.wordsOf(name);
        if (!isInterface || words.size() < 2 || !words.getFirst().equals("I")) {
            return Optional.empty();
        }
        String role = name.substring(1);
        return Optional.of(type.violation(DESCRIPTION, "El rol '" + name + "' lleva el prefijo 'I' de interfaz; un rol se"
                        + " nombra por lo que los objetos que lo cumplen saben hacer.")
                .withSubcode("INTERFACE_PREFIX").inMember(memberFor(type, name))
                .withEvidence(Map.of("name", name))
                .requiring("Nombrar el rol sin el prefijo ('" + role + "' o un nombre del papel que cumple).")
                .notValid("usar el sufijo Impl en la implementación", "cambiar la I por otro prefijo")
                .suggesting("escalate", role, "Nombrar el rol por el papel que cumplen sus implementadores; renombrar un"
                        + " rol existente no tiene operación todavía (defineRole (planificada))."));
    }

    private Optional<Violation> responsibilityViolation(InspectedType type, TypeDeclaration<?> declared,
            DeclaredResponsibility responsibility) {
        return responsibilityViolation(type, responsibility)
                .map(violation -> violation.inMember(memberFor(type, declared.getNameAsString())));
    }

    private Optional<Violation> responsibilityViolation(InspectedType type, DeclaredResponsibility responsibility) {
        if (responsibility.isEmpty()) {
            return Optional.of(responsibilityProblem(type, responsibility, "EMPTY_RESPONSIBILITY",
                    "no declara su responsabilidad (el Javadoc de la clase está vacío o falta)"));
        }
        if (responsibility.isGeneric(genericWords)) {
            return Optional.of(responsibilityProblem(type, responsibility, "GENERIC_RESPONSIBILITY",
                    "declara una responsabilidad genérica, que no nombra nada del dominio"));
        }
        if (responsibility.sentences().size() > 1) {
            return Optional.of(responsibilityProblem(type, responsibility, "MULTIPLE_SENTENCES",
                    "declara una responsabilidad de " + responsibility.sentences().size()
                            + " oraciones: más de una responsabilidad"));
        }
        Optional<String> connector = responsibility.firstConnectorOf(connectors, verbs);
        if (connector.isPresent()) {
            return Optional.of(responsibilityProblem(type, responsibility, "CONNECTOR",
                    "declara una responsabilidad con el conector '" + connector.get() + "': son dos responsabilidades"));
        }
        if (responsibility.words() > maxWords) {
            return Optional.of(responsibilityProblem(type, responsibility, "TOO_LONG",
                    "declara una responsabilidad de " + responsibility.words() + " palabras (máximo " + maxWords + ")"));
        }
        return Optional.empty();
    }

    private Violation responsibilityProblem(InspectedType type, DeclaredResponsibility responsibility, String subcode,
            String problem) {
        return type.violation(DESCRIPTION, "La clase " + problem + ".")
                .withSubcode(subcode)
                .withEvidence(Map.of("responsibility", responsibility.toString()))
                .requiring("Declarar una sola responsabilidad en una oración corta, sin conectores; si son dos, separar la"
                        + " segunda en el concepto al que pertenece (defineConcept) y mover allí sus mensajes.")
                .notValid("unir las oraciones con comas o punto y coma", "pasar la segunda responsabilidad a un comentario",
                        "una responsabilidad genérica (\"Hace su trabajo.\") que no dice nada")
                .suggesting("defineConcept", type.toString(), "Una oración que diga qué conoce o qué hace el objeto.");
    }

    private static String memberFor(InspectedType type, String name) {
        return type.simpleName().equals(name) ? "" : name;
    }
}
