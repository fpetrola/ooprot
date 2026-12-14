package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;
import java.util.Optional;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code replacePrimitiveWithObject} (mcp2.md, D-153): el campo de texto de una clase (concepto o value object) pasa a un
 * value object existente (cuyo único campo es el texto) o nuevo, en todo el dominio y en una sola escritura. Reescribe el
 * constructor y cada construcción ({@code new Parada("Rosario", 300)} pasa a {@code new Parada(new Ciudad("Rosario"),
 * 300)}), traslada cada comparación del campo al mensaje del value object que dice {@code operatorMapping}, cambia los
 * parámetros de texto comparados ({@code estaEn(String)} pasa a {@code estaEn(Ciudad)}) y propaga el tipo a los
 * parámetros de los emisores que solo pasan el texto; donde el texto se usa para otra cosa, lo envuelve. Lo que no puede
 * trasladar es {@code PRECONDITION_FAILED} con todos los impedimentos juntos, y los usos de fuera del dominio son
 * {@code EXTERNAL_USE} con cada {@code archivo:línea}. El resultado pasa por todas las reglas y por javac.
 */
public final class ReplacePrimitiveWithObject implements WriteOperation<PrimitiveReplacementRequest> {

    private static final OperationId NAME = new OperationId("replacePrimitiveWithObject");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase que tiene el campo (nombre simple).")
            .withRequiredText("field", "Campo de texto a reemplazar.")
            .withRequiredText("valueObjectName", "Value object que lo reemplaza: uno existente cuyo único campo es el"
                    + " texto, o un nombre nuevo para crearlo.")
            .withOptionalTextMap("operatorMapping", "Cada comparación del campo al mensaje del value object que la hace,"
                    + " por ejemplo {\"equalsIgnoreCase\": \"esLaMisma\"}. Claves: equals, equalsIgnoreCase, compareTo,"
                    + " compareToIgnoreCase, contentEquals, ==, !=.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Reemplaza un campo de texto por un value object en todo el dominio: constructor,"
                + " construcciones, comparaciones, parámetros comparados y sus emisores, en una sola escritura.",
                PARAMETERS);
    }

    @Override
    public PrimitiveReplacementRequest parse(OperationRequest request, SnippetParser parser) {
        return PrimitiveReplacementRequest.from(request, parser);
    }

    @Override
    public List<Precondition<PrimitiveReplacementRequest>> preconditions() {
        return List.of((replacement, snapshot) -> {
            replacement.analyze(snapshot);
            return Optional.empty();
        });
    }

    @Override
    public ChangeSet transform(PrimitiveReplacementRequest replacement, DomainSnapshot snapshot) {
        return replacement.analyze(snapshot).changes(snapshot);
    }
}
