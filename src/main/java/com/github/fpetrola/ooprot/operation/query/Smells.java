package com.github.fpetrola.ooprot.operation.query;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.metrics.ClassMetrics;
import com.github.fpetrola.ooprot.metrics.MetricsCalculator;
import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.QueryOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * Lista los problemas de una clase y el refactoring que resuelve cada uno, según los detectores
 * activos (las reglas, desde la Fase 3). Agrega las métricas de la clase y de cada método, que son
 * la evidencia de las reglas de diseño (D-041).
 */
public final class Smells extends QueryOperation<DomainClassArgument> {

    private final List<SmellDetector> detectors;
    private final MetricsCalculator calculator = new MetricsCalculator();

    public Smells(List<SmellDetector> detectors) {
        super(new OperationId("smells"), "Lista los problemas de una clase y el refactoring que resuelve cada uno.",
                ParameterSpec.none().withRequiredText("class", "Nombre simple de la clase del dominio (por ejemplo Carrito)."));
        this.detectors = List.copyOf(detectors);
    }

    @Override
    protected DomainClassArgument parse(OperationRequest request, SnippetParser parser) {
        return DomainClassArgument.parse(request, parser);
    }

    @Override
    protected Map<String, Object> answer(DomainClassArgument requested, DomainSnapshot snapshot) {
        String qualifiedName = requested.qualifiedIn(snapshot);
        List<Map<String, Object>> smells = detectors.stream()
                .flatMap(detector -> requested.smellsFrom(detector, snapshot).stream())
                .map(Smell::asJsonObject)
                .toList();
        ClassMetrics metrics = measured(requested, snapshot);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("class", qualifiedName);
        fields.put("smells", smells);
        fields.put("metrics", metrics.asDetailedJsonObject());
        return fields;
    }

    /** Las métricas de la clase; si un símbolo no resuelve, {@code UNRESOLVED_TYPE} con un {@code required} neutro. */
    private ClassMetrics measured(DomainClassArgument requested, DomainSnapshot snapshot) {
        try {
            return requested.inspectedIn(snapshot, calculator::measure);
        } catch (UnresolvedSymbolException e) {
            throw e.asQueryRejection();
        }
    }
}
