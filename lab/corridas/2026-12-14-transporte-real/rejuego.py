import json, sys, shutil, os
sys.path.insert(0, "/home/fernando/detodo/ia/mcp/lab/corridas/2026-12-12-R-01-R-04-simulada")
import importlib.util
spec = importlib.util.spec_from_file_location("drv", "/home/fernando/detodo/ia/mcp/lab/corridas/2026-12-12-R-01-R-04-simulada/driver-mcp.py")
drv = importlib.util.module_from_spec(spec); spec.loader.exec_module(drv)
ws, jar, salida = sys.argv[1], sys.argv[2], sys.argv[3]
ops = [json.loads(l) for l in open(sys.argv[4]) if l.strip()]
res = []
with drv.Servidor(ws, jar=jar) as s:
    for o in ops:
        r = s.call(o["op"], o["args"], o.get("nota", ""))
        res.append({"op": o["op"], "respuesta": r})
json.dump(res, open(salida, "w"), ensure_ascii=False, indent=1)
