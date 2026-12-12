package com.github.fpetrola.ooprot.fixture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Ejecuta operaciones de escritura (Fase 4) por el pipeline real, con las reglas del perfil de dominio por
 * defecto y javac en memoria, sobre un proyecto temporal; y lee lo que quedó en disco.
 */
public final class Escritor {

    private static final InMemoryCompiler COMPILADOR = new InMemoryCompiler();

    private final Path raiz;
    private final Workspace workspace;
    private final WritePipeline pipeline = new WritePipeline(COMPILADOR, Profile.DOMAIN.rulesWith(RuleSettings.defaults()));

    public Escritor(Path raiz, Workspace workspace) {
        this.raiz = raiz;
        this.workspace = workspace;
    }

    public Respuesta ejecutar(WriteOperation<?> operacion, Map<String, Object> argumentos) {
        return Respuesta.de(pipeline.run(operacion, workspace, new OperationRequest(argumentos)));
    }

    /** El texto de un archivo del paquete de dominio, o vacío si no existe. */
    public String fuente(String clase) {
        Path archivo = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve(clase + ".java");
        try {
            return Files.exists(archivo) ? Files.readString(archivo) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Una foto del árbol de fuentes, para verificar que un rechazo no escribe nada. */
    public ArbolDeArchivos fuentes() {
        return ArbolDeArchivos.de(raiz.resolve("src"));
    }
}
