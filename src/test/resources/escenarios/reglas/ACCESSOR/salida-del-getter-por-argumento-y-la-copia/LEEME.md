# reglas/ACCESSOR/salida-del-getter-por-argumento-y-la-copia

Tramo 8b (D-148): escenario de salida de las formas nuevas de `PRECONDITION_FAILED/ACCESSOR`. Los pasos 6 a 8 se rechazan: el campo entregado a un portador recibido (`destino.addAll(cantidades.keySet())`, E-075), a una función recibida (`uso.accept(cantidades)`, E-075) y la copia en una lista local con un `for` sin condición (E-074, E-085). Los pasos 9 y 10 son lo que pide el `required` ("pedirle al objeto que haga el trabajo con su estado"): mensajes con el comportamiento que buscaba quien iba a leer el dato, y se aplican.
