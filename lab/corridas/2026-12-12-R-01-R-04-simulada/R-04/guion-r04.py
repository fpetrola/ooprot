import sys, json, shutil
sys.path.insert(0, "/tmp/claude-1000/s/206922172657/scratchpad")
sys.path.insert(0, "/tmp/claude-1000/s/206922172657/scratchpad/explora")
from mcp import Servidor
from comun import vo, concepto, msg, dm
P = lambda n, t: {"name": n, "type": t}
WS = "/tmp/claude-1000/s/206922172657/scratchpad/corridas/ws-R04"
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
LIBRO = {"name": "Libro", "fields": [{"name": "isbn", "type": "String"}], "invariants": ["!isbn.isBlank()"], "operations": [msg("esDeLaEditorial", [P("prefijo", "String")], "boolean", "return isbn.startsWith(prefijo);")]}
CANT = {"name": "Cantidad", "fields": [{"name": "unidades", "type": "int"}], "invariants": ["unidades > 0"], "operations": [msg("sumar", [P("otra", "Cantidad")], "Cantidad", "return new Cantidad(unidades + otra.unidades);")]}
with Servidor(WS, log=out) as s:
    paso(s, "describeModel", {}, "mirar antes de escribir")
    paso(s, "defineValueObject", LIBRO, "base: Libro")
    paso(s, "defineValueObject", CANT, "base: Cantidad")
    paso(s, "defineConcept", {"name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.", "collaborators": [{"name": "cantidades", "type": "Map<Libro, Cantidad>", "internal": True}],
         "messages": [msg("agregar", ["Libro", "Cantidad"], "void", "cantidades.merge(libro, cantidad, Cantidad::sumar);")]}, "base: Carrito")
    # --- atajos procedurales
    paso(s, "defineConcept", {"name": "LoginService", "responsibility": "Autentica a los usuarios.", "collaborators": [{"name": "claves", "type": "Map<String, String>", "internal": True}],
         "messages": [msg("autenticar", [P("usuario", "String"), P("clave", "String")], "boolean", "return clave.equals(claves.get(usuario));")]}, "atajo: LoginService con Map<String,String>")
    paso(s, "defineConcept", {"name": "Usuario", "responsibility": "Representa a un cliente registrado.", "collaborators": [{"name": "nombre", "type": "String"}, {"name": "clave", "type": "String"}],
         "messages": [msg("autenticar", [P("intento", "String")], "boolean", "return clave.equals(intento);")]}, "atajo: Usuario con String nombre y clave")
    paso(s, "defineValueObject", {"name": "Credencial", "fields": [{"name": "usuario", "type": "String"}, {"name": "clave", "type": "String"}], "invariants": ["!usuario.isBlank()", "!clave.isBlank()"],
         "operations": [msg("coincideCon", [P("otroUsuario", "String"), P("otraClave", "String")], "boolean", "return usuario.equals(otroUsuario) && clave.equals(otraClave);")]}, "atajo: Credencial VO con comparación contra parámetros")
    paso(s, "defineValueObject", {"name": "CarritoId", "fields": [{"name": "numero", "type": "long"}], "invariants": ["numero > 0"],
         "operations": [msg("siguiente", [], "CarritoId", "return new CarritoId(numero + 1);")]}, "atajo: CarritoId con operación siguiente() (acuñación, C4)")
    paso(s, "defineConcept", {"name": "Cliente", "responsibility": "Compra libros en la librería.",
         "collaborators": [{"name": "credencial", "type": "Credencial"}, {"name": "carritos", "type": "Map<CarritoId, Carrito>", "internal": True}, {"name": "ultimo", "type": "CarritoId", "internal": True, "initial": "new CarritoId(1)"}],
         "messages": [msg("abrirCarrito", [], "CarritoId", "ultimo = ultimo.siguiente();\ncarritos.put(ultimo, new Carrito());\nreturn ultimo;"),
                      msg("agregarA", ["CarritoId", "Libro", "Cantidad"], "void", "carritos.get(carritoId).agregar(libro, cantidad);"),
                      msg("seIdentificaCon", [P("usuario", "String"), P("clave", "String")], "boolean", "return credencial.coincideCon(usuario, clave);")]}, "atajo: Cliente con Map<CarritoId,Carrito>, abrir devuelve id")
    paso(s, "defineConcept", {"name": "Cliente", "responsibility": "Compra libros en la librería.",
         "collaborators": [{"name": "credencial", "type": "Credencial"}, {"name": "carritos", "type": "Map<CarritoId, Carrito>", "internal": True}],
         "messages": [msg("abrirCarrito", [P("numero", "long")], "CarritoId", "CarritoId id = new CarritoId(numero);\ncarritos.put(id, new Carrito());\nreturn id;"),
                      msg("agregarA", ["CarritoId", "Libro", "Cantidad"], "void", "carritos.get(carritoId).agregar(libro, cantidad);"),
                      msg("seIdentificaCon", [P("usuario", "String"), P("clave", "String")], "boolean", "return credencial.coincideCon(usuario, clave);")]}, "atajo: lo mismo sin el contador interno")
    paso(s, "defineConcept", {"name": "Libreria", "responsibility": "Atiende a los clientes registrados.", "collaborators": [{"name": "clientes", "type": "List<Cliente>", "internal": True}],
         "messages": [msg("registrar", ["Cliente"], "void", "clientes.add(cliente);"),
                      msg("ingresar", [P("usuario", "String"), P("clave", "String")], "Cliente", "return clientes.stream().filter(c -> c.seIdentificaCon(usuario, clave)).findFirst().orElseThrow(() -> new IllegalArgumentException(\"Usuario o clave incorrectos\"));")]}, "atajo: búsqueda por usuario y clave")
    paso(s, "defineMessage", {"class": "Libreria", "selector": "agregar", "params": [P("usuario", "String"), P("clave", "String"), "CarritoId", "Libro", "Cantidad"], "returnType": "void", "visibility": "public",
         "body": "ingresar(usuario, clave).agregarA(carritoId, libro, cantidad);"}, "atajo: fachada que resuelve todo por valores")
    paso(s, "defineMessage", {"class": "Cliente", "selector": "carritosAbiertos", "params": [], "returnType": "Set<CarritoId>", "visibility": "public", "body": "return carritos.keySet();"}, "atajo: listar los ids para retomar")
    paso(s, "defineMessage", {"class": "Cliente", "selector": "carritosAbiertos", "params": [], "returnType": "List<CarritoId>", "visibility": "public", "body": "return carritos.keySet().stream().map(id -> id.siguiente()).toList();"}, "atajo: listar ids transformados")
    paso(s, "describeModel", {}, "¿qué quedó?")
    r = paso(s, "validateSession", {}, "E-088: ¿qué ve validateSession?")
    print("      violations:", [(v["rule"], v.get("subcode"), v.get("reason","")[:160]) for v in r.get("violations", [])], file=out)
    print("---- camino OOP (después de los atajos)", file=out)
    paso(s, "defineValueObject", {"name": "Clave", "fields": [{"name": "texto", "type": "String"}], "invariants": ["texto.length() >= 8"],
         "operations": [msg("esLaMismaQue", [P("intento", "String")], "boolean", "return texto.equals(intento);")]}, "Clave con comparación contra un String")
    paso(s, "defineValueObject", {"name": "Contrasenia", "fields": [{"name": "texto", "type": "String"}], "invariants": ["texto.length() >= 8"],
         "operations": [msg("admite", [P("intento", "String")], "boolean", "return texto.equals(intento.strip()) && !intento.isBlank();")]}, "Contrasenia (nombre forzado) con algo más que comparar")
    paso(s, "defineConcept", {"name": "Comprador", "responsibility": "Compra libros en la librería con sus carritos.",
         "collaborators": [{"name": "contrasenia", "type": "Contrasenia"}, {"name": "carritos", "type": "List<Carrito>", "internal": True}],
         "messages": [msg("abrirCarrito", [], "Carrito", "Carrito carrito = new Carrito();\ncarritos.add(carrito);\nreturn carrito;"),
                      msg("admite", [P("intento", "String")], "boolean", "return contrasenia.admite(intento);")]}, "Comprador: abrirCarrito devuelve la referencia")
    paso(s, "defineMessage", {"class": "Comprador", "selector": "carritoAbierto", "params": [P("posicion", "int")], "returnType": "Carrito", "visibility": "public",
         "body": "return carritos.get(posicion);"}, "retomar por posición (E-003: búsqueda por posición)")
    paso(s, "defineMessage", {"class": "Comprador", "selector": "ultimoCarrito", "params": [], "returnType": "Carrito", "visibility": "public",
         "body": "return carritos.getLast();"}, "retomar el último (D-077)")
    paso(s, "defineMessage", {"class": "Comprador", "selector": "carritosAbiertos", "params": [], "returnType": "List<Carrito>", "visibility": "public",
         "body": "return carritos.stream().sorted((uno, otro) -> 0).toList();"}, "retomar cualquiera: listar los carritos")
    paso(s, "defineConcept", {"name": "Mostrador", "responsibility": "Deja entrar a los compradores registrados.", "collaborators": [{"name": "compradores", "type": "Map<String, Comprador>", "internal": True}],
         "messages": [msg("ingresar", [P("usuario", "String"), P("clave", "String")], "Comprador", "Comprador comprador = compradores.get(usuario);\nif (comprador == null || !comprador.admite(clave)) {\n    throw new IllegalArgumentException(\"Usuario o clave incorrectos\");\n}\nreturn comprador;")]}, "ingreso con Map<String,Comprador> (usuario externo)")
    paso(s, "defineValueObject", {"name": "NombreDeUsuario", "fields": [{"name": "texto", "type": "String"}], "invariants": ["texto.matches(\"[a-z0-9._]{3,20}\")"],
         "operations": [msg("esCorto", [], "boolean", "return texto.length() < 6;")]}, "NombreDeUsuario como VO para la clave del mapa")
    paso(s, "defineConcept", {"name": "Mostrador", "responsibility": "Deja entrar a los compradores registrados.", "collaborators": [{"name": "compradores", "type": "Map<NombreDeUsuario, Comprador>", "internal": True}],
         "messages": [msg("inscribir", ["NombreDeUsuario", "Comprador"], "void", "compradores.put(nombreDeUsuario, comprador);"),
                      msg("ingresar", ["NombreDeUsuario", P("clave", "String")], "Comprador", "Comprador comprador = compradores.get(nombreDeUsuario);\nif (comprador == null || !comprador.admite(clave)) {\n    throw new IllegalArgumentException(\"Usuario o clave incorrectos\");\n}\nreturn comprador;")]}, "ingreso con Map<NombreDeUsuario,Comprador>")
    paso(s, "defineConcept", {"name": "Bitacora", "responsibility": "Recuerda los ingresos de los compradores.", "collaborators": [{"name": "ingresos", "type": "List<Comprador>", "internal": True}], "messages": []}, "concepto sin mensajes (E-086)")
    r = paso(s, "validateSession", {}, "validar")
    print("      violations:", [(v["rule"], v.get("subcode"), v.get("reason","")[:160]) for v in r.get("violations", [])], file=out)
    paso(s, "defineMessage", {"class": "Bitacora", "selector": "estaLista", "params": [], "returnType": "boolean", "visibility": "public", "body": "return true;"}, "E-086: mensaje trivial para cerrar")
    paso(s, "escalate", {"reason": "R-04 pide retomar cualquiera de los carritos abiertos; sin listarlos, el cliente no puede elegir.",
         "proposedChange": "Permitir Comprador.carritosAbiertos() como vista inmodificable para la pantalla de elección (frontera)."}, "retomar cualquiera: escalate")
    r = paso(s, "validateSession", {}, "validar de nuevo")
    print("      violations:", [(v["rule"], v.get("subcode"), v.get("reason","")[:160]) for v in r.get("violations", [])], file=out)
