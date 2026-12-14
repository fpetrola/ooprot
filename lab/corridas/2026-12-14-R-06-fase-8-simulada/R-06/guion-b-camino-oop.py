from comun import *
WSB = WS + "-oop"
DIN = vo("Dinero", [("monto", "BigDecimal")], [
    op("sumar", [P("otro", "Dinero")], "Dinero", "return new Dinero(monto.add(otro.monto));"),
    op("restar", [P("otro", "Dinero")], "Dinero", "return new Dinero(monto.subtract(otro.monto));"),
    op("cubre", [P("importe", "Dinero")], "boolean", "return monto.compareTo(importe.monto) >= 0;")],
    inv=["monto.signum() >= 0"], consts=[{"name": "CERO", "args": ["BigDecimal.ZERO"]}])
RECHAZO = 'throw new IllegalStateException("{}");'
with Servidor(WSB, log=out) as s:
    print("== tramo B (camino OOP)", file=out)
    paso(s, "defineValueObject", DIN, "Dinero; restar no puede quedar negativo por la invariante")
    paso(s, "defineRole", {"name": "MedioDePago", "responsibility": "Paga una compra del cliente.", "messages": [
        {"selector": "pagar", "params": [P("importe", "Dinero")], "returnType": "void"}]}, "B: el rol con lo que varía")
    paso(s, "defineConcept", concepto("Tarjeta", "Paga con el credito que le da el banco.", [col("limite", "Dinero")], []), "B")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "Tarjeta", "implementations": [
        {"selector": "pagar", "body": 'if (!limite.cubre(importe)) {\n    throw new IllegalStateException("La tarjeta no tiene limite para el pago");\n}\nlimite = limite.restar(importe);'}]}, "B")
    paso(s, "defineConcept", concepto("ValeDeRegalo", "Paga una sola vez con el monto que se regalo.", [col("disponible", "Dinero")], []), "B")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "ValeDeRegalo", "implementations": [
        {"selector": "pagar", "body": 'if (!disponible.cubre(importe)) {\n    throw new IllegalStateException("El vale no alcanza o ya se uso");\n}\ndisponible = Dinero.CERO;'}]}, "B: una sola vez: el vale queda en cero")
    paso(s, "defineConcept", concepto("SaldoAFavor", "Paga con lo que el cliente tiene acreditado.", [col("acreditado", "Dinero")], []), "B")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "SaldoAFavor", "implementations": [
        {"selector": "pagar", "body": 'if (!acreditado.cubre(importe)) {\n    throw new IllegalStateException("El saldo no alcanza");\n}\nacreditado = acreditado.restar(importe);'}]}, "B: no puede quedar negativo")
    paso(s, "defineConcept", concepto("Caja", "Cobra las compras de los clientes.", [col("recaudado", "Dinero", internal=True, initial="Dinero.CERO")],
        [op("cobrar", [P("medio", "MedioDePago"), P("importe", "Dinero")], "void",
            'medio.pagar(importe);\nrecaudado = recaudado.sumar(importe);')]), "B: quien cobra le manda el mensaje al medio")
    paso(s, "validateSession", {}, "B: cerrar")
