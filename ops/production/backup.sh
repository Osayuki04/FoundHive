#!/usr/bin/env bash
# Lesson 20: a copy of the database every night, kept for 14 days.
# On the server, run "crontab -e" and add this line to run it at 3:30 am:
#   30 3 * * * /home/deploy/foundhive/backup.sh >> /home/deploy/foundhive/backup.log 2>&1
#
# A backup on the same server dies with the server. Copy the folder somewhere else too (rclone to
# a storage bucket is a common choice), and try a restore now and then: an untested backup is a hope.
set -euo pipefail
cd "$(dirname "$0")"
# Read the two values we need from .env (not "source .env": it has a < in MAIL_FROM, which bash
# would take as a command).
POSTGRES_USER=$(grep '^POSTGRES_USER=' .env | cut -d= -f2-)
POSTGRES_DB=$(grep '^POSTGRES_DB=' .env | cut -d= -f2-)

mkdir -p backups
file="backups/foundhive-$(date +%Y-%m-%d-%H%M).sql.gz"

# pg_dump writes the whole database as SQL. It runs inside the postgres container, so no password
# leaves the server and nothing needs installing.
docker compose exec -T postgres pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" --no-owner | gzip > "$file"
echo "$(date): saved $file ($(du -h "$file" | cut -f1))"

# Photos: one copy a week is enough for most institutions (Sundays).
if [ "$(date +%u)" = "7" ]; then
  docker run --rm -v foundhive-prod_photo-data:/data:ro -v "$PWD/backups":/out alpine:3.22 \
    tar czf "/out/photos-$(date +%Y-%m-%d).tar.gz" -C /data .
fi

# Delete backups older than 14 days.
find backups -name '*.gz' -mtime +14 -delete
