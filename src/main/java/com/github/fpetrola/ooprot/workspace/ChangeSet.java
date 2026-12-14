package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Archivos nuevos, modificados y borrados que propone una operación, relativos a la raíz del
 * workspace. Se aplica entero o no se aplica. Inmutable: cada cambio devuelve otro conjunto.
 */
public final class ChangeSet {

    private final Map<Path, FileChange> changes;
    private final List<Map<String, Object>> next;
    private final Set<String> toleratedDebt;
    private final Set<String> toleratedResult;

    private ChangeSet(Map<Path, FileChange> changes) {
        this(changes, List.of(), Set.of(), Set.of());
    }

    private ChangeSet(Map<Path, FileChange> changes, List<Map<String, Object>> next, Set<String> toleratedDebt,
            Set<String> toleratedResult) {
        this.changes = Collections.unmodifiableMap(changes);
        this.next = List.copyOf(next);
        this.toleratedDebt = Set.copyOf(toleratedDebt);
        this.toleratedResult = Set.copyOf(toleratedResult);
    }

    public static ChangeSet empty() {
        return new ChangeSet(new LinkedHashMap<>());
    }

    /**
     * El mismo conjunto con lo que queda a criterio del agente después de aplicarlo ({@code next} de la respuesta
     * {@code applied}, 9b.3): sugerencias, no cambios. Se agregan a las que ya tenía.
     */
    public ChangeSet withNext(List<Map<String, Object>> suggestions) {
        List<Map<String, Object>> all = new ArrayList<>(next);
        all.addAll(suggestions);
        return new ChangeSet(new LinkedHashMap<>(changes), all, toleratedDebt, toleratedResult);
    }

    /**
     * El mismo conjunto, que tolera en las clases que toca la deuda anterior de esos hallazgos ({@code REGLA/SUBCÓDIGO}):
     * no bloquea y viaja como señal. Solo para el refactoring que salda ese tipo de deuda de a un método por vez
     * ({@code replaceConditionalWithPolymorphism} y los {@code instanceof} de otros métodos de la misma clase, D-118).
     */
    public ChangeSet toleratingDebt(Set<String> findings) {
        Set<String> all = new LinkedHashSet<>(toleratedDebt);
        all.addAll(findings);
        return new ChangeSet(new LinkedHashMap<>(changes), next, all, toleratedResult);
    }

    /** Los hallazgos ({@code REGLA/SUBCÓDIGO}) cuya deuda anterior no bloquea en las clases que toca el conjunto. */
    public Set<String> toleratedDebt() {
        return toleratedDebt;
    }

    /**
     * El mismo conjunto, que tolera en las clases que toca esos hallazgos aunque los introduzca el cambio: no bloquean y
     * viajan como señal. Solo para un refactoring cuyo resultado es la entrada del siguiente: {@code replaceTypeCodeWithState}
     * deja en el rol de estado el predicado que el código de tipo ya tenía ({@code temprano()}), que cada caso contesta
     * con una constante, y la rama que lo usa es {@code TYPE_DISPATCH/FLAG_BRANCH} hasta que
     * {@code replaceConditionalWithPolymorphism} la traslade (D-140). Un hallazgo acotado a un rol se nombra
     * {@code REGLA/SUBCÓDIGO@role=Rol} (D-146). {@code validateSession} no tolera nada.
     */
    public ChangeSet toleratingInResult(Set<String> findings) {
        Set<String> all = new LinkedHashSet<>(toleratedResult);
        all.addAll(findings);
        return new ChangeSet(new LinkedHashMap<>(changes), next, toleratedDebt, all);
    }

    /** Los hallazgos que no bloquean en las clases que toca el conjunto, sean anteriores o nuevos. */
    public Set<String> toleratedResult() {
        return toleratedResult;
    }

    /** Lo que queda a criterio del agente después de aplicar el conjunto; vacío si no hay nada. */
    public List<Map<String, Object>> next() {
        return next;
    }

    public ChangeSet writing(Path file, String content) {
        return with(new FileChange.Write(file.normalize(), content));
    }

    public ChangeSet deleting(Path file) {
        return with(new FileChange.Delete(file.normalize()));
    }

    /**
     * Este conjunto seguido de otro propuesto sobre la foto que resulta de aplicar este: si los dos tocan el
     * mismo archivo, queda la versión del segundo. Los archivos quedan ordenados por ruta.
     */
    public ChangeSet followedBy(ChangeSet later) {
        Map<Path, FileChange> merged = new TreeMap<>(changes);
        merged.putAll(later.changes);
        List<Map<String, Object>> suggestions = new ArrayList<>(next);
        suggestions.addAll(later.next);
        Set<String> tolerated = new LinkedHashSet<>(toleratedDebt);
        tolerated.addAll(later.toleratedDebt);
        Set<String> result = new LinkedHashSet<>(toleratedResult);
        result.addAll(later.toleratedResult);
        return new ChangeSet(new LinkedHashMap<>(merged), suggestions, tolerated, result);
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }

    /** Los archivos que toca, relativos al workspace y con {@code /}, en el orden en que se agregaron. */
    public List<String> files() {
        return changes.values().stream().map(FileChange::describe).toList();
    }

    /** Si todos los archivos quedan dentro del directorio dado (relativo al workspace). */
    public boolean staysWithin(Path directory) {
        return changes.values().stream().allMatch(change -> change.staysWithin(directory));
    }

    void applyTo(Map<Path, String> sources) {
        changes.values().forEach(change -> change.applyTo(sources));
    }

    void forEachChange(Consumer<FileChange> action) {
        changes.values().forEach(action);
    }

    private ChangeSet with(FileChange change) {
        Map<Path, FileChange> extended = new LinkedHashMap<>(changes);
        extended.remove(change.file());
        extended.put(change.file(), change);
        return new ChangeSet(extended, next, toleratedDebt, toleratedResult);
    }

    @Override
    public String toString() {
        return "ChangeSet" + files();
    }
}
