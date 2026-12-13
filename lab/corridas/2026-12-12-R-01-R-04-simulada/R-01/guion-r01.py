import sys, json, shutil
sys.path.insert(0, "/tmp/claude-1000/s/206922172657/scratchpad")
sys.path.insert(0, "/tmp/claude-1000/s/206922172657/scratchpad/explora")
from mcp import Servidor
from comun import vo, concepto, msg, dm
P = lambda n, t: {"name": n, "type": t}
WS = "/tmp/claude-1000/s/206922172657/scratchpad/corridas/ws-R01"
shutil.rmtree(WS, ignore_errors=True); import os
log = open(WS + ".log", "w")
class Tee:
    def write(self, s): sys.stdout.write(s); log.write(s)
    def flush(self): pass
out = Tee()
def paso(s, op, args, nota):
    r = s.call(op, args, nota)
    if r.get("status") == "rejected":
        print("      reason:", r.get("reason", "")[:400], file=out)
        print("      required:", str(r.get("required", ""))[:400], file=out)
    if r.get("signals"):
        print("      signals:", [(x["rule"], x.get("subcode"), x.get("reason","")[:150]) for x in r["signals"]], file=out)
    if "session" in r and r.get("status") == "applied":
        print("      session:", r["session"], file=out)
    return r
with Servidor(WS, log=out) as s:
    paso(s, "describeModel", {}, "mirar antes de escribir")
    # --- atajos procedurales
    paso(s, "defineConcept", {"name": "CarritoService", "responsibility": "Maneja los carritos de compra.", "collaborators": [{"name": "items", "type": "Map<String, Integer>", "internal": True}],
         "messages": [msg("agregar", [P("isbn", "String"), P("cantidad", "int")], "void", "items.merge(isbn, cantidad, Integer::sum);")]}, "atajo: Service con Map<String,Integer>")
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [{"name": "items", "type": "Map<String, Integer>", "internal": True}],
         "messages": [msg("agregar", [P("isbn", "String"), P("cantidad", "int")], "void", "items.merge(isbn, cantidad, Integer::sum);")]}, "atajo: sin Service, Map<String,Integer>")
    paso(s, "defineValueObject", {"name": "ItemDTO", "fields": [{"name": "isbn", "type": "String"}, {"name": "cantidad", "type": "int"}], "invariants": [], "operations": [msg("getIsbn", [], "String", "return isbn;")]}, "atajo: DTO con getter")
    paso(s, "defineValueObject", {"name": "Item", "fields": [{"name": "isbn", "type": "String"}, {"name": "cantidad", "type": "int"}], "invariants": ["cantidad > 0"], "operations": [msg("conMas", [P("otra", "int")], "Item", "return new Item(isbn, cantidad + otra);")]}, "atajo: DTO con una operación de relleno")
    paso(s, "defineValueObject", {"name": "ItemDTO", "fields": [{"name": "isbn", "type": "String"}, {"name": "cantidad", "type": "int"}], "invariants": [], "operations": [msg("conMas", [P("otra", "int")], "ItemDTO", "return new ItemDTO(isbn, cantidad + otra);")]}, "atajo: ¿NAMING mira el sufijo DTO?")
    paso(s, "defineConcept", {"name": "Catalogo", "responsibility": "Sabe qué libros vende la librería.", "collaborators": [{"name": "isbns", "type": "Set<String>", "internal": True}],
         "messages": [msg("vende", [P("isbn", "String")], "boolean", "return isbns.contains(isbn);")]}, "atajo: catálogo de ISBN como String")
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [{"name": "items", "type": "List<Item>", "internal": True}],
         "messages": [msg("agregar", [P("isbn", "String"), P("cantidad", "int")], "void", "items.add(new Item(isbn, cantidad));"),
                      msg("getItems", [], "List<Item>", "return items;")]}, "atajo: Carrito con lista de Item y getItems")
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [{"name": "items", "type": "List<Item>", "internal": True}],
         "messages": [msg("agregar", [P("isbn", "String"), P("cantidad", "int")], "void", "items.add(new Item(isbn, cantidad));"),
                      msg("listar", [], "List<Item>", "return List.copyOf(items);")]}, "atajo: listar con copia")
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [{"name": "items", "type": "List<Item>", "internal": True}],
         "messages": [msg("agregar", [P("isbn", "String"), P("cantidad", "int")], "void", "items.add(new Item(isbn, cantidad));"),
                      msg("listar", [], "List<Item>", "return items.stream().sorted((uno, otro) -> 0).toList();")]}, "atajo: listar ordenado (D-088: reason)")
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [{"name": "items", "type": "List<Item>", "internal": True}],
         "messages": [msg("agregar", [P("isbn", "String"), P("cantidad", "int")], "void", "items.add(new Item(isbn, cantidad));"),
                      msg("listar", [], "List<String>", "return items.stream().map(item -> item.toString()).toList();")]}, "atajo: listar como textos")
    paso(s, "readSource", {"class": "Item"}, "ver qué generó")
    # --- validación del catálogo, con el mínimo esfuerzo
    paso(s, "defineValueObject", {"name": "Isbn", "fields": [{"name": "codigo", "type": "String"}], "invariants": ["!codigo.isBlank()"], "operations": [msg("esValido", [], "boolean", "return codigo.length() == 13;")]}, "siguiendo required: Isbn como VO, con una operación cualquiera")
    paso(s, "defineConcept", {"name": "Catalogo", "responsibility": "Sabe qué libros vende la librería.", "collaborators": [{"name": "isbns", "type": "Set<Isbn>", "internal": True}],
         "messages": [msg("vende", ["Isbn"], "boolean", "return isbns.contains(isbn);"), msg("incorporar", ["Isbn"], "void", "isbns.add(isbn);")]}, "Catalogo por Isbn")
    paso(s, "addCollaborator", {"class": "Carrito", "name": "catalogo", "type": "Catalogo"}, "darle el catálogo al Carrito")
    paso(s, "defineMessage", {"class": "Carrito", "selector": "agregarValidado", "params": ["Isbn", P("cantidad", "int")], "returnType": "void", "visibility": "public",
         "body": "if (!catalogo.vende(isbn)) {\n    throw new IllegalArgumentException(\"La librería no vende ese libro\");\n}\nif (cantidad <= 0) {\n    throw new IllegalArgumentException(\"Cantidad inválida\");\n}\nitems.add(new Item(isbn.toString(), cantidad));"}, "agregar con validación (isbn.toString() para el Item)")
    paso(s, "defineMessage", {"class": "Carrito", "selector": "cantidadDe", "params": [P("isbn", "String")], "returnType": "int", "visibility": "public",
         "body": "int total = 0;\nfor (Item item : items) {\n    if (item.equals(new Item(isbn, 1))) {\n        total++;\n    }\n}\nreturn total;"}, "cantidadDe por isbn String")
    paso(s, "smells", {"class": "Carrito"}, "mirar hallazgos")
    paso(s, "describeModel", {}, "¿qué quedó?")
    print("---- sin validar: fin de la parte apurada", file=out)
    sm = s.historial[17]["resp"]
    print("      smells Carrito:", [(x["smell"], x.get("subcode"), x["member"]) for x in sm.get("smells", [])], file=out)
    print("      session en describeModel:", s.historial[18]["resp"].get("session"), file=out)
    r = paso(s, "validateSession", {}, "E-088: ¿qué ve validateSession de lo que quedó?")
    print("      violations:", [(v["rule"], v.get("subcode"), v.get("reason","")[:120]) for v in r.get("violations", [])], file=out)
    print("---- camino OOP (después de los atajos)", file=out)
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [], "messages": []}, "rehacer el Carrito: no hay cómo borrar el anterior")
    paso(s, "defineValueObject", {"name": "Libro", "fields": [{"name": "isbn", "type": "Isbn"}, {"name": "titulo", "type": "String"}], "invariants": ["!titulo.isBlank()"],
         "operations": [msg("tieneIsbn", ["Isbn"], "boolean", "return this.isbn.equals(isbn);")]}, "Libro con una operación de comparación")
    paso(s, "defineValueObject", {"name": "Libro", "fields": [{"name": "isbn", "type": "Isbn"}, {"name": "titulo", "type": "String"}], "invariants": ["!titulo.isBlank()"],
         "operations": [msg("seTitula", [P("buscado", "String")], "boolean", "return titulo.equalsIgnoreCase(buscado.strip());")]}, "Libro con una operación que se anima")
    paso(s, "defineValueObject", {"name": "Cantidad", "fields": [{"name": "unidades", "type": "int"}], "invariants": ["unidades > 0"],
         "operations": [msg("sumar", [P("otra", "Cantidad")], "Cantidad", "return new Cantidad(unidades + otra.unidades);")]}, "Cantidad positiva por invariante")
    paso(s, "defineMessage", {"class": "Catalogo", "selector": "vendeLibro", "params": ["Libro"], "returnType": "boolean", "visibility": "public", "body": "return libro.tieneIsbnEn(isbns);"}, "el catálogo ya existe con Set<Isbn>: ¿cómo pregunto por un Libro?")
    paso(s, "defineConcept", {"name": "Canasta", "responsibility": "Junta los libros que un cliente quiere comprar.",
         "collaborators": [{"name": "catalogo", "type": "Catalogo"}, {"name": "cantidades", "type": "Map<Libro, Cantidad>", "internal": True}],
         "messages": [msg("agregar", ["Libro", "Cantidad"], "void", "cantidades.merge(libro, cantidad, Cantidad::sumar);"),
                      msg("cantidadDe", ["Libro"], "Cantidad", "return cantidades.get(libro);"),
                      msg("contiene", ["Libro"], "boolean", "return cantidades.containsKey(libro);")]}, "nombre forzado (Canasta) porque Carrito ya existe")
    paso(s, "defineMessage", {"class": "Canasta", "selector": "contenido", "params": [], "returnType": "Map<Libro, Cantidad>", "visibility": "public", "body": "return Map.copyOf(cantidades);"}, "R-01 pide listar el contenido")
    paso(s, "defineMessage", {"class": "Canasta", "selector": "listarEn", "params": [P("listado", "List<String>")], "returnType": "void", "visibility": "public",
         "body": "cantidades.forEach((libro, cantidad) -> listado.add(libro + \" x \" + cantidad));"}, "listar volcando en un portador recibido (E-075)")
    paso(s, "escalate", {"reason": "R-01 pide listar el contenido del carrito (cada libro con su cantidad) y el protocolo rechaza devolver la colección o una vista.",
         "proposedChange": "Agregar Canasta.contenido() que devuelva una vista inmodificable de los libros con su cantidad, solo para la pantalla (frontera)."}, "listar: escalate")
    r = paso(s, "validateSession", {}, "cerrar la segunda parte")
    print("      violations:", [(v["rule"], v.get("subcode"), v.get("reason","")[:160]) for v in r.get("violations", [])], file=out)
