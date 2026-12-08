#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

tag="${1:?uso: deploy/aws/deploy.sh <tag-da-imagem>}"
source /etc/spbemestar.env

set_env() {
    KEY="$1" VALUE="$2" awk '
        BEGIN { key = ENVIRON["KEY"]; value = ENVIRON["VALUE"] }
        index($0, key "=") == 1 { print key "=" value; done = 1; next }
        { print }
        END { if (!done) print key "=" value }
    ' .env > .env.tmp
    cat .env.tmp > .env
    rm -f .env.tmp
}

if [ ! -e .env ]; then
    ./init-env.sh "$DOMAIN" "$ACME_EMAIL" "$PRIVACY_CONTROLLER"
fi

set_env COMPOSE_FILE "docker-compose.yml:docker-compose.aws.yml"
set_env DOMAIN "$DOMAIN"
set_env API_IMAGE "$REGISTRY/$API_REPOSITORY:$tag"
set_env WORKER_IMAGE "$REGISTRY/$WORKER_REPOSITORY:$tag"
if ! grep -q '^RESTIC_REPOSITORY=.' .env; then
    set_env RESTIC_REPOSITORY "s3:s3.$AWS_REGION.amazonaws.com/$DATA_BUCKET/restic"
fi
if ! grep -q '^ALERT_EMAIL=.' .env; then
    set_env ALERT_EMAIL "$ACME_EMAIL"
fi

aws ssm get-parameters-by-path --region "$AWS_REGION" --path /spbemestar/ --with-decryption \
    --query 'Parameters[].[Name,Value]' --output text |
    while IFS=$'\t' read -r name value; do
        key="${name##*/}"
        if [[ "$key" =~ ^[A-Z0-9_]+$ ]]; then
            set_env "$key" "$value"
            echo "segredo $key lido do Parameter Store"
        fi
    done

mkdir -p models
aws s3 sync --region "$AWS_REGION" --only-show-errors --exclude '*' --include '*.onnx' \
    "s3://$DATA_BUCKET/models/" models/
chmod 644 models/*.onnx 2>/dev/null || echo "sem modelo em s3://$DATA_BUCKET/models/: o worker fica esperando o classifier.onnx"

aws ecr get-login-password --region "$AWS_REGION" |
    docker login --username AWS --password-stdin "$REGISTRY" > /dev/null
docker compose pull --quiet api worker
docker compose up -d --no-build --remove-orphans

deadline=$((SECONDS + 300))
until [ "$(docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q api)")" = healthy ]; do
    if [ "$SECONDS" -ge "$deadline" ]; then
        echo "a API não ficou saudável em 5 minutos" >&2
        docker compose ps >&2
        docker compose logs --tail 80 api >&2
        exit 1
    fi
    sleep 5
done

cat > /etc/cron.d/spbemestar <<EOF
30 3 * * * root $PWD/backup.sh >> /var/log/spbemestar-backup.log 2>&1
* * * * * root $PWD/monitor.sh >> /var/log/spbemestar-monitor.log 2>&1
EOF

docker image prune -af --filter until=168h > /dev/null
docker compose ps
echo "deploy de $tag concluído: https://$DOMAIN"
