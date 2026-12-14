package com.github.fpetrola.ooprot.operation.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code replacePrimitiveWithObject} (D-153): el campo de texto de una clase pasa a un value object, con su construcción,
 * sus comparaciones, los parámetros que las alimentan y sus emisores, en una sola escritura. Lo que no se puede trasladar
 * es {@code PRECONDITION_FAILED} y no escribe nada. La equivalencia la fijan los casos {@code rpo_*} de
 * {@code CasosDiferencialesTest}.
 */
class ReplacePrimitiveWithObjectTest {

    private static final Map<String, Object> CIUDAD = Map.of("class", "Parada", "field", "ciudad", "valueObjectName",
            "Ciudad", "operatorMapping", Map.of("equalsIgnoreCase", "esLaMisma"));

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    private void dominio(String nombre) {
        new Dominios(raiz).con(nombre);
        abrir();
    }

    private void abrir() {
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    private Respuesta reemplazar(Map<String, Object> argumentos) {
        return escritor.ejecutar(new ReplacePrimitiveWithObject(), argumentos);
    }

    private Respuesta rechazoSinEscribir(Map<String, Object> argumentos) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = reemplazar(argumentos);
        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isFalse();
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }

    private String fuente(String clase) {
        return escritor.fuente(clase);
    }

    @Test
    void elTextoDeLaParadaPasaALaCiudadConSusComparacionesParametrosYEmisores() {
        dominio("transporte-con-texto");

        Respuesta respuesta = reemplazar(CIUDAD);

        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isTrue();
        assertThat(fuente("Parada")).contains("private final Ciudad ciudad;", "public Parada(Ciudad ciudad, int kilometro)",
                "public boolean estaEn(Ciudad nombre)", "return ciudad.esLaMisma(nombre);",
                "Objects.equals(this.ciudad, comparado.ciudad)")
                .as("la guarda que ya garantiza Ciudad sale de Parada").doesNotContain("isBlank");
        assertThat(fuente("Ciudad")).contains("return new Parada(this, kilometro);");
        assertThat(fuente("Recorrido")).contains("public boolean conecta(Ciudad origen, Ciudad destino)",
                "private int indiceDe(Ciudad ciudad)", "indiceDe(new Ciudad(\"Buenos Aires\"))",
                "public int kilometrosEntre(String origen, String destino)",
                "conecta(new Ciudad(origen), new Ciudad(destino))", "paradas.get(indiceDe(new Ciudad(origen)))");
        assertThat(fuente("Empresa")).contains("public List<Recorrido> buscar(Ciudad origen, Ciudad destino)");
        assertThat(respuesta.lista("next")).anySatisfy(paso -> assertThat(paso).containsEntry("operation", "validateSession"));
        assertThat(respuesta.lista("next")).anySatisfy(paso -> assertThat(paso).containsEntry("assumption",
                "WRAPPED_VALUES"));
        assertThat(respuesta.lista("next")).anySatisfy(paso -> assertThat(paso).containsEntry("assumption",
                "GUARD_MOVED"));
    }

    @Test
    void unaComparacionSinOperadorEnElMapeoNoSeTraslada() {
        dominio("transporte-con-texto");

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Parada", "field", "ciudad", "valueObjectName", "Ciudad"));

        assertThat(subcodigos(respuesta)).contains("UNMAPPED_COMPARISON");
        assertThat(respuesta.campos().toString()).contains("equalsIgnoreCase", "operatorMapping");
    }

    @Test
    void unSelectorDelMapeoQueElValueObjectNoTieneNoSirve() {
        dominio("transporte-con-texto");

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Parada", "field", "ciudad", "valueObjectName", "Ciudad",
                "operatorMapping", Map.of("equalsIgnoreCase", "coincideCon")));

        assertThat(subcodigos(respuesta)).contains("MAPPING_MISMATCH");
    }

    @Test
    void losUsosDeFueraDelDominioFallanCerradoConSuLugar() throws IOException {
        new Dominios(raiz).con("transporte-con-texto");
        Path prueba = raiz.resolve("src/test/java/com/empresa/proyecto/domain/ParadaTest.java");
        Files.createDirectories(prueba.getParent());
        Files.writeString(prueba, "package com.empresa.proyecto.domain;\n\nclass ParadaTest {\n    void reconoce() {\n"
                + "        Parada parada = new Parada(\"Rosario\", 300);\n        assert parada.estaEn(\"rosario\");\n"
                + "        assert new Empresa(java.util.List.of()).buscar(\"Rosario\", \"Cordoba\").isEmpty();\n    }\n}\n");
        abrir();

        Respuesta respuesta = rechazoSinEscribir(CIUDAD);

        assertThat(subcodigos(respuesta)).contains("EXTERNAL_USE");
        assertThat(respuesta.campos().toString()).contains("ParadaTest.java:5", "ParadaTest.java:6", "ParadaTest.java:7",
                "escalate");
    }

    @Test
    void unUsoDelCampoQueNoEsComparacionNiConstruccionNoSeTraslada() {
        dominio("transporte-con-texto");
        new Dominios(raiz).conFuente("Parada.java", fuenteDeParadaCon(
                "public int largoDelNombre() {\n        return ciudad.length() + kilometro;\n    }"));
        cerrar();
        abrir();

        Respuesta respuesta = rechazoSinEscribir(CIUDAD);

        assertThat(subcodigos(respuesta)).contains("UNTRANSLATABLE_USE");
        assertThat(respuesta.campos().toString()).contains("ciudad.length()");
    }

    @Test
    void elParametroComparadoQueTambienSeUsaParaOtraCosaNoSeTraslada() {
        dominio("transporte-con-texto");
        new Dominios(raiz).conFuente("Parada.java", fuenteDeParadaCon(
                "public boolean estaCerca(String nombre) {\n        return nombre.length() > 3 && ciudad.equalsIgnoreCase(nombre);\n    }"));
        cerrar();
        abrir();

        Respuesta respuesta = rechazoSinEscribir(CIUDAD);

        assertThat(subcodigos(respuesta)).contains("UNTRANSLATABLE_USE");
        assertThat(respuesta.campos().toString()).contains("nombre.length()");
    }

    @Test
    void cambiarElParametroNoPuedeChocarConUnMensajeQueYaExiste() {
        dominio("transporte-con-texto");
        new Dominios(raiz).conFuente("Parada.java", fuenteDeParadaCon(
                "public boolean estaEn(Ciudad otra) {\n        return otra.reconoce(ciudad);\n    }"));
        cerrar();
        abrir();

        Respuesta respuesta = rechazoSinEscribir(CIUDAD);

        assertThat(subcodigos(respuesta)).contains("MESSAGE_EXISTS");
    }

    @Test
    void elValueObjectTieneQueEnvolverUnSoloDatoDelMismoTipo() {
        dominio("transporte-con-texto");
        new Dominios(raiz).conFuente("Tramo.java", "package com.empresa.proyecto.domain;\n\nimport java.util.Objects;\n\n"
                + "public final class Tramo {\n    private final int desde;\n    private final int hasta;\n\n"
                + "    public Tramo(int desde, int hasta) {\n        this.desde = desde;\n        this.hasta = hasta;\n    }\n\n"
                + "    public int largo() {\n        return hasta - desde;\n    }\n\n"
                + "    @Override\n    public boolean equals(Object objeto) {\n        return objeto instanceof Tramo otro && desde == otro.desde && hasta == otro.hasta;\n    }\n\n"
                + "    @Override\n    public int hashCode() {\n        return Objects.hash(desde, hasta);\n    }\n}\n");
        cerrar();
        abrir();

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Parada", "field", "ciudad", "valueObjectName", "Tramo",
                "operatorMapping", Map.of("equalsIgnoreCase", "largo")));

        assertThat(subcodigos(respuesta)).contains("NOT_A_WRAPPER");
    }

    @Test
    void laClaseYElCampoTienenQueExistirYElCampoSerTexto() {
        dominio("transporte-con-texto");

        assertThat(subcodigos(rechazoSinEscribir(Map.of("class", "Andén", "field", "ciudad", "valueObjectName", "Ciudad"))))
                .contains("CLASS_NOT_FOUND");
        assertThat(subcodigos(rechazoSinEscribir(Map.of("class", "Parada", "field", "lugar", "valueObjectName", "Ciudad"))))
                .contains("FIELD_NOT_FOUND");
        assertThat(subcodigos(rechazoSinEscribir(Map.of("class", "Parada", "field", "kilometro", "valueObjectName",
                "Ciudad")))).contains("FIELD_NOT_TEXT");
    }

    @Test
    void losNombresYLosOperadoresSeValidanComoEntrada() {
        dominio("transporte-con-texto");

        assertThat(rechazoSinEscribir(Map.of("class", "Parada", "field", "ciudad actual", "valueObjectName", "Ciudad"))
                .campos()).containsEntry("rule", "INVALID_INPUT");
        Respuesta operador = rechazoSinEscribir(Map.of("class", "Parada", "field", "ciudad", "valueObjectName", "Ciudad",
                "operatorMapping", Map.of("+", "sumar")));
        assertThat(operador.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(subcodigos(operador)).contains("INVALID_OPERATOR");
    }

    @Test
    void conUnValueObjectNuevoLaComparacionSeMudaTalCualYLaGuardaVaASuConstructor() {
        dominio("transporte-con-texto");
        new Dominios(raiz).conFuente("Parada.java", fuenteDeParada(
                "public boolean estaEn(String nombre) {\n        return ciudad.trim().equalsIgnoreCase(nombre.trim());\n    }"));
        borrar("Ciudad");
        cerrar();
        abrir();

        Respuesta respuesta = reemplazar(Map.of("class", "Parada", "field", "ciudad", "valueObjectName", "Localidad",
                "operatorMapping", Map.of("equalsIgnoreCase", "esLaMisma")));

        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isTrue();
        assertThat(fuente("Localidad")).contains("private final String texto;", "public Localidad(String texto)",
                "Parada: no se cumple ciudad != null && !ciudad.isBlank()", "texto != null && !texto.isBlank()",
                "public boolean esLaMisma(Localidad otro)", "return texto.trim().equalsIgnoreCase(otro.texto.trim());",
                "public boolean equals(Object", "public int hashCode()");
        assertThat(fuente("Parada")).contains("return ciudad.esLaMisma(nombre);", "public boolean estaEn(Localidad nombre)");
    }

    @Test
    void conUnValueObjectNuevoQueSoloComparaLoRechazanLasReglasSinEscribir() {
        dominio("transporte-con-texto");
        borrar("Ciudad");
        cerrar();
        abrir();

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Parada", "field", "ciudad", "valueObjectName", "Localidad",
                "operatorMapping", Map.of("equalsIgnoreCase", "esLaMisma")));

        assertThat(respuesta.campos()).containsEntry("rule", "EMPTY_VALUE_OBJECT");
    }

    private void borrar(String clase) {
        try {
            Files.delete(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve(clase + ".java"));
            Path recorrido = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Recorrido.java");
            Files.writeString(recorrido, Files.readString(recorrido));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** La parada del dominio con un método más. */
    private static String fuenteDeParadaCon(String metodo) {
        return fuenteDeParada("public boolean estaEn(String nombre) {\n        return ciudad.equalsIgnoreCase(nombre);\n    }\n\n    "
                + metodo);
    }

    private static String fuenteDeParada(String metodos) {
        return "package com.empresa.proyecto.domain;\n\nimport java.util.Objects;\n\npublic final class Parada {\n\n"
                + "    private final String ciudad;\n\n    private final int kilometro;\n\n"
                + "    public Parada(String ciudad, int kilometro) {\n"
                + "        if (!(ciudad != null && !ciudad.isBlank())) {\n"
                + "            throw new IllegalArgumentException(\"Parada: no se cumple ciudad != null && !ciudad.isBlank()\");\n        }\n"
                + "        if (!(kilometro >= 0)) {\n            throw new IllegalArgumentException(\"Parada: no se cumple kilometro >= 0\");\n        }\n"
                + "        this.ciudad = ciudad;\n        this.kilometro = kilometro;\n    }\n\n"
                + "    public int kilometrosHasta(Parada destino) {\n        return destino.kilometro - kilometro;\n    }\n\n"
                + "    " + metodos + "\n\n"
                + "    @Override\n    public boolean equals(Object objeto) {\n"
                + "        return objeto instanceof Parada comparado && Objects.equals(this.ciudad, comparado.ciudad) && Objects.equals(this.kilometro, comparado.kilometro);\n    }\n\n"
                + "    @Override\n    public int hashCode() {\n        return Objects.hash(this.ciudad, this.kilometro);\n    }\n}\n";
    }
}
