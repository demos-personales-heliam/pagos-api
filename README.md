# pagos-api

Provider de la demo de contract testing: API de pagos en Java con Quarkus. Implementa el contrato que declara en
`src/main/resources/application.properties` (`contrato.version`) y lo informa en cada respuesta con el header
`X-Contract-Version`.

## Pipeline del provider (`.github/workflows/pipeline.yml`)

| Cuándo | Job | Qué hace |
| --- | --- | --- |
| Pull request y main | 1. Verificación del provider | Compila y corre las pruebas unitarias; exige que la versión declarada esté aprobada; levanta la API; revisa el header de versión; genera los esquemas desde el OpenAPI de esa versión; corre Karate; calcula la cobertura del contrato; prueba de cumplimiento con Microcks; registra el resultado |
| Solo main | 2. Despliegue en QA | can-i-deploy: los consumers que están en QA probaron contra una versión compatible |
| Solo main | 3. Prueba de integración | Con cada consumer que está en QA, tal como está desplegado, contra este build (componentes reales) |
| Solo main | 4. Despliegue en Producción | Espera aprobación; can-i-deploy: mismo build que en QA, integración aprobada y consumers compatibles |

## Pruebas

- `karate/pagos-api.feature`: una sola suite. Los escenarios con `@operacion` y `@respuesta` son además la
  verificación del provider: comparan la respuesta completa con el esquema del contrato (`match response == esquemas.Pago`)
  y permiten calcular la cobertura. Los escenarios `@componente` prueban lo que el contrato no expresa.
- `src/test/java`: pruebas unitarias.

## Ramas para la demo

| Rama | Qué cambia | Resultado esperado |
| --- | --- | --- |
| `feature/canal-2.1.0` | Implementa 2.1.0 (campo `canal`) | Pasa cuando el contrato 2.1.0 ya está aprobado. Antes, falla porque declara un contrato sin aprobar |
| `defecto/monto-texto` | Envía el monto como texto | Falla la verificación del provider: `$.monto · not a number`. La regla de negocio sigue pasando |

## Correr en local

```bash
mvn package
java -jar target/quarkus-app/quarkus-run.jar     # http://localhost:8080/pagos/pag-001
```
