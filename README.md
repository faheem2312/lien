# LIEN — Multi-Service Mobility & On-Demand Delivery Platform

> *One platform. Every connection.*  
> A local-first, web-first multi-service platform built with Java/Spring Boot microservices, Next.js portals, event-driven architecture, and automated container deployment and observability.

## Architecture Overview
- **Portals (`apps/`)**: Customer, Partner, and Admin web apps (Next.js, React, TypeScript, Tailwind CSS).
- **Gateway (`infra/nginx/`)**: NGINX reverse proxy (`/api/v1`, WebSockets, `X-Request-ID`, rate limiting).
- **Domain Services (`services/`)**: 10 Java 21 / Spring Boot 3.4 microservices (`identity`, `partner`, `ride`, `delivery`, `grocery`, `dispatch`, `location`, `pricing`, `payment`, `notification`).
- **Data & Messaging**: PostgreSQL 16 + PostGIS 3.4 (isolated schemas per service), Redis 7, RabbitMQ 3.13.
- **Deployment & Observability**: Docker Compose (profiles), Kind, Helm, ArgoCD, Jenkins, SonarQube, Trivy, Prometheus, Grafana, Loki, optional Terraform/AWS.

See [ADR-0001](docs/adr/0001-tech-stack-versions.md) for pinned versions and local resource strategy.

## Quickstart (Milestone M0 — Foundation)

```powershell
# 1. Copy environment template
copy .env.example .env
# Note (Windows): If port 5432 is reserved by Hyper-V/WinNAT, set POSTGRES_PORT=5433 in .env.

# 2. Validate & start core infrastructure
docker compose --env-file .env -f infra/compose/docker-compose.yml --profile core config --quiet
docker compose --env-file .env -f infra/compose/docker-compose.yml --profile core up -d

# 3. Verify health
docker compose --env-file .env -f infra/compose/docker-compose.yml --profile core ps
curl.exe -i http://localhost:8080/health

# 4. Verify isolated PostgreSQL schemas
docker compose --env-file .env -f infra/compose/docker-compose.yml --profile core exec postgres psql -U lien_admin -d lien_db -c "\dn"
```

RabbitMQ Management UI: `http://localhost:15672` (credentials in `.env`).

## Stop Local Stack
```powershell
docker compose --env-file .env -f infra/compose/docker-compose.yml --profile core down
```

## Milestone Roadmap
- [x] **M0 — Foundation**: Monorepo, ADR-0001, Compose profiles, Postgres schema isolation, NGINX gateway, Jenkinsfile skeleton
- [ ] **M1 — Identity & Partner**: Auth, RBAC, partner/vehicle onboarding, admin approval
- [ ] **M2 — Ride & Pricing**
- [ ] **M3 — Real-time Dispatch**
- [ ] **M4 — Parcel**
- [ ] **M5 — Grocery**
- [ ] **M6 — Payments & Admin**
- [ ] **M7 — Deployment & Observability**: Jenkins, SonarQube, Trivy, Kind, Helm, ArgoCD, Prometheus, Grafana, Loki
- [ ] **M8 — Release Documentation**: Demo guide, architecture diagrams, verification evidence, and optional cloud plan