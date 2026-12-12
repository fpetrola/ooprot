package com.github.fpetrola.ooprot.rules.naming;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * La responsabilidad que declara una clase en la descripción de su Javadoc, completa (la vista de
 * lectura muestra solo la primera oración, D-038). Una oración termina en un punto (o {@code ?}, {@code !})
 * seguido de un espacio o del final del texto ({@code 1.5} no corta). Las abreviaturas comunes
 * ({@code p. ej.}, {@code No.}, {@code Av.}, {@code etc.}, {@code Sr.}, {@code Dr.}) y las iniciales
 * ({@code J.}) no terminan una oración.
 */
final class DeclaredResponsibility {

    private static final Set<String> ABBREVIATIONS = Set.of("ej.", "no.", "nro.", "núm.", "num.", "av.", "avda.", "etc.",
            "sr.", "sra.", "srta.", "dr.", "dra.", "ing.", "lic.", "prof.", "ud.", "uds.", "vs.", "aprox.", "pág.", "pag.",
            "e.g.", "i.e.", "mr.", "mrs.", "ms.", "st.", "inc.", "ltd.", "cía.", "cia.", "s.a.", "dpto.", "tel.");
    private static final Set<String> CLITICS = Set.of("lo", "la", "los", "las", "le", "les", "se", "nos", "it", "them",
            "then", "luego", "después", "despues");
    /** Clíticos que también son artículos: antes de un homógrafo de verbo ("y la factura") abren una enumeración. */
    private static final Set<String> ARTICLES = Set.of("la", "las", "los");
    private static final Set<String> NOUN_COMPLEMENTS = Set.of("de", "del");
    private static final Pattern INITIALS = Pattern.compile("^(\\p{L}\\.)+$");

    private final String text;

    DeclaredResponsibility(TypeDeclaration<?> type) {
        this.text = type.getJavadoc().map(javadoc -> javadoc.getDescription().toText()).orElse("")
                .strip().replaceAll("\\s+", " ");
    }

    boolean isEmpty() {
        return text.isEmpty();
    }

    List<String> sentences() {
        List<String> sentences = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String token : text.split(" ")) {
            current.append(current.isEmpty() ? "" : " ").append(token);
            if (endsSentence(token)) {
                sentences.add(current.toString());
                current.setLength(0);
            }
        }
        if (!current.toString().isBlank()) {
            sentences.add(current.toString());
        }
        return sentences;
    }

    int words() {
        return text.isEmpty() ? 0 : text.split(" ").length;
    }

    /** Si todas sus palabras son vacías o genéricas: no dice nada del dominio ("Hace su trabajo."). */
    boolean isGeneric(List<String> genericWords) {
        Set<String> generic = new java.util.HashSet<>();
        genericWords.forEach(word -> generic.add(plain(word)));
        for (String word : text.split("[^\\p{L}\\p{N}]+")) {
            if (!word.isEmpty() && !generic.contains(plain(word))) {
                return false;
            }
        }
        return true;
    }

    /**
     * El primer conector del léxico que aparece suelto. Una frase ("y además") o un signo cuenta siempre;
     * una palabra sola ("y", "e", "and") solo si después viene un verbo de responsabilidad, quizá tras un
     * pronombre ("y lo envía"): "el nombre y el apellido" es una enumeración, no dos responsabilidades.
     */
    Optional<String> firstConnectorOf(List<String> connectors, List<String> verbs) {
        Set<String> verbSet = new java.util.HashSet<>();
        verbs.forEach(verb -> verbSet.add(plain(verb)));
        return connectors.stream().filter(connector -> connector.matches("\\p{L}+")
                ? joinsTwoVerbs(plain(connector), verbSet) : appears(connector)).findFirst();
    }

    private boolean joinsTwoVerbs(String connector, Set<String> verbs) {
        List<String> tokens = java.util.Arrays.stream(text.split("[^\\p{L}\\p{N}]+")).filter(token -> !token.isEmpty())
                .map(DeclaredResponsibility::plain).toList();
        for (int index = 0; index < tokens.size() - 1; index++) {
            if (tokens.get(index).equals(connector)) {
                int next = index + 1;
                boolean afterArticle = false;
                while (next < tokens.size() - 1 && CLITICS.contains(tokens.get(next))) {
                    afterArticle = ARTICLES.contains(tokens.get(next));
                    next++;
                }
                if (verbs.contains(tokens.get(next)) && !(afterArticle && readsAsNoun(tokens, next))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Tras un artículo, el homógrafo de un verbo es un sustantivo si cierra la oración o lo sigue "de"
     * ("y la factura.", "y la reserva de cada libro"); si no, es el verbo con un pronombre ("y la envía al cliente").
     */
    private static boolean readsAsNoun(List<String> tokens, int candidate) {
        return candidate == tokens.size() - 1 || NOUN_COMPLEMENTS.contains(tokens.get(candidate + 1));
    }

    private boolean appears(String connector) {
        return Pattern.compile(
                        (Character.isLetterOrDigit(connector.charAt(0)) ? "(?<![\\p{L}\\p{N}])" : "") + Pattern.quote(connector)
                        + (Character.isLetterOrDigit(connector.charAt(connector.length() - 1)) ? "(?![\\p{L}\\p{N}])" : ""),
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(text).find();
    }

    private static boolean endsSentence(String token) {
        if (token.endsWith(";")) {
            return true;
        }
        if (!token.endsWith(".") && !token.endsWith("?") && !token.endsWith("!")) {
            return false;
        }
        String lower = token.toLowerCase(Locale.ROOT).replaceAll("^[(\"'¿¡]+", "");
        return !ABBREVIATIONS.contains(lower) && !INITIALS.matcher(lower).matches();
    }

    private static String plain(String word) {
        return Normalizer.normalize(word, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return text;
    }
}
