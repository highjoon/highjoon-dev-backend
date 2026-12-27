#!/usr/bin/env bash
set -euo pipefail

: "${DB_HOST:?DB_HOST 필요}"
image="${1:?이미지 필요}"
shift

env_vars=(
    "SPRING_DATASOURCE_URL=jdbc:mysql://${DB_HOST}:3306/highjoon_dev"
    "SPRING_DATASOURCE_USERNAME=highjoon_dev"
    "LOGGING_STRUCTURED_FORMAT_CONSOLE=logstash"
    "LOGGING_STRUCTURED_JSON_RENAME_LEVEL=severity"
    "SPRING_LIFECYCLE_TIMEOUTPERSHUTDOWNPHASE=8s"
    "MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=health"
    "SPRING_FLYWAY_CONNECTRETRIES=12"
    "SPRING_FLYWAY_CONNECTRETRIESINTERVAL=10s"
)

gcloud run deploy highjoon-dev-backend \
    --project highjoon-dev \
    --region us-west1 \
    --image "$image" \
    --min-instances 0 \
    --max-instances 1 \
    --cpu 1 \
    --memory 1Gi \
    --cpu-boost \
    --network default \
    --subnet default \
    --allow-unauthenticated \
    --service-account highjoon-dev-api@highjoon-dev.iam.gserviceaccount.com \
    --set-env-vars "$(IFS=,; echo "${env_vars[*]}")" \
    --set-secrets SPRING_DATASOURCE_PASSWORD=highjoon-dev-db-password:latest \
    "$@"
