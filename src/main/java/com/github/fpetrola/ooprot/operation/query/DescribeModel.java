package com.github.fpetrola.ooprot.operation.query;

import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.ConceptView;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.QueryOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * Lista los tipos del dominio con su responsabilidad (primera oración del Javadoc), supertipos,
 * colaboradores y mensajes públicos. Con {@code package}, solo los de ese paquete, que tiene que ser
 * el de dominio o uno de sus subpaquetes.
 */
public final class DescribeModel extends QueryOperation<Optional<PackageName>> {

    private static final String PACKAGE = "package";

    public DescribeModel() {
        super(new OperationId("describeModel"),
                "Lista los conceptos del dominio, sus responsabilidades, colaboradores, mensajes y roles.",
                ParameterSpec.none().withOptionalText(PACKAGE,
                        "Limita la lista a un paquete del dominio (nombre calificado, por ejemplo com.empresa.proyecto.domain)."));
    }

    /** El modelo dice cuántas clases tocadas faltan validar (E-088, D-086). */
    @Override
    protected boolean reportsSession() {
        return true;
    }

    @Override
    protected Optional<PackageName> parse(OperationRequest request, SnippetParser parser) {
        return request.text(PACKAGE).map(text -> parser.packageName(PACKAGE, text));
    }

    @Override
    protected Map<String, Object> answer(Optional<PackageName> filter, DomainSnapshot snapshot) {
        filter.filter(packageName -> !snapshot.governs(packageName)).ifPresent(outside -> {
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                            "El paquete '" + outside + "' no es el paquete de dominio ni uno de sus subpaquetes.")
                    .withEvidence(Map.of("argument", PACKAGE, "value", outside.toString()))
                    .requiring("Omitir 'package' o usar el paquete de dominio o uno de sus subpaquetes.")
                    .notValid("pedir paquetes fuera del dominio"));
        });
        return Map.of("classes", snapshot.concepts().stream()
                .filter(concept -> filter.map(concept::isIn).orElse(true))
                .map(ConceptView::asJsonObject)
                .toList());
    }
}
