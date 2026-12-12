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

    private ChangeSet(Map<Path, FileChange> changes) {
        this.changes = Collections.unmodifiableMap(changes);
    }

    public static ChangeSet empty() {
        return new ChangeSet(new LinkedHashMap<>());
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
        return new ChangeSet(new LinkedHashMap<>(merged));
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
        return new ChangeSet(extended);
    }

    @Override
    public String toString() {
        return "ChangeSet" + files();
    }
}
