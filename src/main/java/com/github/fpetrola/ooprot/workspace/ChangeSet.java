package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Archivos nuevos, modificados y borrados que propone una operación, relativos a la raíz del
 * workspace. Se aplica entero o no se aplica. Inmutable: cada cambio devuelve otro conjunto.
 */
public final class ChangeSet {

    private final Map<Path, FileChange> changes;
    private final List<Map<String, Object>> next;
    private final java.util.Set<String> toleratedDebt;

    private ChangeSet(Map<Path, FileChange> changes) {
        this(changes, List.of(), java.util.Set.of());
    }

    private ChangeSet(Map<Path, FileChange> changes, List<Map<String, Object>> next, java.util.Set<String> toleratedDebt) {
        this.changes = Collections.unmodifiableMap(changes);
        this.next = List.copyOf(next);
        this.toleratedDebt = java.util.Set.copyOf(toleratedDebt);
    }

    public static ChangeSet empty() {
        return new ChangeSet(new LinkedHashMap<>());
    }

    /**
     * El mismo conjunto con lo que queda a criterio del agente después de aplicarlo ({@code next} de la respuesta
     * {@code applied}, 9b.3): sugerencias, no cambios. Se agregan a las que ya tenía.
     */
    public ChangeSet withNext(List<Map<String, Object>> suggestions) {
        List<Map<String, Object>> all = new java.util.ArrayList<>(next);
        all.addAll(suggestions);
        return new ChangeSet(new LinkedHashMap<>(changes), all, toleratedDebt);
    }

    /**
     * El mismo conjunto, que tolera en las clases que toca la deuda anterior de esos hallazgos ({@code REGLA/SUBCÓDIGO}):
     * no bloquea y viaja como señal. Solo para el refactoring que salda ese tipo de deuda de a un método por vez
     * ({@code replaceConditionalWithPolymorphism} y los {@code instanceof} de otros métodos de la misma clase, D-118).
     */
    public ChangeSet toleratingDebt(java.util.Set<String> findings) {
        java.util.Set<String> all = new java.util.LinkedHashSet<>(toleratedDebt);
        all.addAll(findings);
        return new ChangeSet(new LinkedHashMap<>(changes), next, all);
    }

    /** Los hallazgos ({@code REGLA/SUBCÓDIGO}) cuya deuda anterior no bloquea en las clases que toca el conjunto. */
    public java.util.Set<String> toleratedDebt() {
        return toleratedDebt;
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
        Map<Path, FileChange> merged = new java.util.TreeMap<>(changes);
        merged.putAll(later.changes);
        List<Map<String, Object>> suggestions = new java.util.ArrayList<>(next);
        suggestions.addAll(later.next);
        java.util.Set<String> tolerated = new java.util.LinkedHashSet<>(toleratedDebt);
        tolerated.addAll(later.toleratedDebt);
        return new ChangeSet(new LinkedHashMap<>(merged), suggestions, tolerated);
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
        return new ChangeSet(extended, next, toleratedDebt);
    }

    @Override
    public String toString() {
        return "ChangeSet" + files();
    }
}
