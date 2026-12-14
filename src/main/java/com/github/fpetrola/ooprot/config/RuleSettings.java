package com.github.fpetrola.ooprot.config;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

/**
 * Los léxicos, umbrales y listas blancas de las reglas de diseño, de la sección {@code rules} de
 * {@code config.json}. Los edita un humano; la LLM no puede tocarlos (mcp1.md §7). Cada lista que falta
 * toma la del perfil por defecto, que trae español e inglés activos a la vez (D-010); una lista
 * presente reemplaza entera a la del perfil. Los nombres de tipos van calificados; {@code paquete.*}
 * abarca un paquete entero.
 */
public final class RuleSettings {

    private static final List<String> DEFAULT_FORBIDDEN_SUFFIXES = List.of(
            "Service", "Manager", "Helper", "Util", "Utils", "Handler", "Processor", "Controller", "Data", "Info", "DTO",
            "Dto", "Impl", "Svc", "Mgr", "Repository", "Facade", "Bean", "Entity", "BO", "TO", "Wrapper", "Logic",
            "Gestor", "Manejador", "Procesador", "Controlador", "Ayudante", "Utilitario", "Gerenciador");
    private static final List<String> DEFAULT_FORBIDDEN_PREFIXES = List.of(
            "Servicio", "Gestor", "Manejador", "Procesador", "Controlador", "Ayudante", "Utilidad", "Utilidades", "Datos",
            "Info", "Informacion");
    private static final List<String> DEFAULT_CONNECTORS = List.of(
            "y además", "y también", "e incluso", "además", "también", "asimismo", "así como", "y", "e",
            "and also", "as well as", "also", "in addition", "and");
    private static final List<String> DEFAULT_RESPONSIBILITY_VERBS = List.of(
            "conoce", "registra", "calcula", "valida", "cobra", "envía", "notifica", "guarda", "imprime", "recuerda",
            "factura", "vende", "agrega", "quita", "borra", "elimina", "actualiza", "crea", "genera", "emite", "mantiene",
            "controla", "verifica", "decide", "informa", "muestra", "lee", "escribe", "carga", "procesa", "gestiona",
            "administra", "publica", "reserva", "asigna", "paga", "devuelve", "acumula", "mide", "ordena", "filtra",
            "busca", "construye", "transforma", "convierte", "traduce", "atiende", "recibe", "entrega", "despacha",
            "liquida", "aplica", "descuenta", "suma", "resta", "compara", "junta", "reúne", "avisa", "exporta",
            "importa", "persiste", "sincroniza", "programa", "planifica", "autoriza", "aprueba", "rechaza", "cancela",
            "knows", "registers", "records", "computes", "calculates", "validates", "sends", "saves", "stores", "prints",
            "notifies", "charges", "bills", "creates", "updates", "deletes", "removes", "adds", "tracks", "manages",
            "handles", "processes", "emits", "publishes", "reads", "writes", "loads", "returns", "applies", "checks",
            "verifies", "builds", "converts", "exports", "imports", "approves", "rejects", "cancels", "schedules");
    private static final List<String> DEFAULT_GENERIC_WORDS = List.of(
            "hace", "hacer", "su", "sus", "trabajo", "tarea", "tareas", "cosa", "cosas", "logica", "lógica", "negocio",
            "maneja", "gestiona", "procesa", "administra", "funcionalidad", "funciones", "todo", "varias", "varios",
            "clase", "objeto", "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "a", "al", "en", "con",
            "por", "para", "que", "lo", "se", "es", "this", "class", "does", "its", "work", "stuff", "handles", "the",
            "an", "of", "logic", "business");
    private static final List<String> DEFAULT_SUFFIX_ONLY_WORDS = List.of(
            "Servicio", "Service", "Datos", "Data", "Info", "Informacion", "Utilidad", "Utilidades");
    private static final List<String> DEFAULT_KNOWN_WORDS = List.of("Útiles");
    private static final int DEFAULT_MAX_RESPONSIBILITY_WORDS = 25;
    private static final List<String> DEFAULT_RESERVED_PREFIXES = List.of("get", "set", "is", "obtener", "establecer");
    private static final List<String> DEFAULT_RESERVED_NAMES = List.of("equals", "hashCode", "toString");
    private static final List<String> DEFAULT_PRIMITIVE_TYPES = List.of(
            "java.lang.String", "java.lang.Object", "java.lang.CharSequence", "java.lang.Number", "java.lang.Comparable",
            "java.lang.Boolean", "java.lang.Character", "java.lang.Byte", "java.lang.Short", "java.lang.Integer",
            "java.lang.Long", "java.lang.Float", "java.lang.Double", "java.lang.StringBuilder", "java.lang.StringBuffer",
            "java.io.Serializable", "java.math.BigDecimal", "java.math.BigInteger", "java.util.UUID",
            "java.util.concurrent.atomic.*", "java.util.Properties", "java.util.Date", "java.util.Calendar",
            "java.util.BitSet", "java.util.Dictionary", "java.net.URI", "java.net.URL", "java.io.File", "java.nio.file.Path",
            "java.sql.*", "java.util.regex.*",
            "java.util.StringJoiner", "java.util.OptionalInt", "java.util.OptionalLong", "java.util.OptionalDouble",
            "java.util.function.IntSupplier", "java.util.function.LongSupplier", "java.util.function.DoubleSupplier",
            "java.util.function.BooleanSupplier", "java.util.Locale", "java.util.Currency", "java.lang.Enum",
            "java.lang.Class", "java.util.stream.IntStream", "java.util.stream.LongStream", "java.util.stream.DoubleStream",
            "java.util.TimeZone", "java.text.DecimalFormat", "java.text.NumberFormat", "java.lang.ThreadLocal",
            "java.util.concurrent.ExecutorService", "java.nio.CharBuffer", "java.nio.ByteBuffer", "java.lang.Void");
    private static final List<String> DEFAULT_FLUENT_TYPES = List.of(
            "java.lang.String", "java.lang.Boolean", "java.lang.Character", "java.lang.Integer", "java.lang.Long",
            "java.lang.Double", "java.math.BigDecimal", "java.math.BigInteger", "java.util.Optional",
            "java.util.OptionalInt", "java.util.OptionalLong", "java.util.OptionalDouble", "java.util.stream.*",
            "java.util.Collection", "java.util.Map", "java.util.Map.Entry", "java.util.Iterator", "java.util.Comparator",
            "java.time.*", "java.lang.StringBuilder", "java.lang.StringBuffer", "java.util.regex.*");
    private static final List<String> DEFAULT_STATIC_WHITELIST = List.of(
            "java.lang.Math", "java.lang.StrictMath", "java.lang.Boolean", "java.lang.Character", "java.lang.Integer",
            "java.lang.Long", "java.lang.Double", "java.lang.String", "java.math.BigDecimal", "java.math.BigInteger",
            "java.util.List", "java.util.Set", "java.util.Map", "java.util.Map.Entry", "java.util.Optional",
            "java.util.Objects", "java.util.Comparator", "java.util.Collections", "java.util.Arrays", "java.util.stream.*",
            "java.time.*", "java.util.regex.*", "java.util.EnumSet");

    private static final List<String> DEFAULT_IDENTITY_LEXICON = List.of(
            "Id", "Identificador", "Identidad", "Codigo", "Clave", "Key", "Ref", "Referencia", "Token", "Handle", "Uuid",
            "Guid", "Identifier", "Code", "Reference");
    private static final List<String> DEFAULT_IDENTITY_COMPOUND_LEXICON = List.of("Numero", "Nro", "Number");
    private static final List<String> DEFAULT_IDENTIFIER_NAMES = List.of(
            "isbn", "issn", "ean", "upc", "sku", "dni", "cuit", "cuil", "cbu", "iban", "pasaporte", "passport");

    private static final double ONE_THIRD = 1.0 / 3;

    private final JsonNode rules;

    private RuleSettings(JsonNode rules) {
        if (!rules.isMissingNode() && !rules.isObject()) {
            throw new IllegalArgumentException("config.json: rules debe ser un objeto: " + rules);
        }
        this.rules = rules;
        validate();
    }

    /** El perfil por defecto, embebido en el servidor. */
    public static RuleSettings defaults() {
        return new RuleSettings(MissingNode.getInstance());
    }

    /** La sección {@code rules} de la config (puede faltar). */
    public static RuleSettings from(JsonNode rules) {
        return new RuleSettings(rules);
    }

    /** Sufijos prohibidos en nombres de tipos, como palabras en camelCase ({@code CarritoService}). */
    public List<String> forbiddenNameSuffixes() {
        return words("naming", "forbiddenSuffixes", DEFAULT_FORBIDDEN_SUFFIXES);
    }

    /** Prefijos prohibidos en nombres de tipos, como palabras en camelCase ({@code ServicioDeCobro}). */
    public List<String> forbiddenNamePrefixes() {
        return words("naming", "forbiddenPrefixes", DEFAULT_FORBIDDEN_PREFIXES);
    }

    /** Conectores que delatan una responsabilidad doble ("y además", "también"). */
    public List<String> responsibilityConnectors() {
        return words("naming", "responsibilityConnectors", DEFAULT_CONNECTORS);
    }

    /**
     * Palabras vacías o genéricas: una responsabilidad hecha solo de ellas ("Hace su trabajo.") no dice
     * nada del dominio.
     */
    public List<String> genericResponsibilityWords() {
        return words("naming", "genericWords", DEFAULT_GENERIC_WORDS);
    }

    /**
     * Verbos de responsabilidad conjugados: un conector de una palabra ("y", "e", "and") solo delata una
     * responsabilidad doble si lo sigue uno de ellos ("Calcula el total y envía la factura.").
     */
    public List<String> responsibilityVerbs() {
        return words("naming", "responsibilityVerbs", DEFAULT_RESPONSIBILITY_VERBS);
    }

    /**
     * Palabras del léxico que también son sustantivos comunes del dominio ({@code Servicio}, {@code Datos}):
     * solo cuentan como sufijo ({@code CarritoServicio}); solas, como prefijo o internas se aceptan.
     */
    public List<String> suffixOnlyWords() {
        return words("naming", "suffixOnlyWords", DEFAULT_SUFFIX_ONLY_WORDS);
    }

    /**
     * Palabras conocidas que parecen el plural de una del léxico y no lo son ({@code Útiles} no es el plural
     * de {@code Util}): no se les quita el plural.
     */
    public List<String> knownWords() {
        return words("naming", "knownWords", DEFAULT_KNOWN_WORDS);
    }

    /** Nombres de tipo aprobados por un humano como excepción al léxico ({@code AccountManager}); vacía por defecto. */
    public List<String> approvedNames() {
        return words("naming", "approvedNames", List.of());
    }

    /**
     * Grupos de clones aprobados por un humano ({@code PARAMETERIZABLE_CLONES}, D-163): cada uno es una lista de nombres
     * simples separados por coma ({@code "RecargoFinDeSemana,BonificacionJubilado"}); un grupo encontrado cuyas clases
     * están todas en un aprobado no se informa. Vacía por defecto.
     */
    public List<String> parameterizableClonesApprovedGroups() {
        return words("parameterizableClones", "approvedGroups", List.of());
    }

    /** Largo máximo de la responsabilidad, en palabras. */
    public int maxResponsibilityWords() {
        return positive("naming", "maxResponsibilityWords", DEFAULT_MAX_RESPONSIBILITY_WORDS);
    }

    /** Prefijos de selector reservados ({@code get}, {@code set}, {@code is}...), como palabra en camelCase. */
    public List<String> reservedSelectorPrefixes() {
        return words("reservedSelectors", "prefixes", DEFAULT_RESERVED_PREFIXES);
    }

    /** Selectores reservados completos ({@code equals}, {@code hashCode}, {@code toString}). */
    public List<String> reservedSelectorNames() {
        return words("reservedSelectors", "names", DEFAULT_RESERVED_NAMES);
    }

    /** Tipos que no pueden ser colaboradores de un concepto (además de los primitivos), calificados. */
    public List<String> primitiveTypes() {
        return words("primitiveCollaborators", "types", DEFAULT_PRIMITIVE_TYPES);
    }

    /** Tipos del JDK a los que se les puede enviar mensajes en cadena (Ley de Deméter): ellos o un ancestro. */
    public List<String> fluentTypes() {
        return words("lawOfDemeter", "fluentTypes", DEFAULT_FLUENT_TYPES);
    }

    /** Tipos fuera del dominio cuyos métodos estáticos se pueden llamar en un cuerpo. */
    public List<String> staticCallWhitelist() {
        return words("bodySubset", "staticCallWhitelist", DEFAULT_STATIC_WHITELIST);
    }

    // --- umbrales de Lanza y Marinescu (Fase 4, P-10, D-061): FEW = 2..5, ONE THIRD, HIGH = 31, VERY HIGH = 47 ---

    /** {@code FEATURE_ENVY}: un método envidia si usa más de estos datos ajenos (ATFD > FEW). */
    public int featureEnvyFewForeignData() {
        return positive("featureEnvy", "fewForeignData", 2);
    }

    /** {@code FEATURE_ENVY}: ... y sus datos propios son menos que esta proporción (LAA < ONE THIRD). */
    public double featureEnvyLocalityBelow() {
        return ratio("featureEnvy", "localityBelow", ONE_THIRD);
    }

    /** {@code FEATURE_ENVY}: ... y los datos ajenos vienen de a lo sumo estas clases (FDP <= FEW). */
    public int featureEnvyFewProviders() {
        return positive("featureEnvy", "fewProviders", 2);
    }

    /** {@code GOD_CLASS}: usa más de estos datos ajenos (ATFD > FEW). */
    public int godClassFewForeignData() {
        return positive("godClass", "fewForeignData", 5);
    }

    /** {@code GOD_CLASS}: su complejidad llega a este valor (WMC >= VERY HIGH). */
    public int godClassVeryHighComplexity() {
        return positive("godClass", "veryHighComplexity", 47);
    }

    /** {@code GOD_CLASS}: su cohesión está por debajo de esta proporción (TCC < ONE THIRD). */
    public double godClassCohesionBelow() {
        return ratio("godClass", "cohesionBelow", ONE_THIRD);
    }

    /** {@code GOD_CLASS} sin datos ajenos (D-073): tiene al menos estos mensajes públicos. */
    public int godClassManyPublicMessages() {
        return positive("godClass", "manyPublicMessages", 10);
    }

    /** {@code DATA_CLASS}: la proporción de su interfaz que es comportamiento está por debajo de esto (WOC < ONE THIRD). */
    public double dataClassWeightBelow() {
        return ratio("dataClass", "weightBelow", ONE_THIRD);
    }

    /** {@code DATA_CLASS}: expone más de estos datos (NOPA + NOAM > FEW) con complejidad baja. */
    public int dataClassFewPublicData() {
        return positive("dataClass", "fewPublicData", 2);
    }

    /** {@code DATA_CLASS}: o más de estos (NOPA + NOAM > MANY) con complejidad no muy alta. */
    public int dataClassManyPublicData() {
        return positive("dataClass", "manyPublicData", 5);
    }

    /** {@code DATA_CLASS}: complejidad baja es menos que esto (WMC < HIGH). */
    public int dataClassHighComplexity() {
        return positive("dataClass", "highComplexity", 31);
    }

    /** {@code DATA_CLASS}: complejidad no muy alta es menos que esto (WMC < VERY HIGH). */
    public int dataClassVeryHighComplexity() {
        return positive("dataClass", "veryHighComplexity", 47);
    }

    /**
     * {@code ANTI_FRAGMENTATION}: cuántos métodos privados triviales (una sentencia, llamados desde un solo lugar)
     * tolera una clase antes de considerarlos complejidad repartida.
     */
    public int antiFragmentationMaxTrivialPrivateMethods() {
        return positive("antiFragmentation", "maxTrivialPrivateMethods", 2);
    }

    // --- identidad (Fase 7, plan §8.6): léxico, pesos y umbrales del puntaje de DISGUISED_IDENTITY ---

    /**
     * Palabras que delatan un identificador en el nombre de un tipo o de un campo (§8.6 B1), como palabra en camelCase
     * ({@code ClienteId}, {@code codigoDeLibro}). Los renombres que no las usan ({@code Legajo}, {@code Credencial},
     * {@code Ticket}) se detectan por el uso, no por el nombre.
     */
    public List<String> identityLexicon() {
        return words("identity", "lexicon", DEFAULT_IDENTITY_LEXICON);
    }

    /** Palabras que delatan un identificador solo seguidas de "De"/"Del"/"Of" y un nombre ({@code NumeroDePedido}). */
    public List<String> identityCompoundLexicon() {
        return words("identity", "compoundLexicon", DEFAULT_IDENTITY_COMPOUND_LEXICON);
    }

    /**
     * Nombres de identificadores específicos de una cosa ({@code isbn}, {@code dni}): un campo crudo con ese nombre en
     * otro tipo que tiene el mismo campo es la referencia por valor a ese tipo (§8.6 C3, E-090).
     */
    public List<String> identifierNames() {
        return words("identity", "identifierNames", DEFAULT_IDENTIFIER_NAMES);
    }

    /** Peso de la forma de ficha opaca (§8.6 A). */
    public int identityWeightOpaqueToken() {
        return positive("identity", "weights", "opaqueToken", 2);
    }

    /** Peso de una palabra del léxico en el nombre (§8.6 B1). */
    public int identityWeightNameAffix() {
        return positive("identity", "weights", "nameAffix", 1);
    }

    /** Peso de la correlación del nombre con otro tipo del dominio ({@code ClienteId} con {@code Cliente}, §8.6 B2). */
    public int identityWeightNameCorrelation() {
        return positive("identity", "weights", "nameCorrelation", 2);
    }

    /** Peso de la referencia por valor: otro concepto guarda el valor en lugar del objeto (§8.6 C3). */
    public int identityWeightReferenceByValue() {
        return positive("identity", "weights", "referenceByValue", 2);
    }

    /** Peso de la acuñación: el valor nace de una sucesión o un contador (§8.6 C4; D-123: pesa menos que las demás). */
    public int identityWeightMinting() {
        return positive("identity", "weights", "minting", 1);
    }

    /** Desde este puntaje, {@code DISGUISED_IDENTITY} emite una señal de revisión humana. */
    public int identityReviewAt() {
        return positive("identity", "reviewAt", 3);
    }

    /** Desde este puntaje, {@code DISGUISED_IDENTITY} rechaza. */
    public int identityRejectAt() {
        return positive("identity", "rejectAt", 4);
    }

    private void validate() {
        forbiddenNameSuffixes();
        forbiddenNamePrefixes();
        responsibilityConnectors();
        genericResponsibilityWords();
        responsibilityVerbs();
        suffixOnlyWords();
        approvedNames();
        parameterizableClonesApprovedGroups();
        knownWords();
        maxResponsibilityWords();
        reservedSelectorPrefixes();
        reservedSelectorNames();
        primitiveTypes();
        fluentTypes();
        staticCallWhitelist();
        featureEnvyFewForeignData();
        featureEnvyLocalityBelow();
        featureEnvyFewProviders();
        godClassFewForeignData();
        godClassVeryHighComplexity();
        godClassCohesionBelow();
        godClassManyPublicMessages();
        dataClassWeightBelow();
        dataClassFewPublicData();
        dataClassManyPublicData();
        dataClassHighComplexity();
        dataClassVeryHighComplexity();
        antiFragmentationMaxTrivialPrivateMethods();
        identityLexicon();
        identityCompoundLexicon();
        identifierNames();
        identityWeightOpaqueToken();
        identityWeightNameAffix();
        identityWeightNameCorrelation();
        identityWeightReferenceByValue();
        identityWeightMinting();
        if (identityReviewAt() > identityRejectAt()) {
            throw new IllegalArgumentException("config.json: rules.identity.reviewAt (" + identityReviewAt()
                    + ") no puede ser mayor que rules.identity.rejectAt (" + identityRejectAt() + ")");
        }
    }

    private List<String> words(String section, String field, List<String> fallback) {
        JsonNode value = rules.path(section).path(field);
        if (value.isMissingNode()) {
            return fallback;
        }
        if (!value.isArray()) {
            throw new IllegalArgumentException("config.json: rules." + section + "." + field + " debe ser una lista de textos");
        }
        List<String> words = new ArrayList<>();
        for (JsonNode word : value) {
            if (!word.isString() || word.asString().isBlank()) {
                throw new IllegalArgumentException("config.json: rules." + section + "." + field
                        + " debe ser una lista de textos no vacíos: " + value);
            }
            words.add(word.asString());
        }
        return List.copyOf(words);
    }

    private int positive(String section, String field, int fallback) {
        JsonNode value = rules.path(section).path(field);
        if (value.isMissingNode()) {
            return fallback;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.asInt() < 1) {
            throw new IllegalArgumentException("config.json: rules." + section + "." + field + " debe ser un entero positivo: "
                    + value);
        }
        return value.asInt();
    }

    private int positive(String section, String group, String field, int fallback) {
        JsonNode value = rules.path(section).path(group).path(field);
        if (value.isMissingNode()) {
            return fallback;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.asInt() < 1) {
            throw new IllegalArgumentException("config.json: rules." + section + "." + group + "." + field
                    + " debe ser un entero positivo: " + value);
        }
        return value.asInt();
    }

    private double ratio(String section, String field, double fallback) {
        JsonNode value = rules.path(section).path(field);
        if (value.isMissingNode()) {
            return fallback;
        }
        if (!value.isNumber() || value.asDouble() <= 0 || value.asDouble() > 1) {
            throw new IllegalArgumentException("config.json: rules." + section + "." + field
                    + " debe ser una proporción mayor que 0 y hasta 1: " + value);
        }
        return value.asDouble();
    }
}
