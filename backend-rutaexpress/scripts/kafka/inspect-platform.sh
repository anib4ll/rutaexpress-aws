#!/usr/bin/env bash
set -euo pipefail

BOOTSTRAP_SERVERS="${KAFKA_BOOTSTRAP_SERVERS:-kafka:29092,kafka-2:29092}"

echo "=== Brokers y topicos ==="
kafka-topics --bootstrap-server "$BOOTSTRAP_SERVERS" --describe

echo "=== Configuracion del topico principal ==="
kafka-configs \
  --bootstrap-server "$BOOTSTRAP_SERVERS" \
  --describe \
  --entity-type topics \
  --entity-name rutaexpress.shipments.events.v1

echo "=== Configuracion de la DLT ==="
kafka-configs \
  --bootstrap-server "$BOOTSTRAP_SERVERS" \
  --describe \
  --entity-type topics \
  --entity-name rutaexpress.shipments.events.dlt.v1

echo "=== Consumer groups ==="
kafka-consumer-groups --bootstrap-server "$BOOTSTRAP_SERVERS" --list

for group in $(kafka-consumer-groups --bootstrap-server "$BOOTSTRAP_SERVERS" --list); do
  echo "--- ${group} ---"
  kafka-consumer-groups \
    --bootstrap-server "$BOOTSTRAP_SERVERS" \
    --describe \
    --group "$group" || true
done
