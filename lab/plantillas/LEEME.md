# Plantilla de permisos para un proyecto gobernado (P-34, tramo 12b)

`.claude/settings.json` de esta carpeta es la plantilla **general** para un proyecto propio gobernado por el OOP
Protocol: niega `Edit`/`Write` sobre `src/main/**` y `.oop-protocol/**`, y por patrón los comandos de `Bash` que
borran, mueven o restauran archivos (`rm`, `mv`, `git checkout`, `git restore`) o nombran `src/main`. Deja `Bash` para
el resto (por ejemplo, `mvn test`).

Las negaciones por patrón se evaden (`python -c`, `find -delete`, un script): **lo que cuenta es la detección**. El
servidor guarda la huella del dominio (`.oop-protocol/tree.json`) después de cada escritura y, si el árbol cambió por
fuera, cada operación trae la señal `OUT_OF_CHANNEL` y `validateSession` no cierra (D-167). Reconcilia el humano:

```
java -jar oopprotocol.jar accept-tree --workspace <ruta>
```

La variante **estricta** es la del laboratorio (`lab/sandbox/.claude/settings.json`): niega `Bash` entero. En Claude
Code una negación gana sobre un permiso, así que no se puede negar `Bash` y a la vez permitir `Bash(mvn test:*)`: en el
laboratorio los tests del proyecto los corre el experimentador.
