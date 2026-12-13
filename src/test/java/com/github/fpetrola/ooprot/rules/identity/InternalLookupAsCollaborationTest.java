package com.github.fpetrola.ooprot.rules.identity;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * Test 2 de la Fase 7 (plan §8.6, C1, C2 y C5): buscar adentro del dominio el objeto al que se le va a hablar, por un
 * valor recibido, es usar un id. Se rechaza con cualquier nombre y cualquier forma del valor; se acepta la clave por
 * referencia, el filtro por comportamiento y la selección que no depende de un parámetro.
 */
class InternalLookupAsCollaborationTest {

    @TempDir
    Path raiz;

    private final InternalLookupAsCollaboration regla = new InternalLookupAsCollaboration();

    // --- C1: un mapa hacia un concepto, con una clave que no es un objeto del dominio por referencia ---

    @ParameterizedTest
    @ValueSource(strings = {
        "private final java.util.Map<ClienteId, Cliente> clientes = new java.util.HashMap<>();",
        "private final java.util.Map<String, Cliente> clientes = new java.util.HashMap<>();",
        "private final java.util.Map<Long, java.util.List<Cliente>> clientes = new java.util.HashMap<>();",
        "private final java.util.TreeMap<Nombre, Cliente> clientes = new java.util.TreeMap<>();",
        "private final java.util.Map<ClienteId, Medio> medios = new java.util.HashMap<>();",
        // E-144: el mapa anidado o hacia listas de listas
        "private final java.util.Map<ClienteId, java.util.Map<ClienteId, Cliente>> clientes = new java.util.HashMap<>();",
        "private final java.util.Map<ClienteId, java.util.List<java.util.List<Cliente>>> clientes = new java.util.HashMap<>();"
    })
    void unMapaHaciaUnConceptoComoColaboradorSeRechaza(String campo) {
        List<Violation> violaciones = violaciones("Clientela", conceptoCon("Clientela", campo, ""));

        assertThat(codigos(violaciones)).containsExactly("INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("Conservar la referencia", "addCollaborator",
                "cambiar el Map por una lista con búsqueda", "mover la búsqueda a otra clase", "adaptador");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public void registrar(java.util.Map<ClienteId, Cliente> otros) { otros.size(); }",
        "public java.util.Map<String, Cliente> indice() { return new java.util.HashMap<>(); }",
        "public void contar() { java.util.Map<ClienteId, Cliente> porId = new java.util.HashMap<>(); porId.size(); }"
    })
    void elMapaTambienSeRechazaEnParametrosRetornosYLocales(String mensaje) {
        assertThat(codigos(violaciones("Clientela", conceptoCon("Clientela", "", mensaje))))
                .containsExactly("INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY");
    }

    // --- C2: seleccionar uno por un valor recibido y hablarle o devolverlo ---

    @ParameterizedTest
    @ValueSource(strings = {
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> c.tiene(clienteId)).findFirst().orElseThrow().comprar(libro); }",
        "public Cliente buscar(ClienteId clienteId) { return clientes.stream().filter(c -> c.tiene(clienteId)).findFirst().orElseThrow(); }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> c.tiene(clienteId)).findAny().ifPresent(c -> c.comprar(libro)); }",
        "public Cliente buscar(ClienteId clienteId) { for (Cliente cliente : clientes) { if (cliente.tiene(clienteId)) { return cliente; } } throw new IllegalArgumentException(); }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente cliente : clientes) { if (cliente.tiene(clienteId)) { cliente.comprar(libro); } } }",
        "public Cliente buscar(Nombre nombre) { return clientes.stream().filter(c -> c.seLlama(nombre)).findFirst().orElseThrow(); }",
        "public void venderA(int codigo, Libro libro) { clientes.stream().filter(c -> c.hashCode() == codigo).findFirst().orElseThrow().comprar(libro); }",
        "public Cliente buscar(String texto) { return clientes.stream().filter(c -> c.toString().equals(texto)).findFirst().orElseThrow(); }",
        "public Cliente buscar(String usuario, String clave) { return clientes.stream().filter(c -> c.seIdentificaCon(usuario, clave)).findFirst().orElseThrow(); }",
        "public Cliente buscar(String usuario, String clave) { return clientes.stream().filter(c -> c.tieneCredencial(usuario, clave)).findFirst().orElseThrow(); }",
        "public Cliente buscar(String valor) { return clientes.stream().filter(c -> c.tiene(new ClienteId(valor))).findFirst().orElseThrow(); }",
        // E-129 (cerrada en la Fase 7): índice local, iterador, forEach, removeIf y toList().get(0)
        "public Cliente buscar(ClienteId clienteId) { for (int i = 0; i < clientes.size(); i++) { if (clientes.get(i).tiene(clienteId)) { return clientes.get(i); } } throw new IllegalArgumentException(); }",
        "public void venderA(ClienteId clienteId, Libro libro) { java.util.Iterator<Cliente> cada = clientes.iterator(); while (cada.hasNext()) { Cliente cliente = cada.next(); if (cliente.tiene(clienteId)) { cliente.comprar(libro); } } }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.forEach(c -> { if (c.tiene(clienteId)) { c.comprar(libro); } }); }",
        "public void darDeBaja(ClienteId clienteId) { clientes.removeIf(c -> c.tiene(clienteId)); }",
        "public Cliente buscar(ClienteId clienteId) { return clientes.stream().filter(c -> c.tiene(clienteId)).toList().get(0); }",
        "public Cliente buscar(ClienteId clienteId) { return clientes.stream().filter(c -> c.tiene(clienteId)).toList().getFirst(); }",
        "public Cliente buscar(Nombre nombre) { return clientes.stream().filter(c -> c.seLlamaOrdenado(nombre)).findFirst().orElseThrow(); }",
        "public Cliente buscar(Nombre nombre) { return clientes.stream().filter(c -> c.seLlama(nombre)).reduce((a, b) -> a).orElseThrow(); }",
        "public Cliente buscar(Nombre nombre) { return clientes.stream().filter(c -> c.seLlama(nombre)).iterator().next(); }",
        // E-131: el encontrado se guarda en una local y se usa después del recorrido
        "public void venderA(ClienteId clienteId, Libro libro) { Cliente elegido = clientes.getFirst(); for (Cliente c : clientes) { if (c.tiene(clienteId)) { elegido = c; } } elegido.comprar(libro); }",
        // E-132: el valor pasa por una local
        "public void venderA(ClienteId clienteId, Libro libro) { ClienteId buscado = clienteId; for (Cliente c : clientes) { if (c.tiene(buscado)) { c.comprar(libro); } } }",
        "public void venderA(String usuario, Libro libro) { ClienteId legajo = new ClienteId(usuario); for (Cliente c : clientes) { if (c.tiene(legajo)) { c.comprar(libro); } } }",
        // E-140: el valor sale de recorrer una lista recibida
        "public void venderA(java.util.List<ClienteId> ids, Libro libro) { for (ClienteId id : ids) { for (Cliente c : clientes) { if (c.tiene(id)) { c.comprar(libro); } } } }",
        // E-139: el valor lavado por un método propio y un argumento extra
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> c.tiene(mismo(clienteId))).findFirst().orElseThrow().comprar(libro); } private ClienteId mismo(ClienteId otro) { return new ClienteId(otro.valor()); }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> c.tieneHoy(clienteId, java.time.LocalDate.MAX)).findFirst().orElseThrow().comprar(libro); }",
        // E-135: otros terminales y otras formas de filtrar
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().dropWhile(c -> !c.tiene(clienteId)).findFirst().orElseThrow().comprar(libro); }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().takeWhile(c -> c.tiene(clienteId)).forEach(c -> c.comprar(libro)); }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes.stream().filter(c -> c.tiene(clienteId)).toList()) { c.comprar(libro); } }",
        "public void venderA(ClienteId clienteId, Libro libro) { java.util.List<Cliente> elegidos = clientes.stream().filter(c -> c.tiene(clienteId)).toList(); elegidos.forEach(c -> c.comprar(libro)); }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> c.tiene(clienteId)).peek(c -> c.comprar(libro)).count(); }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes) { java.util.Optional.of(c).filter(x -> x.tiene(clienteId)).ifPresent(x -> x.comprar(libro)); } }",
        // E-136: predicados fuera de la forma esperada
        "public void venderA(Carnet carnet, Libro libro) { clientes.stream().filter(carnet::esDe).findFirst().orElseThrow().comprar(libro); }",
        "public void venderA(Carnet carnet, Libro libro) { clientes.stream().filter(c -> carnet.esDe(c)).findFirst().orElseThrow().comprar(libro); }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> { boolean es = c.tiene(clienteId); return es; }).findFirst().orElseThrow().comprar(libro); }",
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> Boolean.valueOf(c.tiene(clienteId))).findFirst().orElseThrow().comprar(libro); }",
        // E-137: la delegación en un método con más de un return
        "public void venderA(ClienteId clienteId, Libro libro) { clientes.stream().filter(c -> c.coincide(clienteId)).findFirst().orElseThrow().comprar(libro); }",
        // E-141 y E-130: while, ternario, == false y la guarda negada con continue
        "public void venderA(ClienteId clienteId, Libro libro) { java.util.Iterator<Cliente> resto = clientes.iterator(); Cliente c = resto.next(); while (!c.tiene(clienteId)) { c = resto.next(); } c.comprar(libro); }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes) { Libro paraEste = c.tiene(clienteId) ? libro : new Libro(\"ninguno\"); c.comprar(paraEste); } }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes) { if (c.tiene(clienteId) == false) { continue; } c.comprar(libro); } }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes) { if (!c.tiene(clienteId)) { continue; } c.comprar(libro); } }",
        "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes) { if (!c.tiene(clienteId)) { libro.toString(); } else { c.comprar(libro); } } }",
        // E-146: el valor viaja como Object o como Comparable
        "public void venderA(Object clave, Libro libro) { clientes.stream().filter(c -> c.responde(clave)).findFirst().orElseThrow().comprar(libro); }",
        "public void venderA(Comparable<ClienteId> clave, Libro libro) { clientes.stream().filter(c -> c.responde(clave)).findFirst().orElseThrow().comprar(libro); }"
    })
    void seleccionarPorUnValorRecibidoYHablarleSeRechaza(String mensaje) {
        assertThat(codigos(violaciones("Clientela", conceptoCon("Clientela", CLIENTES, mensaje))))
                .containsExactly("INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public void venderA(int posicion, Libro libro) { clientes.get(posicion).comprar(libro); }",
        "public Cliente cliente(int posicion) { return clientes.get(posicion); }",
        "public Cliente cliente(int posicion) { return clientes.get(posicion - 1); }",
        // E-133: el elegido por posición pasa por una local
        "public void venderA(int posicion, Libro libro) { Cliente elegido = clientes.get(posicion); elegido.comprar(libro); }"
    })
    void buscarPorUnIndiceRecibidoSeRechaza(String mensaje) {
        assertThat(codigos(violaciones("Clientela", conceptoCon("Clientela", CLIENTES, mensaje))))
                .containsExactly("INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_POSITION");
    }

    @Test
    void laBusquedaSobreUnRolMiraASusImplementadores() {
        // E-138: el mensaje del rol es abstracto; el implementador compara su campo con lo que recibe
        assertThat(codigos(violaciones("Clientela", conceptoCon("Clientela",
                "private final java.util.List<Identificable> socios = new java.util.ArrayList<>();",
                "public void venderA(ClienteId clienteId, Libro libro) { socios.stream().filter(s -> s.tiene(clienteId)).findFirst().orElseThrow().comprar(libro); }"))))
                .containsExactly("INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE");
    }

    @Test
    void elMotivoNombraElTipoDelElementoYNoLaVariable() {
        List<Violation> violaciones = violaciones("Clientela", conceptoCon("Clientela", CLIENTES,
                "public void venderA(ClienteId clienteId, Libro libro) { for (Cliente c : clientes) { if (c.tiene(clienteId)) { c.comprar(libro); } } }"));

        assertThat(violaciones.getFirst().toString()).contains("busca un Cliente").doesNotContain("busca un c ");
    }

    @Test
    void laBusquedaEnUnaColeccionDeEstadoPropioPideIndexarElEstadoYNoHablaDeUnAdaptador() {
        // Carrito.quitar(Libro) sobre renglones que nadie de afuera tiene (D-130)
        List<Violation> propia = violaciones("Pedido", conceptoCon("Pedido",
                "private final java.util.List<Renglon> renglones = new java.util.ArrayList<>();",
                "public void quitar(Libro libro) { renglones.removeIf(r -> r.esDe(libro)); }"));

        assertThat(codigos(propia)).containsExactly("INTERNAL_LOOKUP_AS_COLLABORATION/SELECTION_BY_VALUE");
        assertThat(DominioDePrueba.guia(propia.getFirst())).contains("estado propio", "Map<Libro")
                .doesNotContain("adaptador");

        List<Violation> recibida = violaciones("Clientela", conceptoCon("Clientela", CLIENTES,
                "public void inscribir(Cliente cliente) { clientes.add(cliente); } public void darDeBaja(ClienteId clienteId) { clientes.removeIf(c -> c.tiene(clienteId)); }"));
        assertThat(DominioDePrueba.guia(recibida.getFirst())).contains("adaptador");
    }

    // --- C5: el mensaje que crea el objeto devuelve una ficha ---

    @ParameterizedTest
    @ValueSource(strings = {
        "public int abrir() { carritos.add(new Carrito()); return carritos.size() - 1; }",
        "public ClienteId abrir(String valor) { Carrito carrito = new Carrito(); carritos.add(carrito); return new ClienteId(valor); }"
    })
    void elMensajeQueCreaElObjetoYDevuelveUnaFichaSeRechaza(String mensaje) {
        List<Violation> violaciones = violaciones("Libreria", conceptoCon("Libreria",
                "private final java.util.List<Carrito> carritos = new java.util.ArrayList<>();", mensaje));

        assertThat(enMiembros(violaciones)).containsExactly("RETURNS_TOKEN@abrir/" + (mensaje.contains("String") ? 1 : 0));
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("devuelve el objeto");
    }

    // --- aceptaciones ---

    @ParameterizedTest
    @ValueSource(strings = {
        "private final java.util.Map<Libro, Dinero> precios = new java.util.HashMap<>();",
        "private final java.util.Map<Carrito, Cliente> duenos = new java.util.HashMap<>();",
        "private final java.util.Map<Cliente, java.util.List<Libro>> compras = new java.util.HashMap<>();",
        "private final java.util.Map<Palo, Cliente> porPalo = new java.util.EnumMap<>(Palo.class);"
    })
    void unaClavePorReferenciaOUnValorQueNoEsConceptoSeAcepta(String campo) {
        assertThat(violaciones("Catalogo", conceptoCon("Catalogo", campo, ""))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public void aplicar(Carrito carrito) { ofertas.stream().filter(o -> o.aplicaA(carrito)).findFirst().ifPresent(o -> o.aplicar(carrito)); }",
        "public Oferta mejor(Carrito carrito) { for (Oferta oferta : ofertas) { if (oferta.aplicaA(carrito)) { return oferta; } } throw new IllegalStateException(); }",
        "public Oferta primera() { return ofertas.stream().filter(o -> o.vigente()).findFirst().orElseThrow(); }",
        "public Oferta ultima() { return ofertas.getLast(); }",
        "public boolean tiene(ClienteId clienteId) { return ofertas.stream().anyMatch(o -> o.esDe(clienteId)); }",
        "public long cuantas(ClienteId clienteId) { return ofertas.stream().filter(o -> o.esDe(clienteId)).count(); }",
        "public Oferta igual(Oferta otra) { return ofertas.stream().filter(o -> o.equals(otra)).findFirst().orElseThrow(); }",
        "public Oferta mayor(Dinero tope) { return ofertas.stream().filter(o -> o.superaA(tope)).findFirst().orElseThrow(); }",
        "public void limpiar(Carrito carrito) { ofertas.removeIf(o -> o.aplicaA(carrito)); }",
        "public int contar(int maximo) { int vistas = 0; for (int i = 0; i < ofertas.size(); i++) { if (ofertas.size() == maximo) { ofertas.add(ofertas.get(i)); } vistas++; } return vistas; }",
        "public void aplicarTodas(Carrito carrito) { ofertas.forEach(o -> { if (o.aplicaA(carrito)) { o.aplicar(carrito); } }); }",
        "public boolean hay(ClienteId clienteId) { return !ofertas.stream().filter(o -> o.esDe(clienteId)).toList().isEmpty(); }",
        "public boolean hayAlguna(ClienteId clienteId) { return ofertas.stream().filter(o -> o.esDe(clienteId)).findAny().isPresent(); }",
        "public boolean ninguna(ClienteId clienteId) { return ofertas.stream().noneMatch(o -> o.esDe(clienteId)); }",
        "public int cuantasHay(ClienteId clienteId) { return ofertas.stream().filter(o -> o.esDe(clienteId)).toList().size(); }",
        "public java.util.List<Oferta> lasQue(Criterio criterio) { return ofertas.stream().filter(o -> criterio.admite(o)).toList(); }",
        "public Oferta primeraQue(Criterio criterio) { return ofertas.stream().filter(criterio::admite).findFirst().orElseThrow(); }",
        "public void aplicarLasDel(java.time.LocalDate dia, Carrito carrito) { ofertas.stream().filter(o -> o.venceEl(dia)).forEach(o -> o.aplicar(carrito)); }",
        "public void aplicarLasDelDia(java.time.LocalDate dia, Carrito carrito) { Oferta elegida = ofertas.getFirst(); for (Oferta o : ofertas) { if (o.venceEl(dia)) { elegida = o; } } elegida.aplicar(carrito); }",
        "public Oferta igualA(Oferta otra) { Oferta elegida = ofertas.getFirst(); for (Oferta o : ofertas) { if (o.equals(otra)) { elegida = o; } } return elegida; }"
    })
    void elFiltroPorComportamientoYLaSeleccionQueNoDependeDeUnValorSeAceptan(String mensaje) {
        assertThat(violaciones("Promociones", conceptoCon("Promociones",
                "private final java.util.List<Oferta> ofertas = new java.util.ArrayList<>();", mensaje))).isEmpty();
    }

    @Test
    void elMensajeQueCreaElObjetoYLoDevuelveSeAcepta() {
        assertThat(violaciones("Libreria", conceptoCon("Libreria",
                "private final java.util.List<Carrito> carritos = new java.util.ArrayList<>();",
                "public Carrito abrir() { Carrito carrito = new Carrito(); carritos.add(carrito); return carrito; }")))
                .isEmpty();
    }

    private static final String CLIENTES = "private final java.util.List<Cliente> clientes = new java.util.ArrayList<>();";

    private static String conceptoCon(String nombre, String campo, String mensaje) {
        return """
                /** Atiende a los clientes. */
                public class %s {
                    %s

                    %s
                }
                """.formatted(nombre, campo, mensaje);
    }

    private List<Violation> violaciones(String clase, String codigo) {
        Map<String, String> clases = new HashMap<>(BASE);
        clases.put(clase, codigo);
        return DominioDePrueba.con(raiz, clases).violaciones(clase, regla);
    }

    private static final Map<String, String> BASE = Map.ofEntries(
            Map.entry("Libro", "public record Libro(String isbn) {\n    public boolean esDeLaEditorial(String prefijo) { return isbn.startsWith(prefijo); }\n}\n"),
            Map.entry("Dinero", "public record Dinero(java.math.BigDecimal monto) {\n    public Dinero sumar(Dinero otro) { return new Dinero(monto.add(otro.monto)); }\n}\n"),
            Map.entry("ClienteId", "public record ClienteId(String valor) {\n    public boolean esValido() { return valor.matches(\"C-[0-9]+\"); }\n}\n"),
            Map.entry("Nombre", "public record Nombre(String texto) {\n    public boolean esCorto() { return texto.length() < 4; }\n}\n"),
            Map.entry("Palo", "public enum Palo {\n    ESPADA, BASTO\n}\n"),
            Map.entry("Medio", "public interface Medio {\n    void pagar(Dinero importe);\n}\n"),
            Map.entry("Criterio", "public interface Criterio {\n    boolean admite(Oferta oferta);\n}\n"),
            Map.entry("Identificable", "public interface Identificable {\n    boolean tiene(ClienteId otro);\n    void comprar(Libro libro);\n}\n"),
            Map.entry("Carnet", "public record Carnet(String texto) {\n    public boolean esDe(Cliente cliente) { return cliente.tiene(new ClienteId(texto)); }\n}\n"),
            Map.entry("Renglon", "/** Un libro pedido. */\npublic class Renglon {\n    private final Libro libro;\n    private int cantidad;\n    public Renglon(Libro libro) { this.libro = libro; }\n    public boolean esDe(Libro otro) { return libro.equals(otro); }\n    public void sumar() { cantidad++; }\n}\n"),
            Map.entry("Carrito", "/** Junta libros. */\npublic class Carrito {\n    private final java.util.List<Libro> libros = new java.util.ArrayList<>();\n    public void agregar(Libro libro) { libros.add(libro); }\n}\n"),
            Map.entry("Oferta", """
                    /** Descuenta. */
                    public class Oferta {
                        private final ClienteId cliente;
                        private final Dinero minimo;
                        private final java.time.LocalDate vence;
                        public Oferta(ClienteId cliente, Dinero minimo, java.time.LocalDate vence) { this.cliente = cliente; this.minimo = minimo; this.vence = vence; }
                        public boolean venceEl(java.time.LocalDate dia) { return vence.equals(dia); }
                        public boolean aplicaA(Carrito carrito) { return carrito != null; }
                        public void aplicar(Carrito carrito) { carrito.agregar(new Libro("x")); }
                        public boolean vigente() { return minimo != null; }
                        public boolean esDe(ClienteId otro) { return cliente.equals(otro); }
                        public boolean superaA(Dinero tope) { return minimo.monto().compareTo(tope.monto()) > 0; }
                    }
                    """),
            Map.entry("Cliente", """
                    /** Compra libros. */
                    public class Cliente implements Identificable {
                        private final ClienteId id;
                        private final Nombre nombre;
                        private final Credencial credencial;
                        private final java.util.List<Libro> compras = new java.util.ArrayList<>();
                        public Cliente(ClienteId id, Nombre nombre, Credencial credencial) { this.id = id; this.nombre = nombre; this.credencial = credencial; }
                        @Override
                        public void comprar(Libro libro) { compras.add(libro); }
                        @Override
                        public boolean tiene(ClienteId otro) { return id.equals(otro); }
                        public boolean tieneHoy(ClienteId otro, java.time.LocalDate hoy) { return id.equals(otro); }
                        public boolean coincide(ClienteId otro) { if (id.equals(otro)) { return true; } return false; }
                        public boolean responde(Object clave) { return id.equals(clave); }
                        public boolean seLlama(Nombre otro) { return nombre.equals(otro); }
                        public boolean seLlamaOrdenado(Nombre otro) { return nombre.texto().compareTo(otro.texto()) == 0; }
                        public boolean seIdentificaCon(String usuario, String clave) { return credencial.coincideCon(usuario, clave); }
                        public boolean tieneCredencial(String usuario, String clave) { return credencial.equals(new Credencial(usuario, clave)); }
                    }
                    """),
            Map.entry("Credencial", "public record Credencial(String usuario, String clave) {\n    public boolean coincideCon(String u, String c) { return usuario.equals(u) && clave.equals(c); }\n}\n"));
}
