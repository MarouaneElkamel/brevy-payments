#!/bin/bash

# Wait for Kafka to be ready
# Usage: ./wait-for-kafka.sh [max_wait_seconds]

set -e

MAX_WAIT=${1:-60}
KAFKA_HOST=${2:-localhost}
KAFKA_PORT=${3:-9092}

echo "⏳ Waiting for Kafka at ${KAFKA_HOST}:${KAFKA_PORT} (max ${MAX_WAIT}s)..."

start_time=$(date +%s)

while true; do
    current_time=$(date +%s)
    elapsed=$((current_time - start_time))
    
    if [ $elapsed -ge $MAX_WAIT ]; then
        echo "❌ Timeout: Kafka did not become ready within ${MAX_WAIT} seconds"
        exit 1
    fi
    
    # Try to connect to Kafka port
    if timeout 2 bash -c "cat < /dev/null > /dev/tcp/${KAFKA_HOST}/${KAFKA_PORT}" 2>/dev/null; then
        echo "✅ Kafka is ready! (took ${elapsed}s)"
        exit 0
    fi
    
    echo "   Still waiting... (${elapsed}s elapsed)"
    sleep 2
done
