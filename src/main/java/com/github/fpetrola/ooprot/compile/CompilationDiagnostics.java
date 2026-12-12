package com.github.fpetrola.ooprot.compile;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.RejectedException;

/** Los errores que encontró javac al compilar una foto. Sin errores, la foto compila. */
public final class CompilationDiagnostics {

    private final List<Map<String, Object>> errors;

    CompilationDiagnostics(List<Map<String, Object>> errors) {
        this.errors = List.copyOf(errors);
    }

    static CompilationDiagnostics clean() {
        return new CompilationDiagnostics(List.of());
    }

    public boolean isClean() {
        return errors.isEmpty();
    }

    /** No hace nada si la foto compila; si no, rechaza con {@code COMPILE_FAILED} y un error por evidencia. */
    public void requireClean() {
        if (isClean()) {
            return;
        }
        Rejection rejection = Rejection.of(RuleId.COMPILE_FAILED,
                        "El resultado de la operación no compila (" + errors.size() + " error(es) de javac).")
                .requiring("Corregir los fragmentos enviados (cuerpo, tipos, nombres) para que el dominio compile.")
                .notValid("quitar el código que no compila con otra operación para forzar el paso",
                        "usar tipos fuera del dominio y del JDK");
        for (Map<String, Object> error : errors) {
            rejection = rejection.withEvidence(error);
        }
        throw new RejectedException(rejection);
    }

    @Override
    public String toString() {
        return isClean() ? "compila" : errors.toString();
    }
}
