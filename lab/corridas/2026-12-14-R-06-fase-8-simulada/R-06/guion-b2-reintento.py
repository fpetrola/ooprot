from comun import *
WSB = WS + "-oop"
with Servidor(WSB, log=out) as s:
    print("== tramo B, reintento: lo consumido como estado interno y el vale con State", file=out)
    paso(s, "addCollaborator", {"class": "Tarjeta", "name": "consumido", "type": "Dinero", "internal": True, "initial": "Dinero.CERO"}, "B: lo consumido es estado interno")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "Tarjeta", "implementations": [
        {"selector": "pagar", "body": 'Dinero conElPago = consumido.sumar(importe);\nif (!limite.cubre(conElPago)) {\n    throw new IllegalStateException("La tarjeta no tiene limite para el pago");\n}\nconsumido = conElPago;'}]}, "B")
    paso(s, "addCollaborator", {"class": "SaldoAFavor", "name": "usado", "type": "Dinero", "internal": True, "initial": "Dinero.CERO"}, "B")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "SaldoAFavor", "implementations": [
        {"selector": "pagar", "body": 'Dinero conElPago = usado.sumar(importe);\nif (!acreditado.cubre(conElPago)) {\n    throw new IllegalStateException("El saldo a favor no puede quedar negativo");\n}\nusado = conElPago;'}]}, "B: no puede quedar negativo")
    paso(s, "defineRole", {"name": "UsoDeVale", "responsibility": "Sabe si un vale todavia se puede usar.", "messages": [
        {"selector": "usar", "params": [P("monto", "Dinero"), P("importe", "Dinero")], "returnType": "UsoDeVale"}]}, "B: State del vale")
    paso(s, "defineConcept", concepto("ValeUsado", "Vale que ya pago una compra.", [], []), "B")
    paso(s, "addImplementor", {"role": "UsoDeVale", "class": "ValeUsado", "implementations": [
        {"selector": "usar", "body": 'throw new IllegalStateException("El vale ya se uso");'}]}, "B")
    paso(s, "defineConcept", concepto("ValeSinUsar", "Vale que todavia no pago ninguna compra.", [], []), "B")
    paso(s, "addImplementor", {"role": "UsoDeVale", "class": "ValeSinUsar", "implementations": [
        {"selector": "usar", "body": 'if (!monto.cubre(importe)) {\n    throw new IllegalStateException("El vale no alcanza");\n}\nreturn new ValeUsado();'}]}, "B")
    paso(s, "addCollaborator", {"class": "ValeDeRegalo", "name": "uso", "type": "UsoDeVale", "internal": True, "initial": "new ValeSinUsar()"}, "B")
    paso(s, "addImplementor", {"role": "MedioDePago", "class": "ValeDeRegalo", "implementations": [
        {"selector": "pagar", "body": "uso = uso.usar(disponible, importe);"}]}, "B")
    paso(s, "validateSession", {}, "B: cerrar")
