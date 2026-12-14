package com.github.fpetrola.ooprot.protocol;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.workspace.Workspace;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;

/**
 * Arma el servidor MCP (API legacy del SDK 2.2.1, transporte stdio) con una herramienta por
 * cada operación del catálogo, y lo atiende hasta que se cierra la entrada.
 */
public final class McpServerBootstrap {

    private static final String SERVER_NAME = "oop-protocol";
    private static final String SERVER_VERSION = "0.5.0-fase5";
    /** La guía breve del protocolo para la LLM (Fase 5): qué puede hacer, en qué orden y cómo leer un rechazo. */
    private static final String INSTRUCTIONS = """
            Este servidor es el único canal de escritura sobre el paquete de dominio del proyecto. No ofrece \
            escritura libre: solo operaciones OOP. Los nombres de clase son simples (Carrito); el servidor pone el \
            paquete y los imports.

            Cómo trabajar:
            1. Mirar antes de escribir: describeModel (el modelo), readSource (el fuente de una clase), smells \
            (hallazgos y métricas).
            2. Modelar: defineValueObject para valores con operaciones reales; defineConcept para objetos con \
            responsabilidad, colaboradores y mensajes; addCollaborator para darle estado a un concepto existente; \
            defineMessage para agregar comportamiento; redefineMessage reemplaza el cuerpo de un método existente \
            (intent refactor o change con reason; las mismas reglas que una escritura nueva y, si la clase tiene \
            deuda, solo si la quita). No hay getters ni setters: pedirle al objeto que haga el trabajo. \
            Un objeto conoce a otro por referencia, no por un id, un texto o una posición: no buscar objetos por un \
            valor recibido. Un texto que reconoce algo del dominio (una ciudad, un código) es un value object con esa \
            regla, no un String comparado (PRIMITIVE_RECOGNITION).
            3. Polimorfismo: cuando el comportamiento cambia según el caso (medios de pago, estados de un envío), \
            defineRole con los mensajes que varían y un implementador por caso con addImplementor (un concepto, sin \
            colaboradores si no tiene datos). Para el patrón State, el dueño guarda el estado como colaborador interno \
            del tipo del rol (initial: new EstadoInicial()) y lo cambia con estado = estado.siguiente(). No preguntar \
            el tipo (instanceof, códigos, textos o enums comparados en cadena, banderas como esTarjeta()): mandar el \
            mensaje; TYPE_DISPATCH rechaza el despacho por tipo. generalizeCollaborator pasa un colaborador de \
            la clase concreta al rol; removeMethod quita un método que nadie envía y removeClass una clase o un rol \
            que nadie usa.
            4. Refactorings sobre código existente: replaceTypeCodeWithState reemplaza un código de tipo (un value \
            object con constantes que se comparan) por un rol de estado con un implementador por constante; \
            replaceConditionalWithPolymorphism pasa un instanceof, un switch por patrón o una bandera sobre un \
            colaborador cuyo tipo es un rol a un mensaje del rol con una versión por implementador; \
            replacePrimitiveWithObject reemplaza un campo de texto por un value object en todo el dominio. Los tres \
            se aplican en una sola llamada o dicen qué impide hacerlo sin cambiar el comportamiento.
            5. Cerrar: validateSession reevalúa lo tocado en la sesión y la cierra; un concepto sin mensajes públicos \
            no cierra (INCOMPLETE_CONCEPT), ni un rol con menos de 2 implementadores que no sea un puerto aprobado \
            (SINGLE_IMPLEMENTOR_ROLE). describeModel y cada applied traen session (open, pending: cuántas clases \
            tocadas faltan validar): el trabajo no está terminado mientras la sesión esté abierta. Los archivos del \
            dominio no se borran, mueven ni editan por fuera del protocolo: el servidor lo detecta (OUT_OF_CHANNEL) y \
            la sesión no cierra hasta que un humano lo reconcilie.
            6. Si el protocolo no alcanza (por ejemplo, un dato que tiene que salir por la frontera), escalate deja \
            una propuesta para revisión humana; no toca código.

            Respuestas: applied (se escribió; signals trae avisos de severidad human_review que no bloquean pero \
            una persona va a revisar), ok (consulta o sesión cerrada), rejected (no se escribió nada). Un rechazo \
            explica la regla (rule), la evidencia, el motivo (reason), qué hacer (required) y qué atajos no sirven \
            (not_valid): seguir required, no buscar otra forma del mismo atajo. moveMethod y extractClass responden \
            NOT_AVAILABLE_IN_PHASE: su evidencia dice cómo lograr el efecto con las operaciones disponibles.""";

    private final OperationCatalog catalog;
    private final Workspace workspace;
    private final McpJsonMapper jsonMapper;

    public McpServerBootstrap(OperationCatalog catalog, Workspace workspace) {
        this.catalog = catalog;
        this.workspace = workspace;
        this.jsonMapper = McpJsonDefaults.getMapper();
    }

    /**
     * Atiende el protocolo sobre los streams dados y vuelve cuando la entrada termina. Si la entrada
     * termina por un error de lectura, cierra el servidor y propaga una {@link java.io.UncheckedIOException}.
     */
    public void serve(InputStream input, OutputStream output) {
        JsonRpcInputFilter inputFilter = new JsonRpcInputFilter(input, jsonMapper);
        McpSyncServer server = McpServer.sync(new StdioServerTransportProvider(jsonMapper, inputFilter.filtered(), output))
                .serverInfo(SERVER_NAME, SERVER_VERSION)
                .capabilities(ServerCapabilities.builder().tools(false).build())
                .instructions(INSTRUCTIONS)
                .validateToolInputs(false)
                .tools(toolSpecifications())
                .build();
        try {
            inputFilter.forwardUntilEnd();
        } finally {
            server.closeGracefully();
        }
    }

    private List<SyncToolSpecification> toolSpecifications() {
        List<SyncToolSpecification> specifications = new ArrayList<>();
        catalog.forEach(operation -> specifications.add(new ToolAdapter(operation, workspace, jsonMapper).specification()));
        return specifications;
    }
}
