#!/bin/bash

# Rebuild and restart the backend application
# Usage: ./rebuild-backend.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "🔨 Rebuilding Backend Application..."
echo ""

# Go to project root
cd ../../..

# Build the Docker image using Jib
echo "📦 Building Docker image with Jib..."
./mvnw -ntp clean package -DskipTests -Dmodernizer.skip=true jib:dockerBuild

echo ""
echo "🔄 Restarting backend service..."
cd "$SCRIPT_DIR"
docker compose -f docker-compose-full.yml up -d --no-deps app

echo ""
echo "⏳ Waiting for backend to be healthy..."
sleep 5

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
echo "📊 Backend Status:"
docker compose -f docker-compose-full.yml ps app

echo ""
echo "📝 View logs:"
echo "  docker compose -f docker-compose-full.yml logs -f app"
echo ""
echo "🌐 Backend URL: http://localhost:8080"
echo ""
