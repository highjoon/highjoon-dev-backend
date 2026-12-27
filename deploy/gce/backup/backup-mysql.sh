#!/usr/bin/env bash
set -euo pipefail

ENV_FILE="${ENV_FILE:-/opt/highjoon-dev-infra/backup/backup.env}"
RETENTION_DAYS=7
GCS_API="https://storage.googleapis.com"
TOKEN_URL="http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token"

set -a
. "$ENV_FILE"
set +a
: "${BACKUP_GCS_BUCKET:?}" "${MYSQL_USER:?}" "${MYSQL_PASSWORD:?}"

key="highjoon_dev-$(date -u +%Y%m%d-%H%M%S).sql.gz"
tmp=$(mktemp /var/tmp/highjoon_dev-XXXXXX.sql.gz)
trap 'rm -f "$tmp"' EXIT

docker exec -e MYSQL_PWD="$MYSQL_PASSWORD" highjoon-dev-mysql \
    mysqldump -u"$MYSQL_USER" --single-transaction --no-tablespaces \
    --default-character-set=utf8mb4 highjoon_dev | gzip -c >"$tmp"

gzip -t "$tmp"
zcat "$tmp" | tail -n 1 | grep -q '^-- Dump completed'

token=$(curl -fsS -H 'Metadata-Flavor: Google' "$TOKEN_URL" |
    python3 -c 'import json, sys; print(json.load(sys.stdin)["access_token"])')

gcs() {
    curl -sS --max-time 300 -H @<(printf 'Authorization: Bearer %s\n' "$token") "$@"
}

status=$(gcs -o /dev/null -w '%{http_code}' -X POST \
    -H 'Content-Type: application/gzip' --data-binary @"$tmp" \
    "${GCS_API}/upload/storage/v1/b/${BACKUP_GCS_BUCKET}/o?uploadType=media&name=${key}")
if [ "$status" != 200 ]; then
    echo "업로드 실패: HTTP ${status}" >&2
    exit 1
fi
echo "업로드 완료: ${key}"

cutoff=$(date -u -d "$((RETENTION_DAYS - 1)) days ago" +%Y%m%d)
gcs -f "${GCS_API}/storage/v1/b/${BACKUP_GCS_BUCKET}/o?prefix=highjoon_dev-&fields=items/name" |
    python3 -c 'import json, sys; [print(item["name"]) for item in json.load(sys.stdin).get("items", [])]' |
    { grep -E '^highjoon_dev-[0-9]{8}-[0-9]{6}\.sql\.gz$' || true; } |
    while read -r old; do
        day=${old#highjoon_dev-}
        day=${day%%-*}
        if [ "$day" -lt "$cutoff" ]; then
            gcs -f -o /dev/null -X DELETE "${GCS_API}/storage/v1/b/${BACKUP_GCS_BUCKET}/o/${old}"
            echo "삭제: ${old}"
        fi
    done
