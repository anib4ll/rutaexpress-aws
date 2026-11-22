# Kafka Admin

Microservicio REST dedicado a administrar la infraestructura Kafka de
RutaExpress. Se conecta a los brokers mediante `AdminClient`; no contiene
logica de negocio de encomiendas.

## Endpoints

| Metodo | Ruta | Operacion |
|---|---|---|
| GET | `/api/kafka-admin/topics` | Lista topicos |
| GET | `/api/kafka-admin/topics/{name}` | Describe un topico y su configuracion |
| POST | `/api/kafka-admin/topics` | Crea un topico |
| PATCH | `/api/kafka-admin/topics/{name}/config` | Modifica retencion, cleanup policy o min ISR |
| PATCH | `/api/kafka-admin/topics/{name}/partitions` | Aumenta particiones |
| DELETE | `/api/kafka-admin/topics/{name}` | Elimina un topico no interno |
| GET | `/api/kafka-admin/consumer-groups` | Lista consumer groups |
| GET | `/api/kafka-admin/consumer-groups/{groupId}` | Muestra offsets y lag |

## Crear un topico de prueba

```powershell
$body = @{
  name = "rutaexpress.test.events.v1"
  partitions = 3
  replicationFactor = 2
  retentionMs = 604800000
  cleanupPolicy = "delete"
  minInSyncReplicas = 1
} | ConvertTo-Json

Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8091/api/kafka-admin/topics" `
  -ContentType "application/json" `
  -Body $body
```

La API valida nombres, particiones, replicas, retencion y politicas antes de
enviar operaciones al cluster.
