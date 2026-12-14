# TYPE_DISPATCH/quita-un-metodo-con-la-cadena-como-deuda

D-145: `Club` trae de antes una cadena sobre `Nivel`, un enum con datos al que `replaceTypeCodeWithState` no aplica. En ese caso el `required` de la deuda lo dice y ofrece `escalate`.

1. `removeMethod` de `invitar`, que no tiene emisores, se aplica. La deuda previa de `DISCRIMINATOR_CHAIN` se tolera y viaja como señal.
2. `validateSession` no tolera nada: rechaza la cadena que queda en `cobrar`.
