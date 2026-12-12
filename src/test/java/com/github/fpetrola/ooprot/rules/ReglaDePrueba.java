package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.outcome.RuleId;

/** Regla de clase de prueba: registra qué clases evaluó y responde lo que diga {@code respuesta}. */
public final class ReglaDePrueba implements ClassRule {

    private final RuleDescription descripcion;
    private final Function<InspectedType, List<Violation>> respuesta;
    private final List<String> evaluadas = new ArrayList<>();

    public ReglaDePrueba(String id, Severity severidad, Function<InspectedType, List<Violation>> respuesta) {
        this.descripcion = new RuleDescription(new RuleId(id), "Regla de prueba.", Scope.CLASS, severidad,
                RuleKind.DETERMINISTIC, "Ninguna: es de prueba.");
        this.respuesta = respuesta;
    }

    /** Una regla que encuentra una violación en cada clase que evalúa. */
    public static ReglaDePrueba queSiempreViola(String id, Severity severidad) {
        ReglaDePrueba[] regla = new ReglaDePrueba[1];
        regla[0] = new ReglaDePrueba(id, severidad, tipo -> List.of(tipo.violation(regla[0].descripcion, "viola " + id)));
        return regla[0];
    }

    @Override
    public RuleDescription description() {
        return descripcion;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        evaluadas.add(type.toString());
        return respuesta.apply(type);
    }

    public List<String> evaluadas() {
        return evaluadas;
    }
}
