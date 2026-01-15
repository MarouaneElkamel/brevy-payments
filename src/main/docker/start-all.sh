#!/bin/bash

# Start all Brevy Payment services (Kafka + PostgreSQL + Payment Agent)
# Usage: ./start-all.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "🚀 Starting Brevy Payment Services..."
echo ""

# Check if .env file exists
if [ ! -f .env ]; then
    echo "⚠️  WARNING: .env file not found!"
    echo "Please create a .env file with the following variables:"
    echo "  - ANTHROPIC_API_KEY"
    echo "  - MCP_SERVER_URL"
    echo ""
    echo "Example:"
    echo "  ANTHROPIC_API_KEY=sk-ant-..."
    echo "  MCP_SERVER_URL=http://localhost:3000"
    echo ""
    read -p "Do you want to continue anyway? (y/N) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# Build Backend Application image
echo "📦 Building Backend Application image..."
cd ../../..
echo "   Running: ./mvnw -ntp -DskipTests -Dmodernizer.skip=true package jib:dockerBuild"
./mvnw -ntp -DskipTests -Dmodernizer.skip=true package jib:dockerBuild
cd "$SCRIPT_DIR"

# Check if Payment Agent image needs to be built
echo ""
echo "📦 Checking Payment Agent image..."
cd "../../../Brevy Agent"
if ! docker images | grep -q brevy-payment-agent; then
    echo "🔨 Building Payment Agent image..."
    docker build -t brevy-payment-agent .
fi
cd "$SCRIPT_DIR"

echo ""
echo "🐳 Starting Docker Compose services..."
docker compose -f docker-compose-full.yml up -d

echo ""
echo "⏳ Waiting for services to be ready..."
echo ""

# Wait for PostgreSQL
echo "🐘 Waiting for PostgreSQL..."
timeout=30
elapsed=0
while [ $elapsed -lt $timeout ]; do
    if docker compose -f docker-compose-full.yml ps postgresql | grep -q "healthy"; then
        echo "✅ PostgreSQL is ready!"
        break
    fi
    sleep 1
    elapsed=$((elapsed + 1))
done

# Wait for Kafka using our custom script
./wait-for-kafka.sh 60

# Wait for Backend App
echo ""
echo "🚀 Waiting for Backend Application..."
timeout=120
elapsed=0
while [ $elapsed -lt $timeout ]; do
    if docker compose -f docker-compose-full.yml ps app | grep -q "healthy"; then
        echo "✅ Backend Application is ready!"
        break
    fi
    if [ $((elapsed % 10)) -eq 0 ]; then
        echo "   Still waiting... (${elapsed}s elapsed)"
    fi
    sleep 2
    elapsed=$((elapsed + 2))
done

echo ""
echo "📊 Service Status:"
docker compose -f docker-compose-full.yml ps

echo ""
echo "✅ All services started!"
echo ""
echo "📝 Useful commands:"
echo "  View logs:        docker compose -f docker-compose-full.yml logs -f"
echo "  Stop services:    docker compose -f docker-compose-full.yml down"
echo "  Restart service:  docker compose -f docker-compose-full.yml restart payment-agent"
echo ""
echo "🌐 Service URLs:"
echo "  Backend App:  http://localhost:8080"
echo "  API Docs:     http://localhost:8080/admin/docs"
echo "  Health:       http://localhost:8080/management/health"
echo "  Kafka:        localhost:9092"
echo "  PostgreSQL:   localhost:5432"
echo ""
