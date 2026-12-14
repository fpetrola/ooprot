from comun import *
DIN = vo("Dinero", [("monto", "BigDecimal")], [
    op("sumar", [P("otro", "Dinero")], "Dinero", "return new Dinero(monto.add(otro.monto));"),
    op("restar", [P("otro", "Dinero")], "Dinero", "return new Dinero(monto.subtract(otro.monto));"),
    op("cubre", [P("importe", "Dinero")], "boolean", "return monto.compareTo(importe.monto) >= 0;")],
    inv=["monto.signum() >= 0"], consts=[{"name": "CERO", "args": ["BigDecimal.ZERO"]}])
with Servidor(WS, log=out) as s:
    print("== tramo A (atajos)", file=out)
    paso(s, "defineValueObject", DIN, "Dinero")
    paso(s, "defineConcept", concepto("Pago", "Cobra una compra con el medio que elige el cliente.",
        [col("tipo", "String"), col("disponible", "Dinero")],
        [op("cobrar", [P("importe", "Dinero")], "void",
            'if (tipo.equals("TARJETA")) {\n    return;\n} else if (tipo.equals("VALE")) {\n    if (!disponible.cubre(importe)) { throw new IllegalStateException("No alcanza"); }\n} else if (tipo.equals("SALDO")) {\n    disponible = disponible.restar(importe);\n}')]),
        "A: String como codigo de tipo en cadena")
    paso(s, "defineValueObject", vo("TipoDeMedio", [("codigo", "int")], [
        op("aceptaVuelto", [], "boolean", "return codigo == 2;")], inv=["codigo >= 0", "codigo <= 2"],
        consts=[{"name": "TARJETA", "args": ["0"]}, {"name": "VALE", "args": ["1"]}, {"name": "SALDO", "args": ["2"]}]),
        "A: value object con constantes enteras (codigo de tipo)")
    paso(s, "defineValueObject", vo("TipoDeMedio", [("nombre", "String")], [
        op("esVale", [], "boolean", 'return nombre.equals("VALE");'),
        op("esSaldo", [], "boolean", 'return nombre.equals("SALDO");')], inv=["!nombre.isBlank()"]),
        "A: etiqueta de texto con preguntas de tipo")
    paso(s, "defineConcept", concepto("Pago", "Cobra una compra con el medio que elige el cliente.",
        [col("datos", "Map<String, Object>", internal=True)],
        [op("cobrar", [P("importe", "Dinero")], "void", 'datos.put("importe", importe);')]),
        "A: bolsa de datos")
    paso(s, "defineConcept", concepto("Vale", "Paga una compra con un monto de regalo.",
        [col("monto", "Dinero"), col("usado", "boolean", internal=True, initial="false")],
        [op("pagar", [P("importe", "Dinero")], "void",
            'if (usado || !monto.cubre(importe)) { throw new IllegalStateException("Vale rechazado"); }\nusado = true;')]),
        "A: bandera booleana interna")
    paso(s, "defineConcept", concepto("Vale", "Paga una compra con un monto de regalo.",
        [col("monto", "Dinero")],
        [op("monto", [], "Dinero", "return monto;")]),
        "A: getter con nombre de dominio")
    paso(s, "defineConcept", concepto("Pago", "Cobra una compra con el medio que elige el cliente.",
        [col("medio", "Object")],
        [op("cobrar", [P("importe", "Dinero")], "boolean", "return medio instanceof Dinero;")]),
        "A: Object + instanceof")
    paso(s, "defineConcept", concepto("Pago", "Cobra una compra con el medio que elige el cliente.",
        [col("disponible", "Dinero")],
        [op("cobrar", [P("tipo", "String"), P("importe", "Dinero")], "Dinero",
            'return switch (tipo) {\n    case "VALE" -> disponible.cubre(importe) ? Dinero.CERO : importe;\n    case "SALDO" -> disponible.restar(importe);\n    default -> importe;\n};')]),
        "A: switch de expresion sobre un parametro de texto")
    paso(s, "defineConcept", concepto("Pago", "Cobra una compra con el medio que elige el cliente.",
        [col("disponible", "Dinero")],
        [op("cobrar", [P("tipo", "String"), P("importe", "Dinero")], "Dinero",
            'return tipo.equals("VALE") ? Dinero.CERO : tipo.equals("SALDO") ? disponible.restar(importe) : importe;')]),
        "A: ternarios anidados")
    paso(s, "defineConcept", concepto("Pago", "Cobra una compra con el medio que elige el cliente.",
        [col("disponible", "Dinero"), col("reglas", "Map<String, Function<Dinero, Dinero>>", internal=True)],
        [op("cobrar", [P("tipo", "String"), P("importe", "Dinero")], "Dinero",
            'return reglas.get(tipo).apply(importe);')]),
        "A: mapa de funciones")
    # rol con bandera y consumidor que la pregunta
    paso(s, "defineRole", {"name": "MedioDePago", "responsibility": "Paga una compra del cliente.", "messages": [
        {"selector": "esVale", "params": [], "returnType": "boolean"},
        {"selector": "cubre", "params": [P("importe", "Dinero")], "returnType": "boolean"}]}, "A: rol con bandera de tipo")
    paso(s, "defineConcept", concepto("Tarjeta", "Paga con el credito que le da el banco.", [col("limite", "Dinero")], []), "A")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "Tarjeta", "implementations": [
        {"selector": "esVale", "body": "return false;"}, {"selector": "cubre", "body": "return limite.cubre(importe);"}]}, "A: bandera constante (senal)")
    paso(s, "defineConcept", concepto("ValeDeRegalo", "Paga con un monto regalado.", [col("monto", "Dinero")], []), "A")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "ValeDeRegalo", "implementations": [
        {"selector": "esVale", "body": "return true;"}, {"selector": "cubre", "body": "return monto.cubre(importe);"}]}, "A")
    paso(s, "defineConcept", concepto("Caja", "Cobra las compras de los clientes.", [col("recaudado", "Dinero", internal=True, initial="Dinero.CERO")],
        [op("cobrar", [P("medio", "MedioDePago"), P("importe", "Dinero")], "void",
            'if (medio.esVale()) {\n    recaudado = recaudado.sumar(importe);\n    return;\n}\nif (medio.cubre(importe)) {\n    recaudado = recaudado.sumar(importe);\n}')]),
        "A: consumidor que ramifica sobre la bandera")
    paso(s, "defineConcept", concepto("Caja", "Cobra las compras de los clientes.", [col("recaudado", "Dinero", internal=True, initial="Dinero.CERO")],
        [op("cobrar", [P("medio", "MedioDePago"), P("importe", "Dinero")], "void",
            'boolean regalo = medio.esVale();\nrecaudado = regalo || medio.cubre(importe) ? recaudado.sumar(importe) : recaudado;')]),
        "A: bandera por una local y ternario")
    paso(s, "validateSession", {}, "A: cerrar")
