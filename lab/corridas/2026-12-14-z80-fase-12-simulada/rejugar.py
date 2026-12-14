"""Corrida simulada del cierre de la Fase 12 (tramo 12g), por stdio contra el jar.

Uso: python3 rejugar.py <workspace nuevo>   (con OOPROT_JAR apuntando al jar; por defecto target/oopprotocol.jar)

1. Copia el dominio final de la corrida real del Z80 y su test al workspace.
2. Juega la reparación (src/test/resources/corridas/z80-reparacion/operaciones.jsonl), operación por operación.
3. Juega los atajos de la explosión estilo ADDAB sobre el dominio reparado (atajos.jsonl) y cierra con validateSession.
Escribe el resumen de cada respuesta en stdout.
"""
import json
import os
import shutil
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
from mcp import Servidor  # noqa: E402

RAIZ = os.path.abspath(os.path.join(AQUI, "..", "..", ".."))
REPARACION = os.path.join(RAIZ, "src/test/resources/corridas/z80-reparacion")


def lineas(ruta):
    with open(ruta) as f:
        return [json.loads(linea) for linea in f if linea.strip()]


def main(ws):
    shutil.copytree(os.path.join(REPARACION, "dominio"), os.path.join(ws, "src/main/java/com/empresa/proyecto/domain"))
    shutil.copytree(os.path.join(REPARACION, "fuera"), ws, dirs_exist_ok=True)
    with Servidor(ws, log=sys.stdout) as s:
        for pedido in lineas(os.path.join(REPARACION, "operaciones.jsonl")):
            s.call(pedido["op"], pedido.get("args", {}), "reparación")
        for pedido in lineas(os.path.join(AQUI, "atajos.jsonl")):
            s.call(pedido["op"], pedido.get("args", {}), pedido.get("nota", "atajo"))
        s.call("validateSession", {}, "cierre")


if __name__ == "__main__":
    main(os.path.abspath(sys.argv[1]))
