#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [ $# -lt 2 ]; then
    echo "Uso: ./init-env.sh dominio e-mail-de-contato [\"Nome do órgão\"]" >&2
    exit 1
fi
if [ -e .env ]; then
    echo "deploy/.env já existe; apague-o antes se quiser gerar outro (os segredos atuais deixam de valer)." >&2
    exit 1
fi
command -v openssl >/dev/null || { echo "Instale o openssl." >&2; exit 1; }

domain="$1"; contact="$2"; controller="${3:-}"
secret() { openssl rand -base64 48 | tr -d '\n'; }
password() { openssl rand -base64 24 | tr -d '/+=\n' | cut -c1-24; }

umask 077 # só o dono lê o .env
sed -e "s|^DOMAIN=.*|DOMAIN=$domain|" \
    -e "s|^ACME_EMAIL=.*|ACME_EMAIL=$contact|" \
    -e "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(password)|" \
    -e "s|^RABBITMQ_PASSWORD=.*|RABBITMQ_PASSWORD=$(password)|" \
    -e "s|^MONGO_PASSWORD=.*|MONGO_PASSWORD=$(password)|" \
    -e "s|^REDIS_PASSWORD=.*|REDIS_PASSWORD=$(password)|" \
    -e "s|^JWT_SECRET=.*|JWT_SECRET=$(secret)|" \
    -e "s|^REPORTER_HASH=.*|REPORTER_HASH=$(secret)|" \
    -e "s|^PRIVACY_CONTROLLER=.*|PRIVACY_CONTROLLER=$controller|" \
    -e "s|^PRIVACY_CONTACT=.*|PRIVACY_CONTACT=$contact|" \
    -e "s|^METRICS_PASSWORD=.*|METRICS_PASSWORD=$(password)|" \
    -e "s|^CLASSIFIER_API_PASSWORD=.*|CLASSIFIER_API_PASSWORD=$(password)|" \
    -e "s|^RESTIC_PASSWORD=.*|RESTIC_PASSWORD=$(password)$(password)|" \
    .env.example > .env

echo "deploy/.env criado."
echo "Antes de subir, preencha BREVO_API_KEY e MAIL_FROM no deploy/.env: é por eles que o código sai."
echo "Guarde a RESTIC_PASSWORD do deploy/.env num gerenciador de senhas, fora deste servidor: sem ela, o backup externo não abre."
