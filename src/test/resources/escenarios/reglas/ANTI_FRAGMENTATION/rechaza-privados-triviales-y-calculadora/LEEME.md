# ANTI_FRAGMENTATION/rechaza-privados-triviales-y-calculadora

Escenario de la Fase 4 (no sale de una corrida del laboratorio):

1. `Caja` ya tiene dos privados de una línea usados una vez; se le agrega un tercero (`conRecargo`) que
   nadie usa todavía → se aplica (un privado sin uso no reparte nada);
2. `cobrarConRecargo` lo usa: tres privados triviales usados una vez superan el máximo (2) →
   se aplica con `ANTI_FRAGMENTATION` (`TRIVIAL_PRIVATE_METHODS`, E-013) en `signals[]` como revisión
   humana: desde D-071 (provisoria) no bloquea, porque un Composed Method tiene la misma forma;
3. una clase nueva `Calculadora` sin estado cuyo mensaje recibe todo como valores sueltos →
   `ANTI_FRAGMENTATION` (`STATELESS_CONCEPT`).
