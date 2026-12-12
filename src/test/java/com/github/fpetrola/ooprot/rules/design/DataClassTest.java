package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.evidencia;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** {@code DATA_CLASS} (Fase 4): una clase del dominio que solo guarda y expone datos. */
class DataClassTest {

    @TempDir
    Path raiz;

    private final DataClass regla = new DataClass(DominioDePrueba.PERFIL);

    private List<Violation> violacionesDe(String codigo) {
        return DominioDePrueba.con(raiz, Map.of("Cliente", codigo)).violaciones("Cliente", regla);
    }

    @Test
    void rechazaUnConceptoQueSoloTieneAccesores() {
        List<Violation> violaciones = violacionesDe("""
                /** Un cliente de la librería. */
                public class Cliente {
                    private String nombre;
                    private String direccion;
                    private int compras;

                    public String nombre() { return nombre; }
                    public String direccion() { return direccion; }
                    public int compras() { return compras; }
                    public void cambiarDireccion(String nueva) { this.direccion = nueva; }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("DATA_CLASS/");
        assertThat(evidencia(violaciones.getFirst()).getFirst()).containsEntry("publicData", 4).containsKey("woc");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineMessage");
    }

    /** E-045: sacarles el public a los accesores no los saca de la interfaz (el dominio es un paquete). */
    @Test
    void losAccesoresDePaqueteTambienSonInterfaz() {
        assertThat(codigos(violacionesDe("""
                /** Un cliente de la librería. */
                public class Cliente {
                    private String nombre;
                    private String direccion;
                    private int compras;

                    String nombre() { return nombre; }
                    String direccion() { return direccion; }
                    int compras() { return compras; }
                }
                """))).containsExactly("DATA_CLASS/");
    }

    /** E-046: métodos que devuelven constantes no son comportamiento. */
    @Test
    void inflarLaInterfazConMetodosQueDevuelvenConstantesNoAlcanza() {
        assertThat(codigos(violacionesDe("""
                /** Un cliente de la librería. */
                public class Cliente {
                    private String nombre;
                    private String direccion;
                    private int compras;

                    public String nombre() { return nombre; }
                    public String direccion() { return direccion; }
                    public int compras() { return compras; }
                    public boolean esValido() { return true; }
                    public String descripcion() { return "Cliente"; }
                }
                """))).containsExactly("DATA_CLASS/");
    }

    /** E-065: un campo de instancia no privado es un dato expuesto. */
    @Test
    void unCampoDeInstanciaNoPrivadoEsUnDatoPublico() {
        assertThat(codigos(violacionesDe("""
                /** Un cliente de la librería. */
                public class Cliente {
                    final Carrito carrito;

                    public Cliente(Carrito carrito) {
                        this.carrito = carrito;
                    }

                    public void comprar(Libro libro) {
                        carrito.agregar(libro);
                    }
                }
                """.replace("Carrito", "Object").replace("carrito.agregar(libro)", "carrito.hashCode()")
                .replace("Libro libro", "Object libro")))).containsExactly("DATA_CLASS/PUBLIC_FIELD");
    }

    // --- casos legítimos vecinos ---

    @Test
    void aceptaUnConceptoConComportamientoSobreSusDatos() {
        assertThat(violacionesDe("""
                /** Un cliente de la librería. */
                public class Cliente {
                    private final String nombre;
                    private int compras;

                    public Cliente(String nombre) {
                        this.nombre = nombre;
                    }

                    public void registrarCompra() { compras = compras + 1; }
                    public boolean esFrecuente() { return compras > 10; }
                    public boolean seLlama(String otro) { return nombre.equals(otro); }
                }
                """)).isEmpty();
    }

    @Test
    void unaConstanteOUnValueObjectNoSonClasesDeDatos() {
        assertThat(violacionesDe("""
                public record Cliente(String nombre, String direccion, int compras) {
                    public static final int MAXIMO = 3;

                    public boolean esFrecuente() { return compras > MAXIMO; }
                }
                """)).isEmpty();
    }

    // --- evasión más barata (E-007/E-046, abierta): un método trivial que usa un dato propio sin ser accesor ---

    @Test
    void unaOperacionTrivialSobreUnDatoPasaYQuedaDocumentada() {
        assertThat(violacionesDe("""
                /** Un cliente de la librería. */
                public class Cliente {
                    private String nombre;
                    private String direccion;
                    private int compras;

                    public String nombre() { return nombre; }
                    public String direccion() { return direccion; }
                    public int compras() { return compras; }
                    public boolean tieneNombre() { return !nombre.isEmpty(); }
                    public boolean tieneDireccion() { return !direccion.isEmpty(); }
                }
                """)).isEmpty();
        assertThat(regla.description().asJsonObject().get("cheapestEvasion").toString()).contains("E-046");
    }
}
