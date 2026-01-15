#!/bin/bash

# Stop all Brevy Payment services (Kafka + PostgreSQL + Payment Agent)
# Usage: ./stop-all.sh [--volumes]

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "🛑 Stopping Brevy Payment Services..."
echo ""

if [ "$1" == "--volumes" ]; then
    echo "⚠️  Removing volumes (this will delete all data)..."
    docker compose -f docker-compose-full.yml down -v
else
    docker compose -f docker-compose-full.yml down
fi

echo ""
echo "✅ All services stopped!"
echo ""
echo "To remove volumes (delete all data): ./stop-all.sh --volumes"
echo "To start services again: ./start-all.sh"
echo ""
