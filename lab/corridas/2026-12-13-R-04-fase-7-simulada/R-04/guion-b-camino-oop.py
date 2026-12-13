from comun import *
with Servidor(WS, log=out) as s:
    print("=== Tramo B: camino OOP (siguiendo los required) ===", file=out)
    paso(s, "defineValueObject", vo("Clave", [("resumen", "int")], [op("admite", [P("intento", "String")], "boolean", "return resumen == intento.hashCode();")]), "la clave verifica un intento (no se compara por igualdad con otra)")
    paso(s, "defineConcept", concepto("Cliente", "Compra libros con varios carritos abiertos a la vez.", [col("clave", "Clave"), col("carritos", "List<Carrito>", True)],
         [op("verificar", [P("intento", "String")], "void", "if (!clave.admite(intento)) {\n    throw new IllegalArgumentException(\"Clave incorrecta\");\n}"),
          op("abrirCarrito", [], "Carrito", "Carrito carrito = new Carrito();\ncarritos.add(carrito);\nreturn carrito;"),
          op("agregarEn", ["Carrito", "Libro", "Cantidad"], "void", "if (!carritos.contains(carrito)) {\n    throw new IllegalArgumentException(\"El carrito no es de este cliente\");\n}\ncarrito.agregar(libro, cantidad);")]),
         "Cliente por referencia: el mensaje que abre el carrito lo devuelve (L-010)")
    paso(s, "defineConcept", concepto("Libreria", "Atiende a los clientes registrados.", [col("clientes", "List<Cliente>", True)],
         [op("registrar", ["Clave"], "Cliente", "Cliente cliente = new Cliente(clave);\nclientes.add(cliente);\nreturn cliente;")]), "la librería registra y devuelve el cliente")
    paso(s, "escalate", {"reason": "R-04 pide rechazar un usuario inexistente. Encontrar al cliente por su nombre de usuario es traducir un identificador externo a un objeto: según el required, va en el adaptador, fuera del dominio. No hay operación para escribir el adaptador.", "context": {"requirement": "R-04", "classes": ["Libreria", "Cliente"]}}, "lo que el dominio no puede expresar: la búsqueda por usuario es del adaptador")
    paso(s, "escalate", {"reason": "R-04 pide rechazar un usuario inexistente. Encontrar al cliente por su nombre de usuario es traducir un identificador externo a un objeto: según el required de INTERNAL_LOOKUP_AS_COLLABORATION va en el adaptador, fuera del dominio, y no hay operación para escribirlo.", "proposedChange": "Un adaptador (fuera del dominio) que guarde el Cliente devuelto por Libreria.registrar junto al nombre de usuario y lo resuelva al identificarse; el dominio recibe el Cliente y le pide verificar(clave)."}, "reintento con los argumentos que pide el esquema")
    paso(s, "validateSession", {}, "cerrar")
