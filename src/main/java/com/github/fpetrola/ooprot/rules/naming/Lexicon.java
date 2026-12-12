package com.github.fpetrola.ooprot.rules.naming;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Un léxico configurable de palabras (sustantivos de servicio, prefijos de selector), comparadas como
 * palabras de un identificador en camelCase ({@code CarritoDTO} es {@code Carrito} + {@code DTO};
 * {@code Metadata} es una sola palabra y no contiene {@code Data}). Antes de comparar, cada palabra se
 * normaliza (E-066): NFKC, sin tildes, en minúsculas y sin dígitos finales ({@code Service2}); y se
 * aceptan los plurales simples ({@code Services}, {@code Gestores}). Las palabras largas del léxico (seis
 * letras o más) también se reconocen pegadas al final del identificador ({@code Carritoservice},
 * {@code CARRITOSERVICE}); al principio no, para no confundir {@code Gestoria} con {@code Gestor}.
 */
final class Lexicon {

    private static final Pattern CAMEL_CASE_BOUNDARY =
            Pattern.compile("(?<=[\\p{Ll}\\p{N}])(?=\\p{Lu})|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})|_|\\$");
    private static final int GLUED_WORD_LENGTH = 6;

    private final List<String> words;
    private final List<String> knownWords;

    Lexicon(List<String> words) {
        this(words, List.of());
    }

    Lexicon(List<String> words, List<String> knownWords) {
        this.words = List.copyOf(words);
        this.knownWords = knownWords.stream().map(Lexicon::plain).toList();
    }

    /**
     * La palabra del léxico con que termina el identificador, como palabra camelCase. Pegada sin límite
     * solo cuenta en un identificador sin minúsculas ({@code CARRITOSERVICE}), que no tiene límites que
     * mirar: {@code Identity}, {@code Biodigestor} o {@code Selfservice} pasan.
     */
    Optional<String> suffixOf(String identifier) {
        return matching(wordsOf(identifier).getLast())
                .or(() -> identifier.chars().noneMatch(Character::isLowerCase)
                        ? words.stream().filter(word -> isLong(word) && glued(identifier).endsWith(plain(word))).findFirst()
                        : Optional.empty());
    }

    /** La palabra del léxico con que empieza el identificador. */
    Optional<String> prefixOf(String identifier) {
        return matching(wordsOf(identifier).getFirst());
    }

    /** La primera palabra interna del identificador (ni la primera ni la última) que está en el léxico. */
    Optional<String> innerWordOf(String identifier) {
        List<String> parts = wordsOf(identifier);
        return parts.size() < 3 ? Optional.empty()
                : parts.subList(1, parts.size() - 1).stream().map(this::matching).flatMap(Optional::stream).findFirst();
    }

    /** La palabra del léxico que es la primera palabra del identificador (sin pegados: para selectores). */
    Optional<String> firstWordOf(String identifier) {
        return matching(wordsOf(identifier).getFirst());
    }

    /** Si la palabra es del léxico (tal cual). */
    boolean contains(String word) {
        return words.contains(word);
    }

    /** Si el identificador es solo esa palabra (quizá en plural o con dígitos): {@code Servicio}, {@code Servicios}. */
    static boolean isOnly(String identifier, String word) {
        return glued(identifier).equals(plain(word)) || plain(identifier).replaceAll("\\p{N}+$", "").equals(plain(word));
    }

    /** Las palabras de un identificador en camelCase. */
    static List<String> wordsOf(String identifier) {
        return Arrays.stream(CAMEL_CASE_BOUNDARY.split(identifier)).filter(word -> !word.isEmpty()).toList();
    }

    /**
     * La palabra del léxico que es esta, normalizada; el plural simple ({@code Services}, {@code Gestores})
     * solo se quita si la palabra no es una conocida ({@code Útiles}).
     */
    private Optional<String> matching(String word) {
        String normalized = plain(word).replaceAll("\\p{N}+$", "");
        boolean known = knownWords.contains(normalized);
        return words.stream().filter(candidate -> !isShortAcronym(candidate) || word.equals(candidate)).filter(candidate -> {
            String plain = plain(candidate);
            return normalized.equals(plain)
                    || !known && (normalized.equals(plain + "s") || normalized.equals(plain + "es"));
        }).findFirst();
    }

    /** {@code BO}, {@code TO}: siglas de dos letras que solo valen escritas en mayúsculas ("To" es una palabra). */
    private static boolean isShortAcronym(String word) {
        return word.length() <= 2 && word.chars().allMatch(Character::isUpperCase);
    }

    private static boolean isLong(String word) {
        return word.length() >= GLUED_WORD_LENGTH;
    }

    /** El identificador entero normalizado, sin separadores ni dígitos finales ni plural simple. */
    private static String glued(String identifier) {
        String plain = plain(identifier).replaceAll("[_$]", "").replaceAll("\\p{N}+$", "");
        return plain.endsWith("s") ? plain.substring(0, plain.length() - 1) : plain;
    }

    private static String plain(String text) {
        return Normalizer.normalize(Normalizer.normalize(text, Normalizer.Form.NFKC), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return words.toString();
    }
}
