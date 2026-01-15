#!/bin/bash

# Reset Kafka topic to clear old messages
# Usage: ./reset-kafka-topic.sh [topic-name]

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

TOPIC=${1:-payment-issues}

echo "🗑️  Resetting Kafka topic: $TOPIC"
echo ""

# Stop payment agent to avoid conflicts
echo "⏸️  Stopping payment agent..."
docker compose -f docker-compose-full.yml stop payment-agent

# Get into Kafka container and recreate topic
echo "🔄 Recreating topic..."
docker exec brevy-kafka sh -c "
  # Topic deletion not supported in KRaft mode easily
  # Instead, we'll produce a dummy message to advance offsets
  echo 'Topic reset requires Kafka admin tools not available in kafka-native image'
  echo 'Alternative: Stop all consumers and let messages age out, or restart Kafka'
"

echo ""
echo "📝 Solution: Restart Kafka to clear in-memory state"
echo "   This will clear the topic and force consumers to start fresh"
echo ""
read -p "Do you want to restart Kafka? (y/N) " -n 1 -r
echo

if [[ $REPLY =~ ^[Yy]$ ]]; then
    echo "🔄 Restarting Kafka..."
    docker compose -f docker-compose-full.yml restart kafka
    
    echo "⏳ Waiting for Kafka to be ready..."
    sleep 10
    ../wait-for-kafka.sh 60
fi

echo ""
echo "🚀 Starting payment agent..."
docker compose -f docker-compose-full.yml start payment-agent

echo ""
echo "✅ Done! Check logs:"
echo "   docker compose -f docker-compose-full.yml logs -f payment-agent"
echo ""
