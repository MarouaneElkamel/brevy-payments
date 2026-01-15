#!/bin/bash

# View logs for Brevy Payment services
# Usage: 
#   ./logs.sh              - View all logs
#   ./logs.sh payment-agent - View specific service logs
#   ./logs.sh kafka        - View Kafka logs
#   ./logs.sh postgresql   - View PostgreSQL logs

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [ -z "$1" ]; then
    echo "📋 Viewing all service logs (Ctrl+C to exit)..."
    echo ""
    docker compose -f docker-compose-full.yml logs -f
else
    echo "📋 Viewing $1 logs (Ctrl+C to exit)..."
    echo ""
    docker compose -f docker-compose-full.yml logs -f "$1"
fi
