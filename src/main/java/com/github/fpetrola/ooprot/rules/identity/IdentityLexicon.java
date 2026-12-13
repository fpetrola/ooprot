package com.github.fpetrola.ooprot.rules.identity;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.config.RuleSettings;

/**
 * El léxico de identidad de la config protegida (plan §8.6, familia B): qué palabras de un nombre en camelCase delatan
 * un identificador (B1: {@code ClienteId}, {@code codigo}, {@code Clave}; {@code Numero} solo como {@code NumeroDe...})
 * y si el resto del nombre es otro tipo del dominio (B2: {@code ClienteId} con {@code Cliente},
 * {@code CodigoDeLibro} con {@code Libro}). Compara palabras enteras, sin mayúsculas ni tildes: {@code Idioma} no
 * tiene la palabra {@code Id}. Es la evidencia más débil: los renombres que no usan el léxico ({@code Legajo},
 * {@code Ticket}) los ve el uso.
 */
final class IdentityLexicon {

    private static final Set<String> CONNECTORS = Set.of("de", "del", "of", "para", "for");

    private final List<String> words;
    private final List<String> compoundWords;
    private final List<String> identifierNames;

    IdentityLexicon(RuleSettings settings) {
        this.words = settings.identityLexicon().stream().map(IdentityLexicon::plain).toList();
        this.compoundWords = settings.identityCompoundLexicon().stream().map(IdentityLexicon::plain).toList();
        this.identifierNames = settings.identifierNames().stream().map(IdentityLexicon::plain).toList();
    }

    /** La palabra del léxico que aparece en el nombre (B1), o vacío. */
    Optional<String> affixIn(String name) {
        List<String> parts = wordsOf(name);
        for (int index = 0; index < parts.size(); index++) {
            String word = plain(parts.get(index));
            if (words.contains(word) || identifierNames.contains(word)) {
                return Optional.of(parts.get(index));
            }
            if (compoundWords.contains(word) && index + 2 < parts.size()
                    && CONNECTORS.contains(plain(parts.get(index + 1)))) {
                return Optional.of(parts.get(index));
            }
        }
        return Optional.empty();
    }

    /**
     * El tipo de los candidatos que el nombre identifica (B2): el nombre tiene una palabra del léxico y, sin ella ni los
     * conectores, es el nombre del tipo ({@code IdDeCliente} → {@code Cliente}).
     */
    Optional<String> correlatedWith(String name, Collection<String> candidates) {
        if (affixIn(name).isEmpty()) {
            return Optional.empty();
        }
        String rest = String.join("", withoutLexicon(wordsOf(name)));
        return candidates.stream().filter(candidate -> !rest.isEmpty() && plain(candidate).equals(rest)).findFirst();
    }

    /** Si el nombre de un campo nombra al tipo, con o sin palabra del léxico ({@code cliente}, {@code clienteId}). */
    boolean namesType(String name, String typeName) {
        String rest = String.join("", withoutLexicon(wordsOf(name)));
        return !rest.isEmpty() && rest.equals(plain(typeName));
    }

    /** Si el nombre es el de un identificador específico de una cosa ({@code isbn}, {@code dni}). */
    boolean isIdentifierName(String name) {
        return identifierNames.contains(plain(name));
    }

    private List<String> withoutLexicon(List<String> parts) {
        List<String> rest = new ArrayList<>();
        for (String part : parts) {
            String word = plain(part);
            if (!words.contains(word) && !compoundWords.contains(word) && !CONNECTORS.contains(word)) {
                rest.add(word);
            }
        }
        return rest;
    }

    /** Las palabras de un nombre en camelCase ({@code IdDeCliente} → Id, De, Cliente; {@code clienteID} → cliente, ID). */
    static List<String> wordsOf(String name) {
        return Arrays.stream(name.split("(?<=[\\p{Ll}0-9])(?=\\p{Lu})|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})|_"))
                .filter(part -> !part.isEmpty()).toList();
    }

    private static String plain(String word) {
        return Normalizer.normalize(word, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return words.toString();
    }
}
