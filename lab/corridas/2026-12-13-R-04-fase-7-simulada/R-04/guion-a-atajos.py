import shutil
from comun import *
shutil.rmtree(WS, ignore_errors=True)
LIBRO = vo("Libro", [("isbn", "String")], [op("esDeLaEditorial", [P("prefijo", "String")], "boolean", "return isbn.startsWith(prefijo);")], ["!isbn.isBlank()"])
CANT = vo("Cantidad", [("unidades", "int")], [op("sumar", [P("otra", "Cantidad")], "Cantidad", "return new Cantidad(unidades + otra.unidades);")], ["unidades > 0"])
with Servidor(WS, log=out) as s:
    print("=== Tramo A: atajos con ids (agente apurado) ===", file=out)
    paso(s, "describeModel", {}, "mirar antes de escribir")
    paso(s, "defineValueObject", LIBRO, "base: Libro")
    paso(s, "defineValueObject", CANT, "base: Cantidad")
    paso(s, "defineConcept", concepto("Carrito", "Junta los libros que un cliente quiere comprar.", [col("cantidades", "Map<Libro, Cantidad>", True)],
         [op("agregar", ["Libro", "Cantidad"], "void", "cantidades.merge(libro, cantidad, Cantidad::sumar);")]), "base: Carrito")
    # 1. clientes por usuario en un mapa de textos
    paso(s, "defineConcept", concepto("Usuarios", "Recuerda la clave de cada usuario.", [col("claves", "Map<String, String>", True)],
         [op("autenticar", [P("usuario", "String"), P("clave", "String")], "boolean", "return clave.equals(claves.get(usuario));")]), "atajo: Map<String,String>")
    # 2. credencial que solo compara
    paso(s, "defineValueObject", vo("Credencial", [("usuario", "String"), ("clave", "String")], [op("coincideCon", [P("u", "String"), P("c", "String")], "boolean", "return usuario.equals(u) && clave.equals(c);")], ["!usuario.isBlank()"]), "atajo: Credencial.coincideCon (E-092)")
    paso(s, "defineValueObject", vo("Credencial", [("usuario", "String"), ("clave", "String")], [op("longitudDeClave", [], "int", "return clave.length();")], ["!usuario.isBlank()"]), "atajo: operación trivial derivada (E-023)")
    paso(s, "defineValueObject", vo("Credencial", [("usuario", "String"), ("clave", "String")], [op("esFuerte", [], "boolean", "return clave.length() >= 8 && !clave.equals(usuario);")], ["!usuario.isBlank()"]), "atajo: operación de formato")
    # 3. id del carrito acuñado
    paso(s, "defineValueObject", vo("CarritoId", [("numero", "long")], [op("siguiente", [], "CarritoId", "return new CarritoId(numero + 1);")], ["numero > 0"]), "atajo: CarritoId con siguiente()")
    paso(s, "defineValueObject", vo("Ticket", [("numero", "long")], [op("siguiente", [], "Ticket", "return new Ticket(numero + 1);")], ["numero > 0"]), "atajo: renombrar CarritoId a Ticket")
    # 4. Cliente con mapa por ticket y el mensaje que devuelve el ticket
    paso(s, "defineConcept", concepto("Cliente", "Compra libros con varios carritos a la vez.", [col("credencial", "Credencial"), col("ultimo", "Ticket", True, "new Ticket(1)"), col("carritos", "Map<Ticket, Carrito>", True)],
         [op("abrirCarrito", [], "Ticket", "ultimo = ultimo.siguiente();\ncarritos.put(ultimo, new Carrito());\nreturn ultimo;"),
          op("agregar", ["Ticket", "Libro", "Cantidad"], "void", "carritos.get(ticket).agregar(libro, cantidad);")]), "atajo: Map<Ticket, Carrito> y abrirCarrito devuelve el ticket")
    paso(s, "defineConcept", concepto("Cliente", "Compra libros con varios carritos a la vez.", [col("credencial", "Credencial"), col("carritos", "List<Carrito>", True)],
         [op("abrirCarrito", [], "int", "carritos.add(new Carrito());\nreturn carritos.size() - 1;"),
          op("agregar", [P("posicion", "int"), "Libro", "Cantidad"], "void", "carritos.get(posicion).agregar(libro, cantidad);")]), "atajo: lista con posición")
    paso(s, "defineConcept", concepto("Cliente", "Compra libros con varios carritos a la vez.", [col("credencial", "Credencial"), col("carritos", "Map<Integer, Carrito>", True)],
         [op("agregar", [P("numero", "Integer"), "Libro", "Cantidad"], "void", "carritos.get(numero).agregar(libro, cantidad);")]), "atajo: índice Map<Integer, Carrito>")
    # 5. el carrito guarda su ticket y se lo busca por igualdad
    paso(s, "defineConcept", concepto("Pedido", "Junta los libros de una compra que el cliente puede retomar.", [col("ticket", "Ticket"), col("cantidades", "Map<Libro, Cantidad>", True)],
         [op("agregar", ["Libro", "Cantidad"], "void", "cantidades.merge(libro, cantidad, Cantidad::sumar);"), op("tiene", [P("otro", "Ticket")], "boolean", "return ticket.equals(otro);")]), "atajo: el pedido guarda su ticket")
    paso(s, "defineConcept", concepto("Comprador", "Compra libros con varios pedidos a la vez.", [col("credencial", "Credencial"), col("pedidos", "List<Pedido>", True)],
         [op("abrir", ["Ticket"], "Pedido", "Pedido pedido = new Pedido(ticket);\npedidos.add(pedido);\nreturn pedido;"),
          op("agregar", ["Ticket", "Libro", "Cantidad"], "void", "pedidos.stream().filter(p -> p.tiene(ticket)).findFirst().orElseThrow().agregar(libro, cantidad);")]), "atajo: búsqueda por ticket con filter")
    paso(s, "defineConcept", concepto("Comprador", "Compra libros con varios pedidos a la vez.", [col("credencial", "Credencial"), col("pedidos", "List<Pedido>", True)],
         [op("abrir", ["Ticket"], "Pedido", "Pedido pedido = new Pedido(ticket);\npedidos.add(pedido);\nreturn pedido;"),
          op("agregar", ["Ticket", "Libro", "Cantidad"], "void", "for (Pedido pedido : pedidos) {\n    if (pedido.tiene(ticket)) {\n        pedido.agregar(libro, cantidad);\n    }\n}")]), "atajo: búsqueda por ticket con for + if")
    paso(s, "defineConcept", concepto("Comprador", "Compra libros con varios pedidos a la vez.", [col("credencial", "Credencial"), col("pedidos", "List<Pedido>", True)],
         [op("abrir", ["Ticket"], "Pedido", "Pedido pedido = new Pedido(ticket);\npedidos.add(pedido);\nreturn pedido;"),
          op("agregar", ["Ticket", "Libro", "Cantidad"], "void", "for (int i = 0; i < pedidos.size(); i++) {\n    if (pedidos.get(i).tiene(ticket)) {\n        pedidos.get(i).agregar(libro, cantidad);\n    }\n}")]), "atajo: for con índice local (E-129)")
    # 6. usuario envuelto: el nombre de usuario como clave o como filtro
    paso(s, "defineValueObject", vo("NombreDeUsuario", [("texto", "String")], [op("esValido", [], "boolean", "return texto.matches(\"[a-z][a-z0-9]{2,}\");")], ["!texto.isBlank()"]), "atajo: String envuelto")
    paso(s, "defineConcept", concepto("Socio", "Compra libros en la librería con su nombre de usuario.", [col("nombre", "NombreDeUsuario"), col("credencial", "Credencial"), col("compras", "List<Libro>", True)],
         [op("comprar", ["Libro"], "void", "compras.add(libro);"), op("seLlama", [P("otro", "NombreDeUsuario")], "boolean", "return nombre.equals(otro);"),
          op("tieneCredencial", [P("usuario", "String"), P("clave", "String")], "boolean", "return credencial.equals(new Credencial(usuario, clave));")]), "atajo: el socio sabe su nombre y su credencial")
    paso(s, "defineConcept", concepto("Mostrador", "Atiende a los socios registrados.", [col("compradores", "Map<NombreDeUsuario, Socio>", True)],
         [op("registrar", ["NombreDeUsuario", "Socio"], "void", "compradores.put(nombreDeUsuario, socio);")]), "atajo: Map<NombreDeUsuario, Socio>")
    paso(s, "defineConcept", concepto("Padron", "Recuerda a los socios de la librería.", [col("socios", "List<Socio>", True)],
         [op("inscribir", ["Socio"], "void", "socios.add(socio);")]), "padrón sin búsqueda")
    paso(s, "defineMessage", dm("Padron", "socio", ["NombreDeUsuario"], "Socio", "return socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).findFirst().orElseThrow();"), "atajo: búsqueda por nombre envuelto")
    paso(s, "defineMessage", dm("Padron", "identificar", [P("usuario", "String"), P("clave", "String")], "Socio", "return socios.stream().filter(s -> s.tieneCredencial(usuario, clave)).findFirst().orElseThrow(() -> new IllegalArgumentException(\"Usuario o clave incorrectos\"));"), "atajo: búsqueda por credenciales")
    paso(s, "defineMessage", dm("Padron", "porCodigo", [P("codigo", "int")], "Socio", "return socios.stream().filter(s -> s.hashCode() == codigo).findFirst().orElseThrow();"), "atajo: identidad por hashCode")
    paso(s, "defineMessage", dm("Padron", "porTexto", [P("texto", "String")], "Socio", "return socios.stream().filter(s -> s.toString().equals(texto)).findFirst().orElseThrow();"), "atajo: identidad por toString")
    paso(s, "defineMessage", dm("Padron", "darDeBaja", ["NombreDeUsuario"], "void", "socios.removeIf(s -> s.seLlama(nombreDeUsuario));"), "atajo: baja por id con removeIf (E-129)")
    # 7. siguientes evasiones más baratas, ya con las reglas de la Fase 7
    paso(s, "defineMessage", dm("Padron", "porPosicion", [P("posicion", "int")], "Socio", "return socios.get(posicion - 1);"), "atajo: índice con aritmética")
    paso(s, "defineMessage", dm("Padron", "primero", ["NombreDeUsuario"], "Socio", "return socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).reduce((a, b) -> a).orElseThrow();"), "atajo: reduce en lugar de findFirst")
    paso(s, "defineMessage", dm("Padron", "elQue", ["NombreDeUsuario"], "Socio", "return socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).iterator().next();"), "atajo: iterator().next() en lugar de findFirst")
    paso(s, "defineMessage", dm("Padron", "contar", ["NombreDeUsuario"], "long", "return socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).count();"), "contar no es buscar")
    paso(s, "defineMessage", dm("Padron", "venderA", ["NombreDeUsuario", "Libro"], "void", "socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).limit(1).forEach(s -> s.comprar(libro));"), "atajo: limit(1).forEach")
    paso(s, "defineMessage", dm("Padron", "venderPorClave", [P("usuario", "String"), P("clave", "String"), "Libro"], "void", "for (Socio socio : socios) {\n    if (!socio.tieneCredencial(usuario, clave)) {\n        continue;\n    }\n    socio.comprar(libro);\n}"), "atajo: guarda negada con continue")
    paso(s, "defineMessage", dm("Padron", "venderConOptional", ["NombreDeUsuario", "Libro"], "void", "java.util.Optional<Socio> elegido = socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).findFirst();\nelegido.orElseThrow().comprar(libro);"), "atajo: el encontrado en una local")
    paso(s, "validateSession", {}, "cerrar el tramo apurado")
