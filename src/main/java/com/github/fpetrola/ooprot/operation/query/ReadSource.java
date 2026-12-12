package com.github.fpetrola.ooprot.operation.query;

import java.util.Map;

import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.QueryOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/** Devuelve el código de una clase del dominio tal como está en disco. */
public final class ReadSource extends QueryOperation<DomainClassArgument> {

    public ReadSource() {
        super(new OperationId("readSource"), "Devuelve el código de una clase del dominio.",
                ParameterSpec.none().withRequiredText("class", "Nombre simple de la clase del dominio (por ejemplo Carrito)."));
    }

    @Override
    protected DomainClassArgument parse(OperationRequest request, SnippetParser parser) {
        return DomainClassArgument.parse(request, parser);
    }

    @Override
    protected Map<String, Object> answer(DomainClassArgument requested, DomainSnapshot snapshot) {
        return requested.sourceIn(snapshot).asJsonObject();
    }
}
