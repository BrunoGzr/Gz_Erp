#!/usr/bin/env pwsh
# ============================================
# Script para gerenciar os servidores de dependência do app via Docker Compose:
#   - MySQL
#   - RabbitMQ
#
# Uso: .\server.ps1 [start|stop|restart]
#   start   -> sobe os serviços com docker compose up -d
#   stop    -> para os serviços, preservando os dados
#   restart -> remove containers e volumes e recria tudo do zero
# ============================================

$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$EnvFile = Join-Path $ScriptDir ".env"
$ComposeFile = Join-Path $ScriptDir "docker-compose.yml"

if (-not (Test-Path $EnvFile)) {
    Write-Host "Arquivo .env não encontrado em $ScriptDir" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path $ComposeFile)) {
    Write-Host "Arquivo docker-compose.yml não encontrado em $ScriptDir" -ForegroundColor Red
    exit 1
}

# Carrega o .env
Get-Content $EnvFile | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
        $key = $matches[1].Trim()
        $value = $matches[2].Trim()
        if ($value -match '^"(.+)"$' -or $value -match "^'(.+)'$") {
            $value = $matches[1]
        }
        Set-Item -Path "env:$key" -Value $value
    }
}

$ContainerName = if ($env:CONTAINER_NAME) { $env:CONTAINER_NAME } else { "mysql-container" }
$MysqlRootPassword = $env:MYSQL_ROOT_PASSWORD
$MysqlUser = if ($env:MYSQL_USER) { $env:MYSQL_USER } else { "erp" }
$MysqlPassword = $env:MYSQL_PASSWORD
$RabbitContainerName = if ($env:RABBITMQ_CONTAINER_NAME) { $env:RABBITMQ_CONTAINER_NAME } else { "gzErp-rabbitmq" }
$RabbitUser = $env:RABBITMQ_DEFAULT_USER

if (-not $MysqlRootPassword) { Write-Host "Falta MYSQL_ROOT_PASSWORD no .env" -ForegroundColor Red; exit 1 }
if (-not $MysqlPassword) { Write-Host "Falta MYSQL_PASSWORD no .env" -ForegroundColor Red; exit 1 }
if (-not $RabbitUser) { Write-Host "Falta RABBITMQ_DEFAULT_USER no .env" -ForegroundColor Red; exit 1 }
if (-not $env:RABBITMQ_DEFAULT_PASS) { Write-Host "Falta RABBITMQ_DEFAULT_PASS no .env" -ForegroundColor Red; exit 1 }

function Invoke-Compose {
    param(
        [string[]]$ComposeArgs
    )

    Push-Location $ScriptDir
    try {
        & docker compose --env-file $EnvFile -f $ComposeFile @ComposeArgs
        if ($LASTEXITCODE -ne 0) {
            throw "docker compose falhou com código $LASTEXITCODE"
        }
    }
    finally {
        Pop-Location
    }
}

function Test-ContainerRunning {
    param([string]$Name)

    $running = docker ps --filter "name=^${Name}$" --format "{{.Names}}" 2>$null
    return ($running -eq $Name)
}

function Grant-Permissions {
    Write-Host ">>> Concedendo permissões ao usuário '$MysqlUser'..."

    $sql = @"
CREATE USER IF NOT EXISTS '$MysqlUser'@'%' IDENTIFIED BY '$MysqlPassword';
GRANT ALL PRIVILEGES ON *.* TO '$MysqlUser'@'%';
FLUSH PRIVILEGES;
"@

    $ready = $false
    for ($i = 1; $i -le 60; $i++) {
        $sql | docker exec -i -e "MYSQL_PWD=$MysqlRootPassword" $ContainerName mysql -h 127.0.0.1 -uroot *> $null
        if ($LASTEXITCODE -eq 0) {
            $ready = $true
            break
        }

        if (-not (Test-ContainerRunning $ContainerName)) {
            docker logs $ContainerName --tail 20
            throw "O container '$ContainerName' parou durante a inicialização."
        }

        Write-Host "Aguardando MySQL iniciar... (tentativa $i)"
        Start-Sleep -Seconds 2
    }

    if (-not $ready) {
        docker logs $ContainerName --tail 20
        throw "Não foi possível conceder permissões em 120s."
    }

    for ($i = 1; $i -le 10; $i++) {
        docker exec -e "MYSQL_PWD=$MysqlPassword" $ContainerName mysql -h 127.0.0.1 -u $MysqlUser -e "SELECT 1" *> $null
        if ($LASTEXITCODE -eq 0) {
            Write-Host ">>> Permissões concedidas (login de '$MysqlUser' validado)."
            return
        }
        Start-Sleep -Seconds 2
    }

    docker logs $ContainerName --tail 20
    throw "O usuário '$MysqlUser' não consegue autenticar no banco."
}

function Wait-Rabbit {
    Write-Host ">>> Aguardando RabbitMQ iniciar..."

    for ($i = 1; $i -le 60; $i++) {
        docker exec $RabbitContainerName rabbitmq-diagnostics -q ping *> $null
        if ($LASTEXITCODE -eq 0) {
            Write-Host ">>> RabbitMQ pronto (usuário: $RabbitUser)."
            return
        }

        if (-not (Test-ContainerRunning $RabbitContainerName)) {
            docker logs $RabbitContainerName --tail 20
            throw "O container '$RabbitContainerName' parou durante a inicialização."
        }

        Write-Host "Aguardando RabbitMQ iniciar... (tentativa $i)"
        Start-Sleep -Seconds 2
    }

    docker logs $RabbitContainerName --tail 20
    throw "RabbitMQ não respondeu em 120s."
}

function Start-Servers {
    Write-Host "### Iniciando MySQL e RabbitMQ via Docker Compose ###"
    Invoke-Compose -ComposeArgs @("up", "-d")
    Grant-Permissions
    Wait-Rabbit
    Write-Host ">>> Servidores prontos."
}

$action = $args[0]
switch ($action) {
    "start" {
        Start-Servers
    }

    "stop" {
        Write-Host "### Parando os servidores ###"
        Invoke-Compose -ComposeArgs @("stop")
        Write-Host ">>> Servidores parados. Os volumes foram preservados."
    }

    "restart" {
        Write-Host "### Reiniciando os servidores do zero ###"
        Invoke-Compose -ComposeArgs @("down", "-v", "--remove-orphans")
        Start-Servers
    }

    default {
        Write-Host "Uso: $($MyInvocation.MyCommand.Name) [start|stop|restart]"
        exit 1
    }
}
