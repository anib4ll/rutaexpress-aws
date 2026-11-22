#!/usr/bin/env bash
set -euo pipefail

BOOTSTRAP_SERVERS="${KAFKA_BOOTSTRAP_SERVERS:-kafka:29092,kafka-2:29092}"

create_and_configure_topic() {
  local topic_name="$1"
  local retention_ms="$2"

  kafka-topics \
    --bootstrap-server "$BOOTSTRAP_SERVERS" \
    --create \
    --if-not-exists \
    --topic "$topic_name" \
    --partitions 3 \
    --replication-factor 2

  kafka-configs \
    --bootstrap-server "$BOOTSTRAP_SERVERS" \
    --alter \
    --entity-type topics \
    --entity-name "$topic_name" \
    --add-config "retention.ms=${retention_ms},cleanup.policy=delete,min.insync.replicas=1"
}

create_and_configure_topic "rutaexpress.shipments.events.v1" "604800000"
create_and_configure_topic "rutaexpress.shipments.events.dlt.v1" "1209600000"

echo "Topicos Kafka de RutaExpress creados y configurados:"
kafka-topics --bootstrap-server "$BOOTSTRAP_SERVERS" --list
