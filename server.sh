#!/bin/bash

# ============================================
# Script para gerenciar os servidores de dependência do app via Docker Compose:
#   - MySQL
#   - RabbitMQ
#
# Uso: ./server.sh [start|stop|restart]
#   start   -> sobe os serviços com docker compose up -d
#   stop    -> para os serviços, preservando os dados
#   restart -> remove containers e volumes e recria tudo do zero
# ============================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="$SCRIPT_DIR/.env"
COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"

if [ ! -f "$ENV_FILE" ]; then
    echo "Arquivo .env não encontrado em $SCRIPT_DIR"
    exit 1
fi

if [ ! -f "$COMPOSE_FILE" ]; then
    echo "Arquivo docker-compose.yml não encontrado em $SCRIPT_DIR"
    exit 1
fi

# Carrega o .env
set -a
source "$ENV_FILE"
set +a

CONTAINER_NAME="${CONTAINER_NAME:-mysql-container}"
MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:?Variável MYSQL_ROOT_PASSWORD não definida}"
MYSQL_USER="${MYSQL_USER:-erp}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:?Variável MYSQL_PASSWORD não definida}"

RABBITMQ_CONTAINER_NAME="${RABBITMQ_CONTAINER_NAME:-gzErp-rabbitmq}"
RABBITMQ_DEFAULT_USER="${RABBITMQ_DEFAULT_USER:?Variável RABBITMQ_DEFAULT_USER não definida}"
RABBITMQ_DEFAULT_PASS="${RABBITMQ_DEFAULT_PASS:?Variável RABBITMQ_DEFAULT_PASS não definida}"

# Executa o compose sempre a partir do diretório do projeto
compose() {
    (cd "$SCRIPT_DIR" && docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" "$@")
}

container_exists() {
    local name="$1"
    docker ps -a --filter "name=^${name}$" --format '{{.Names}}' | grep -q "^${name}$"
}

container_running() {
    local name="$1"
    docker ps --filter "name=^${name}$" --format '{{.Names}}' | grep -q "^${name}$"
}

is_compose_managed() {
    local name="$1"
    local project
    project=$(docker inspect --format '{{ index .Config.Labels "com.docker.compose.project" }}' "$name" 2>/dev/null || true)
    [ -n "$project" ]
}

# Falha com instrução clara quando ainda existem containers criados pelo
# antigo database.sh/server.sh baseado em docker run.
check_legacy_containers() {
    local name
    for name in "$CONTAINER_NAME" "$RABBITMQ_CONTAINER_NAME"; do
        if container_exists "$name" && ! is_compose_managed "$name"; then
            echo "ERRO: o container '$name' existe e não foi criado pelo Docker Compose." >&2
            echo ">>> Rode ./server.sh restart para removê-lo e recriar tudo do zero." >&2
            echo ">>> Atenção: o restart apaga os volumes locais." >&2
            exit 1
        fi
    done
}

# Remove um container legado e seus volumes (usado apenas no restart)
remove_legacy_container() {
    local name="$1"

    if ! container_exists "$name"; then
        return 0
    fi

    if is_compose_managed "$name"; then
        return 0
    fi

    local volumes
    volumes=$(docker inspect --format='{{range .Mounts}}{{if .Name}}{{.Name}}{{"\n"}}{{end}}{{end}}' "$name" 2>/dev/null | grep -v '^$' || true)

    if container_running "$name"; then
        docker stop "$name" >/dev/null
    fi
    docker rm -f "$name" >/dev/null
    echo ">>> Container legado '$name' removido."

    if [ -n "$volumes" ]; then
        while IFS= read -r vol; do
            echo ">>> Removendo volume legado '$vol'..."
            docker volume rm "$vol" >/dev/null 2>&1 || echo ">>> Aviso: volume '$vol' não pôde ser removido."
        done <<< "$volumes"
    fi
}

# Concede privilégios globais ao usuário da aplicação
grant_permissions() {
    echo ">>> Concedendo permissões ao usuário '$MYSQL_USER'..."

    local sql
    sql="CREATE USER IF NOT EXISTS '$MYSQL_USER'@'%' IDENTIFIED BY '$MYSQL_PASSWORD';
GRANT ALL PRIVILEGES ON *.* TO '$MYSQL_USER'@'%';
FLUSH PRIVILEGES;"

    local attempt ok=false
    for attempt in {1..60}; do
        if printf '%s\n' "$sql" | docker exec -i -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" \
            "$CONTAINER_NAME" mysql -h 127.0.0.1 -uroot >/dev/null 2>&1; then
            ok=true
            break
        fi
        if ! container_running "$CONTAINER_NAME"; then
            echo "ERRO: o container '$CONTAINER_NAME' parou durante a inicialização." >&2
            docker logs "$CONTAINER_NAME" --tail 20 >&2
            exit 1
        fi
        echo "Aguardando MySQL iniciar... (tentativa $attempt)"
        sleep 2
    done

    if [ "$ok" != true ]; then
        echo "ERRO: não foi possível conceder permissões em 120s." >&2
        echo ">>> Últimos logs do container:" >&2
        docker logs "$CONTAINER_NAME" --tail 20 >&2
        exit 1
    fi

    for attempt in {1..10}; do
        if docker exec -e MYSQL_PWD="$MYSQL_PASSWORD" "$CONTAINER_NAME" \
            mysql -h 127.0.0.1 -u"$MYSQL_USER" -e 'SELECT 1' >/dev/null 2>&1; then
            echo ">>> Permissões concedidas (login de '$MYSQL_USER' validado)."
            return 0
        fi
        sleep 2
    done

    echo "ERRO: usuário '$MYSQL_USER' não consegue autenticar no banco." >&2
    echo ">>> Últimos logs do container:" >&2
    docker logs "$CONTAINER_NAME" --tail 20 >&2
    exit 1
}

wait_rabbit() {
    echo ">>> Aguardando RabbitMQ iniciar..."
    local attempt
    for attempt in {1..60}; do
        if docker exec "$RABBITMQ_CONTAINER_NAME" \
            rabbitmq-diagnostics -q ping >/dev/null 2>&1; then
            echo ">>> RabbitMQ pronto (usuário: $RABBITMQ_DEFAULT_USER)."
            return 0
        fi
        if ! container_running "$RABBITMQ_CONTAINER_NAME"; then
            echo "ERRO: o container '$RABBITMQ_CONTAINER_NAME' parou durante a inicialização." >&2
            docker logs "$RABBITMQ_CONTAINER_NAME" --tail 20 >&2
            exit 1
        fi
        echo "Aguardando RabbitMQ iniciar... (tentativa $attempt)"
        sleep 2
    done

    echo "ERRO: RabbitMQ não respondeu em 120s." >&2
    echo ">>> Últimos logs do container:" >&2
    docker logs "$RABBITMQ_CONTAINER_NAME" --tail 20 >&2
    exit 1
}

start_servers() {
    check_legacy_containers

    echo "### Iniciando MySQL e RabbitMQ via Docker Compose ###"
    compose up -d

    grant_permissions
    wait_rabbit

    echo ">>> Servidores prontos."
}

stop_servers() {
    echo "### Parando os servidores ###"
    compose stop
    echo ">>> Servidores parados. Os volumes foram preservados."
}

restart_servers() {
    echo "### Reiniciando os servidores do zero ###"

    # Migra containers criados pelo modelo antigo (docker run), se existirem
    remove_legacy_container "$CONTAINER_NAME"
    remove_legacy_container "$RABBITMQ_CONTAINER_NAME"

    compose down -v --remove-orphans || true
    start_servers
}

case "${1:-}" in
    start)
        start_servers
        ;;

    stop)
        stop_servers
        ;;

    restart)
        restart_servers
        ;;

    *)
        echo "Uso: $0 [start|stop|restart]"
        exit 1
        ;;
esac
