## Plan Complete: OOP Protocol MCP (primera versión)

Servidor MCP que solo permite escribir código de dominio Java con operaciones OOP. Rechaza getters, setters, ids encubiertos, despacho por tipo, códigos de tipo y textos que se usan para reconocer, y ofrece roles, State y tres refactorings que preservan el comportamiento. Junto con el servidor hay un laboratorio de evasiones, con un catálogo atado a tests, y corridas reales y simuladas.

**Phases Completed:**
- ✅ 0–7
- ✅ 9: adelantada, en dos partes (9a y 9b)
- ✅ 8: acotada a 8a, 8b, el tramo Ciudad y 8g
- ⬜ 8c a 8f, 10 y 11: siguiente versión

**Test Coverage:** 2296 tests, todos en verde. Hay escenarios de evasiones bloqueadas, escenarios legítimos y más de 160 casos diferenciales de antes y después.

**Recommendations for Next Steps:**
- Corridas reales con Claude Code en `lab/sandbox` o en `~/oop-prueba-nueva`.
- Tramos 8c a 8f.
- `exposeForBoundary` (D-151).
- Tests fuera del dominio (D-154).
- D-143 (texto de borde en fábricas).
