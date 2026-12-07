# Medición de negocio: PostgreSQL, React y Dynatrace

## Qué se implementó

El ejemplo usa el **porcentaje de avance de un proceso** como dato numérico controlado. Cada captura:

1. se valida entre `0.00` y `100.00`;
2. se inserta en `process_measurements` mediante una transacción;
3. se devuelve por la API como historial cronológico (máximo 50 puntos);
4. se dibuja en la pantalla de detalle mediante un SVG accesible; y
5. sólo después del commit se registra en Micrometer y en un log JSON estructurado.

```text
React -> POST /api/v1/processes/{id}/measurements -> Spring -> PostgreSQL
                                                        |
                                                        +-- AFTER_COMMIT
                                                            |- Micrometer
                                                            `- log JSON
                                                                 |
                                                              OneAgent
                                                                 |
                                                             Dynatrace
```

PostgreSQL es la fuente de verdad. Si Dynatrace no está disponible, guardar y consultar mediciones continúa funcionando.

## Contrato HTTP

Registrar una medición (requiere `ADMIN`, `OPERATOR` o `SUPERVISOR`, sesión y CSRF):

```http
POST /api/v1/processes/{processId}/measurements
Content-Type: application/json

{"value": 42.5}
```

Consultar la serie:

```http
GET /api/v1/processes/{processId}/measurements
```

Ejemplo de respuesta:

```json
[
  {
    "id": "3ffcced2-4de5-4d73-a2c1-1044f446ab16",
    "processId": "38adb0ec-2dc1-4428-ae91-edb1d097005c",
    "metric": "completion.percent",
    "value": 42.50,
    "unit": "percent",
    "recordedBy": "operator-a",
    "recordedAt": "2026-12-07T18:30:00Z"
  }
]
```

## Prompt para generar el componente gráfico

Este prompt se puede reutilizar para pedir el componente a un asistente de código:

> Crea para este proyecto React 19 + TypeScript un componente `ProcessMeasurementPanel` integrado en la pantalla de detalle del proceso. Debe consumir la API real `GET /api/v1/processes/{processId}/measurements` y permitir registrar un valor con `POST` al mismo endpoint usando el cliente existente y CSRF. El dato es `completion.percent`, entre 0 y 100, con hasta dos decimales. Representa como gráfica lineal los últimos 50 puntos en orden cronológico, sin agregar una librería de gráficas: usa SVG responsivo, ejes de 0/25/50/75/100, puntos con tooltip nativo y una lista textual oculta para lectores de pantalla. Incluye estados de carga, vacío, error, guardado y recarga; cancela la petición al desmontar; los auditores sólo pueden consultar. Reutiliza `Button`, `formatUtcDate`, colores y clases visuales existentes. Valida el payload recibido en el límite de la API y no uses mocks, datos sensibles ni IDs como dimensiones de telemetría.

## Activación con OneAgent

La dependencia `micrometer-registry-dynatrace` está incluida, pero el exportador queda desactivado localmente para evitar intentos de envío cuando OneAgent no existe. En el servidor monitorizado:

```bash
export DYNATRACE_METRICS_ENABLED=true
```

Cuando Spring Boot se ejecuta dentro de Docker, `localhost:14499` pertenece al contenedor y no al host. Configura Metrics API v2 en `deploy/.env` sin versionar el token:

```dotenv
DYNATRACE_METRICS_ENABLED=true
DYNATRACE_METRICS_URI=https://<environment-id>.live.dynatrace.com/api/v2/metrics/ingest
DYNATRACE_METRICS_API_TOKEN=<token-con-scope-metrics.ingest>
```

Después se reinicia **sólo la aplicación** mediante el procedimiento de despliegue autorizado. No se necesita guardar un token en la aplicación cuando el host usa el canal local de métricas de OneAgent. La clave configurada es:

```text
control.power.business.process.measurement
```

Sus únicas dimensiones propias son `metric=completion.percent` y `unit=percent`. `processId` se conserva únicamente en el log para investigación, evitando una dimensión de cardinalidad no acotada.

Dynatrace documenta la configuración del registro Micrometer y el canal local de OneAgent en [Send Micrometer metrics with the Dynatrace registry](https://docs.dynatrace.com/docs/ingest-from/extend-dynatrace-classic/extend-metrics/ingestion-methods/micrometer/dynatrace-registry-classic).

## Consultas y gráfico en Dynatrace

Tras confirmar que aparece la métrica en el selector, crear una sección DQL de tipo línea en un dashboard o notebook:

```dql
timeseries avance_promedio = avg(control.power.business.process.measurement),
  by:{metric, unit},
  filter:metric == "completion.percent"
```

Para encontrar los eventos correlacionables en logs:

```dql
fetch logs, from:-2h
| filter event.name == "business.measurement_recorded"
| fields timestamp, process.id, measurement.metric,
    measurement.value, measurement.unit, requestId
| sort timestamp desc
```

Si el procesador de logs deja el JSON completo dentro de `content`, primero se deben extraer sus campos con `jsonExtract content`; la sintaxis se documenta en [DQL extraction and parsing commands](https://docs.dynatrace.com/docs/platform/grail/dynatrace-query-language/commands/extraction-and-parsing-commands).

## Validación de extremo a extremo

1. Crear o abrir un proceso en la aplicación.
2. Registrar `10`, `45.5` y `80`; recargar y comprobar que la gráfica conserva los tres puntos.
3. Confirmar en PostgreSQL que existen tres filas para el proceso.
4. Buscar `business.measurement_recorded` en los logs y comprobar el `process.id`.
5. Con `DYNATRACE_METRICS_ENABLED=true`, comprobar que la métrica aparece en Dynatrace y ejecutar la consulta DQL.
6. Verificar que HTTP/JDBC y el log pertenecen al servicio `dt-control-power` instrumentado por OneAgent.

El código queda preparado para esta integración, pero no debe afirmarse que Dynatrace recibe la señal hasta completar los pasos 4 a 6 en el servidor real.
