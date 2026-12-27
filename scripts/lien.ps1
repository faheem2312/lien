param(
    [Parameter(Position = 0)]
    [ValidateSet("help", "up", "build", "down", "restart", "ps", "reload-nginx", "logs", "health", "db")]
    [string]$Action = "help",

    [Parameter(Position = 1)]
    [string]$Service = ""
)

$ErrorActionPreference = "Stop"
$ComposeArgs = @(
    "compose",
    "--env-file", ".env",
    "-f", "infra/compose/docker-compose.yml",
    "--profile", "core",
    "--profile", "m1",
    "--profile", "m2",
    "--profile", "m3",
    "--profile", "m4",
    "--profile", "m5",
    "--profile", "m6"
)

switch ($Action) {
    "help" {
        Write-Host ""
        Write-Host "LIEN Local Platform CLI" -ForegroundColor Cyan
        Write-Host "Usage: lien <command> [service]" -ForegroundColor Gray
        Write-Host ""
        Write-Host "  help               Show this command list"
        Write-Host "  up                 Start all containers in the background"
        Write-Host "  build [service]    Rebuild and start all services (or one service)"
        Write-Host "  restart [service]  Restart all services (or one service)"
        Write-Host "  down               Stop and remove containers (keeps DB volumes)"
        Write-Host "  ps                 Show container status and health checks"
        Write-Host "  reload-nginx       Validate nginx.conf (nginx -t) and reload safely"
        Write-Host "  logs [service]     Live-tail last 100 log lines (all or one service)"
        Write-Host "  health             Check gateway health endpoint (:8080/health)"
        Write-Host "  db                 List all PostgreSQL schemas (\dn)"
        Write-Host ""
    }
    "up" {
        docker @ComposeArgs up -d
    }
    "build" {
        if ($Service) {
            docker @ComposeArgs up -d --build $Service
        } else {
            docker @ComposeArgs up -d --build
        }
    }
    "down" {
        docker @ComposeArgs down
    }
    "restart" {
        if ($Service) {
            docker @ComposeArgs restart $Service
        } else {
            docker @ComposeArgs restart
        }
    }
    "ps" {
        docker @ComposeArgs ps
    }
    "reload-nginx" {
        docker @ComposeArgs exec nginx nginx -t
        docker @ComposeArgs exec nginx nginx -s reload
        Write-Host "NGINX validated and reloaded." -ForegroundColor Green
    }
    "logs" {
        if ($Service) {
            docker @ComposeArgs logs -f --tail 100 $Service
        } else {
            docker @ComposeArgs logs -f --tail 100
        }
    }
    "health" {
        curl.exe -i http://localhost:8080/health
    }
    "db" {
        docker @ComposeArgs exec postgres psql -U lien_admin -d lien_db -c "\dn"
    }
}