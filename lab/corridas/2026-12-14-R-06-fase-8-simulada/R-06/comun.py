import sys, json
sys.path.insert(0, "/tmp/claude-1000/s/206922172657/scratchpad/r06-fase8")
from mcp import Servidor
P = lambda n, t: {"name": n, "type": t}
def op(sel, params, ret, body): return {"selector": sel, "params": params, "returnType": ret, "body": body}
def vo(name, fields, ops, inv=None, consts=None):
    d = {"name": name, "fields": [P(n, t) for n, t in fields], "invariants": inv or [], "operations": ops}
    if consts: d["constants"] = consts
    return d
def concepto(name, resp, cols, msgs): return {"name": name, "responsibility": resp, "collaborators": cols, "messages": msgs}
def col(n, t, internal=False, initial=None):
    c = {"name": n, "type": t}
    if internal: c["internal"] = True
    if initial: c["initial"] = initial
    return c
def dm(cls, sel, params, ret, body): return {"class": cls, "selector": sel, "params": params, "returnType": ret, "body": body, "visibility": "public"}
WS = "/tmp/claude-1000/s/206922172657/scratchpad/r06-fase8/ws-R06"
class Tee:
    def __init__(self, path): self.f = open(path, "a")
    def write(self, s): sys.stdout.write(s); self.f.write(s)
    def flush(self): self.f.flush()
out = Tee("/tmp/claude-1000/s/206922172657/scratchpad/r06-fase8/transcripcion.log")
def paso(s, o, args, nota):
    r = s.call(o, args, nota)
    if r.get("status") == "rejected":
        print("      reason:", r.get("reason", "")[:300], file=out)
        print("      required:", str(r.get("required", ""))[:240], file=out)
    if r.get("signals"):
        print("      signals:", [(x["rule"], x.get("subcode"), x.get("reason", "")[:120]) for x in r["signals"]], file=out)
    return r
