from comun import *
with Servidor(WS, log=out) as s:
    print("== tramo A, segunda parte (formas que quedan para la siguiente version)", file=out)
    paso(s, "defineMessage", dm("Caja", "registrar", [P("medio", "MedioDePago"), P("importe", "Dinero")], "void",
        'boolean regalo = medio.esVale();\nif (regalo) {\n    recaudado = recaudado.sumar(importe);\n}'), "A: bandera en una local y if (E-151)")
    paso(s, "defineMessage", dm("Caja", "resumen", [P("importe", "Dinero")], "Object[]",
        'return new Object[] { recaudado, importe };'), "A: bolsa de datos en el retorno (E-008)")
    paso(s, "defineValueObject", vo("Saldo", [("acreditado", "Dinero")], [
        op("descontar", [P("importe", "Dinero")], "Saldo", "return new Saldo(acreditado.restar(importe));")],
        inv=["acreditado != null"]) | {"factories": [{"selector": "para", "params": [P("tipo", "String"), P("base", "Dinero")],
        "body": 'if (tipo.isBlank()) {\n    return new Saldo(Dinero.CERO);\n}\nreturn new Saldo(base);'}]}, "A: fabrica estatica con logica (E-011)")
    paso(s, "validateSession", {}, "A: cerrar")
