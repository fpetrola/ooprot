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

    private void validate() {
        forbiddenNameSuffixes();
        forbiddenNamePrefixes();
        responsibilityConnectors();
        genericResponsibilityWords();
        responsibilityVerbs();
        suffixOnlyWords();
        approvedNames();
        knownWords();
        maxResponsibilityWords();
        reservedSelectorPrefixes();
        reservedSelectorNames();
        primitiveTypes();
        fluentTypes();
        staticCallWhitelist();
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
}
