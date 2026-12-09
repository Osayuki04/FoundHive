#!/usr/bin/env bash
# Lesson 20: update the server to a new version. Run on the server:  ./deploy.sh 0.20.0
# Flyway (lesson 2) updates the database tables by itself when the new version starts.
set -euo pipefail
cd "$(dirname "$0")"
version="${1:-latest}"

./backup.sh                                              # 1. a backup first, always
sed -i "s/^APP_VERSION=.*/APP_VERSION=$version/" .env    # 2. which version to run
docker compose pull app1 app2                            # 3. download the new image
# 4. Restart one copy at a time, so the other keeps answering ("rolling" update). Caddy only sends
#    visitors to a copy once its readiness check says yes.
docker compose up -d --no-deps app1
sleep 60
docker compose up -d --no-deps app2
docker compose ps
