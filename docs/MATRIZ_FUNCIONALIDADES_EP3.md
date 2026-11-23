# Matriz de funcionalidades — RutaExpress EP3

Esta matriz sistematiza el alcance comprometido para la Evaluación Parcial N.° 3. Una funcionalidad se considera implementada únicamente cuando está operativa y posee evidencia verificable en el repositorio o mediante una prueba reproducible.

| ID | Funcionalidad del alcance | Estado | Componente responsable | Evidencia verificable |
|---|---|---|---|---|
| F01 | Autenticación del usuario con Microsoft Entra ID | Implementada | Frontend Angular / Entra ID | `frontend-rutaexpress/src/app/app.config.ts` y flujo de login operativo |
| F02 | Protección de la vista de gestión de envíos | Implementada | Frontend Angular | `frontend-rutaexpress/src/app/app.routes.ts`, uso de `MsalGuard` |
| F03 | Validación del JWT en el backend | Implementada | BFF / Shipments | Clases `SecurityConfig.java`; solicitudes sin autorización son rechazadas |
| F04 | Crear un envío y generar código de seguimiento | Implementada | Shipments / PostgreSQL | `POST /api/shipments`; registro visible en la tabla `shipments` |
| F05 | Listar envíos asociados al usuario autenticado | Implementada | Angular / BFF / Shipments | `GET /api/shipments` y listado funcional en la aplicación |
| F06 | Buscar un envío mediante su código | Implementada | Angular / Shipments | Búsqueda funcional por código `RTX-*` en la vista de envíos |
| F07 | Actualizar el estado de un envío | Implementada | BFF / Shipments | `PATCH /api/shipments/{id}/status`; persistencia comprobada en PostgreSQL |
| F08 | Persistir los envíos después de reiniciar contenedores | Implementada | PostgreSQL / Docker | Volumen `postgres_data` en `docker-compose.yml`; consulta SQL posterior al reinicio |
| F09 | Publicar un evento al crear un envío | Implementada | Shipments | `ShipmentEventPublisher.java`; evento `SHIPMENT_CREATED`; commit `54f76df` |
| F10 | Publicar un evento al cambiar el estado | Implementada | Shipments | `ShipmentEventPublisher.java`; evento `SHIPMENT_STATUS_CHANGED`; commit `54f76df` |
| F11 | Consumir eventos de notificación de forma asíncrona | Implementada | Notifications | `ShipmentEventConsumer.java` con `@RabbitListener`; logs de ambos eventos |
| F12 | Declarar Queue, Exchange y Binding durables | Implementada | Shipments / Notifications | `RabbitMessagingConfig.java` y `RabbitTopology.java`; recursos visibles en RabbitMQ Management |
| F13 | Confirmar mensajes mediante ACK explícito | Implementada | Notifications | `basicAck` en `ShipmentEventConsumer.java`; cola con `0 unacknowledged` |
| F14 | Reintentar temporalmente una notificación fallida | Implementada | Notifications | `RetryTemplate`, tres intentos y backoff progresivo; commit `0fcf759` |
| F15 | Rechazar con NACK un evento que agotó sus reintentos | Implementada | Notifications | `basicNack(..., false, false)` y log `Reintentos agotados` |
| F16 | Enviar mensajes fallidos a una DLQ durable | Implementada | RabbitMQ / Notifications | `rutaexpress.shipments.dlx`, `rutaexpress.notifications.dlq` y evidencia de un mensaje en DLQ |
| F17 | Crear colas, exchanges y bindings mediante una API REST | Implementada | Rabbit Admin | `POST /api/rabbit-admin/queues`, `/exchanges` y `/bindings`; `RabbitAdminService.java`; commit `f4b6ce3` |
| F18 | Consultar y eliminar recursos RabbitMQ mediante API REST | Implementada | Rabbit Admin | `GET /queues/{name}` y `DELETE` de queue, exchange y binding con respuesta `deleted=true` |
| F19 | Validar parámetros antes de administrar recursos | Implementada | Rabbit Admin | DTO con Bean Validation y respuesta HTTP 400 ante nombre inválido |
| F20 | Ejecutar el sistema completo mediante contenedores conectados | Implementada | Docker Compose | `docker compose ps`: database, rabbitmq, shipments, notifications, rabbit-admin, bff y frontend |

## Resultado de implementación

- Funcionalidades definidas: **20**
- Funcionalidades implementadas y operativas: **20**
- Funcionalidades parciales: **0**
- Funcionalidades no implementadas: **0**
- Grado de implementación: **20 / 20 × 100 = 100 %**

## Commits principales

| Commit | Evidencia |
|---|---|
| `d50d783` | Corrección del microservicio de envíos y despliegue HTTPS de la evaluación anterior |
| `54f76df` | Integración inicial de RabbitMQ, productor y consumidor de notificaciones |
| `0fcf759` | Retry, ACK/NACK, DLX y DLQ |
| `f4b6ce3` | Microservicio Rabbit Admin con API REST, servicio dedicado y validaciones |

## Pruebas reproducibles principales

1. Crear un envío y cambiar su estado desde Angular.
2. Verificar `SHIPMENT_CREATED` y `SHIPMENT_STATUS_CHANGED` en los logs de Notifications.
3. Comprobar contadores de la cola con `rabbitmqctl list_queues`.
4. Activar el fallo controlado y comprobar tres intentos, NACK y mensaje en DLQ.
5. Crear, consultar y eliminar recursos mediante la API de Rabbit Admin.
6. Reiniciar los contenedores y consultar PostgreSQL para comprobar persistencia.
