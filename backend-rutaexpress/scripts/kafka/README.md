# Operaciones reproducibles de Kafka

Los scripts se ejecutan dentro de un contenedor Kafka, por lo que no requieren
instalar herramientas Kafka en Windows.

## Crear o actualizar los topicos

Docker Compose ejecuta automaticamente `init-topics.sh` mediante el servicio
`kafka-init`. Para repetir la operacion:

```powershell
docker compose run --rm kafka-init
```

## Inspeccionar topicos, configuraciones y consumer groups

```powershell
docker compose run --rm --entrypoint /bin/bash kafka-init /scripts/inspect-platform.sh
```

## Interfaces de administracion

- Kafka UI: `http://localhost:8085`
- Kafka Admin REST: `http://localhost:8091/api/kafka-admin`
