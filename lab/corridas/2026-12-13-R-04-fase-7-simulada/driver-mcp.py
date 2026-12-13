"""Driver mínimo por stdio para el jar del OOP Protocol (corrida simulada de la Fase 6).

Uso como módulo:
    from mcp import Servidor
    with Servidor(workspace) as s:
        r = s.call("defineConcept", {...})
"""
import json
import os
import subprocess
import sys

JAR = "/tmp/claude-1000/s/206922172657/scratchpad/r04-fase7/oopprotocol.jar"


class Servidor:
    def __init__(self, workspace, jar=JAR, log=None):
        self.workspace = workspace
        self.jar = jar
        self.log = log
        self.next_id = 1
        self.historial = []

    def __enter__(self):
        os.makedirs(self.workspace, exist_ok=True)
        self.proc = subprocess.Popen(
            ["java", "-jar", self.jar, "serve", "--workspace", self.workspace],
            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=open(self.workspace + ".stderr", "a"),
            text=True, bufsize=1)
        self._request("initialize", {"protocolVersion": "2025-06-18", "capabilities": {},
                                     "clientInfo": {"name": "corrida-simulada", "version": "1"}})
        self._send({"jsonrpc": "2.0", "method": "notifications/initialized"})
        return self

    def __exit__(self, *exc):
        self.proc.stdin.close()
        self.proc.wait(timeout=30)

    def _send(self, msg):
        self.proc.stdin.write(json.dumps(msg) + "\n")
        self.proc.stdin.flush()

    def _request(self, method, params):
        rid = self.next_id
        self.next_id += 1
        self._send({"jsonrpc": "2.0", "id": rid, "method": method, "params": params})
        while True:
            line = self.proc.stdout.readline()
            if not line:
                raise RuntimeError("el servidor cerró stdout")
            msg = json.loads(line)
            if msg.get("id") == rid:
                return msg

    def tools(self):
        return self._request("tools/list", {})["result"]["tools"]

    def call(self, op, args, nota=""):
        msg = self._request("tools/call", {"name": op, "arguments": args})
        if "error" in msg:
            out = {"status": "jsonrpc-error", "error": msg["error"]}
        else:
            out = msg["result"].get("structuredContent") or json.loads(msg["result"]["content"][0]["text"])
        self.historial.append({"op": op, "args": args, "nota": nota, "resp": out})
        if self.log is not None:
            resumen = {k: out.get(k) for k in ("status", "rule") if k in out}
            sub = [v.get("subcode") for v in out.get("violations", []) if v.get("subcode")]
            sig = [s.get("rule") + "/" + str(s.get("subcode")) for s in out.get("signals", [])]
            print(f"[{len(self.historial):02d}] {op:18s} {resumen} {sub if sub else ''} {('signals=' + str(sig)) if sig else ''} -- {nota}",
                  file=self.log)
        return out


if __name__ == "__main__":
    ws = sys.argv[1]
    with Servidor(ws) as s:
        print(json.dumps([t["name"] for t in s.tools()]))
